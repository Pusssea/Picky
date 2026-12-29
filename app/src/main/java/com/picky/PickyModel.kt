package com.picky

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.picky.data.*
import com.picky.domain.*
import com.picky.ui.screens.Deck
import kotlinx.coroutines.*

class PickyModel(app: Application) : AndroidViewModel(app) {
    private val media = MediaLibrary(app)
    private var scan: Job? = null
    var access by mutableStateOf(app.access())
        private set
    var album by mutableStateOf<Album?>(null)
        private set
    var failure by mutableStateOf(false)
        private set
    var sorting by mutableStateOf(false)
    var deck by mutableStateOf<Deck?>(null)
        private set

    private var order = listOf<Photo>()
    private val history = mutableListOf<Decision>()

    fun refresh() {
        scan?.cancel()
        access = getApplication<Application>().access()
        if (access == Access.NONE) {
            album = null
            return
        }
        scan = viewModelScope.launch {
            try {
                failure = false
                album = withContext(Dispatchers.IO) { media.scan() }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failure = true
            }
        }
    }

    fun start(range: MonthRange) {
        val source = album ?: return
        viewModelScope.launch {
            order = withContext(Dispatchers.Default) { source.shuffle(range) }
            history.clear()
            publish()
            sorting = true
        }
    }

    private fun publish() {
        val pos = history.size
        deck = Deck(order.subList(pos, minOf(pos + 3, order.size)).toList(),
            history.lastOrNull()?.let { order[pos - 1] to it }, pos, order.size,
            history.count { it == Decision.REMOVE }, history.count { it == Decision.FAVORITE })
    }

    fun decide(id: Long?, decision: Decision) {
        if (id == null || id != deck?.upcoming?.firstOrNull()?.id) return
        history.add(decision)
        publish()
    }

    fun undo() {
        if (history.isNotEmpty()) history.removeAt(history.lastIndex)
        publish()
    }
}
