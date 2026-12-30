package com.picky

import android.app.Application
import androidx.compose.runtime.*
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.picky.data.*
import com.picky.domain.*
import com.picky.ui.screens.Deck
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class PickyModel(app: Application) : AndroidViewModel(app) {
    private val media = MediaLibrary(app)
    private val db = Records(app)
    private val prefs = app.preferences
    var options by mutableStateOf(Options())
        private set

    init {
        viewModelScope.launch {
            options = prefs.data.first().options()
        }
    }

    fun configure(value: Options) {
        options = value
        viewModelScope.launch { prefs.edit { it.save(value) } }
    }

    private val writes = Mutex()
    private var scan: Job? = null
    private var session = Session()
    private var restored = false
    var access by mutableStateOf(app.access())
        private set
    var album by mutableStateOf<Album?>(null)
        private set
    var failure by mutableStateOf(false)
        private set
    var sorting by mutableStateOf(false)
        private set
    var deck by mutableStateOf<Deck?>(null)
        private set
    var starting by mutableStateOf(false)
        private set
    var tab by mutableStateOf<Decision?>(null)
        private set
    var grid by mutableStateOf<List<Photo>>(emptyList())
        private set

    // Serialize rescan, shuffle, queue edits and swipes. Publish only after commit.
    private fun operation(block: suspend () -> Unit) = viewModelScope.launch {
        try {
            writes.withLock { block() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            starting = false
            failure = true
        }
    }

    fun refresh() {
        scan?.cancel()
        val current = getApplication<Application>().access()
        if (access != current || current == Access.NONE) {
            album = null
            grid = emptyList()
            deck = null
        }
        access = current
        if (current == Access.NONE) return
        scan = operation {
            failure = false
            val (photos, round) = withContext(Dispatchers.IO) {
                val photos = media.scan()
                photos to db.read(photos)
            }
            if (!restored) {
                sorting = prefs.data.first()[resumeSort] == true
                restored = true
            }
            session = round
            album = photos
            publish()
        }
    }

    fun navigate(enter: Boolean) {
        sorting = enter
        tab = null
        grid = emptyList()
        viewModelScope.launch { prefs.edit { it[resumeSort] = enter } }
    }

    fun start(range: Set<Int>) {
        if (starting) return
        starting = true
        operation {
            try {
                val source = album ?: return@operation
                val fresh = withContext(Dispatchers.IO) {
                    val order = source.shuffle(range)
                    if (order.isEmpty()) return@withContext null
                    db.start(order)
                    db.read(source)
                } ?: return@operation
                session = fresh
                publish()
                navigate(true)
            } finally {
                starting = false
            }
        }
    }

    private fun publish() {
        val pos = session.history.size
        val total = pos + session.remaining.size
        val trash = session.queue(Decision.REMOVE).size
        val stars = session.queue(Decision.FAVORITE).size
        deck = if (total == 0 && trash + stars == 0) null else
            Deck(session.remaining.take(3), session.history.lastOrNull()?.let { it.photo to it.direction },
                pos, total, trash, stars)
        if (deck == null) navigate(false)
        tab?.let { grid = session.queue(it).toList().asReversed() }
    }

    fun decide(photo: Photo?, decision: Decision) {
        operation {
            if (photo == null || session.remaining.firstOrNull()?.key != photo.key) return@operation
            val step = Step(photo, decision, session.previous(photo))
            withContext(Dispatchers.IO) { db.decide(step) }
            session.apply(step)
            publish()
        }
    }

    fun undo(expected: Photo?) {
        operation {
            val step = session.history.lastOrNull() ?: return@operation
            if (step.photo.key != expected?.key) return@operation
            withContext(Dispatchers.IO) { db.rewind(step) }
            session.rewind()
            publish()
        }
    }

    fun show(kind: Decision?) {
        tab = kind
        grid = if (kind == null) emptyList() else session.queue(kind).toList().asReversed()
    }

    fun changeMark(photo: Photo, kind: Decision?) {
        operation {
            withContext(Dispatchers.IO) { db.changeMark(photo, kind) }
            session.mark(photo, kind)
            publish()
        }
    }

    fun trashed(keys: List<String>) {
        operation {
            withContext(Dispatchers.IO) { db.confirmed(keys) }
            refresh()
        }
    }

    override fun onCleared() {
        db.close()
    }
}
