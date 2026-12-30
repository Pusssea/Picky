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

data class MoveRequest(val step: Step, val undo: Boolean)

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
    var moveRequest by mutableStateOf<MoveRequest?>(null)
        private set
    var revision by mutableIntStateOf(0)
        private set
    private var completingMove = false
    var feedback by mutableStateOf<String?>(null)
        private set
    fun clearFeedback() { feedback = null }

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
        if (moveRequest != null) return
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

    fun decide(photo: Photo?, decision: Decision, target: Folder?) {
        operation {
            if (photo == null || session.remaining.firstOrNull()?.key != photo.key) return@operation
            if (decision == Decision.FAVORITE && target != null) {
                val source = photo.folder
                if (!target.accepts(source) || album?.folders?.containsKey(target) != true) {
                    feedback = "相册已变化，请重新选择"
                    revision++
                    return@operation
                }
                moveRequest = MoveRequest(Step(photo, decision, session.previous(photo),
                    Transfer(requireNotNull(source).path, target.path)), false)
                return@operation
            }
            val step = Step(photo, decision, session.previous(photo))
            withContext(Dispatchers.IO) { db.decide(step) }
            session.apply(step)
            publish()
        }
    }

    fun undo(expected: Photo?) {
        if (!options.undoEnabled) return
        operation {
            val step = session.history.lastOrNull() ?: return@operation
            if (step.photo.key != expected?.key) return@operation
            if (step.transfer != null) {
                moveRequest = MoveRequest(step, true)
                return@operation
            }
            withContext(Dispatchers.IO) { db.rewind(step) }
            session.rewind()
            publish()
        }
    }

    fun finishMove(granted: Boolean, failed: Boolean = false) {
        val request = moveRequest ?: return
        if (completingMove) return
        completingMove = true
        operation {
            var rescan = true
            try {
                if (!granted) {
                    feedback = if (failed) "无法申请系统授权，未移动照片" else "已取消移动"
                    return@operation
                }
                val step = request.step
                val expected = if (request.undo) session.history.lastOrNull()?.photo else session.remaining.firstOrNull()
                check(expected?.key == step.photo.key)
                val path = requireNotNull(step.transfer)
                val move = if (request.undo) path.reverse() else path
                val (photos, round) = withContext(Dispatchers.IO) {
                    db.prepare(step, request.undo)
                    media.move(step.photo, move)
                    if (request.undo) db.rewind(step) else db.decide(step)
                    val photos = media.scan()
                    photos to db.read(photos)
                }
                session = round
                album = photos
                publish()
                rescan = getApplication<Application>().access() != access
                feedback = if (request.undo) "已移回原相册" else "已移入 ${move.to.trimEnd('/').substringAfterLast('/')}"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                feedback = "未能确认移动结果，正在重新读取图库"
            } finally {
                completingMove = false
                moveRequest = null
                revision++
                if (rescan) refresh()
            }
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
