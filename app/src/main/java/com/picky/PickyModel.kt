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

data class MoveRequest(val steps: List<Step>, val undo: Boolean, val review: Boolean = false,
                       val peers: List<String> = emptyList()) {
    constructor(step: Step, undo: Boolean) : this(listOf(step), undo)
}

class PickyModel(app: Application) : AndroidViewModel(app) {
    private val media = MediaLibrary(app)
    private val scanner = SimilarScanner(app.contentResolver)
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
    var filed by mutableStateOf<List<Step>>(emptyList())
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
    private var analysis: Job? = null
    var scanProgress by mutableStateOf<Pair<Int, Int>?>(null)
        private set
    fun cancelScan() {
        analysis?.cancel()
        starting = false
        scanProgress = null
    }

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
            cancelScan()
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
            val searching = starting && scanProgress != null
            if (scanProgress != null) cancelScan()
            session = round
            album = photos
            publish()
            if (searching || (sorting && session.pk)) startPk()
        }
    }

    fun navigate(enter: Boolean) {
        if (!enter && scanProgress != null) cancelScan()
        sorting = enter
        tab = null
        grid = emptyList()
        viewModelScope.launch { prefs.edit { it[resumeSort] = enter } }
    }

    suspend fun pending(source: Album): Album = writes.withLock {
        withContext(Dispatchers.Default) { session.pending(source) }
    }

    fun start(range: Set<Int>, pk: Boolean = false) {
        if (starting) return
        if (pk) {
            startPk()
            return
        }
        starting = true
        operation {
            try {
                val source = album ?: return@operation
                val fresh = withContext(Dispatchers.IO) {
                    val candidates = source.photos.filter { it.month in range && session.eligible(it) }
                    if (candidates.isEmpty()) return@withContext null
                    db.start(candidates.shuffled())
                    db.read(source)
                }
                if (fresh == null) {
                    feedback = "这些照片已经处理过了"
                    return@operation
                }
                session = fresh
                publish()
                navigate(true)
            } finally {
                starting = false
            }
        }
    }

    private fun startPk() {
        if (analysis?.isActive == true || album == null) return
        // Resume published groups immediately, including after a cold start.
        if (session.matches.isNotEmpty() && !sorting) navigate(true)
        starting = !sorting
        scanProgress = 0 to 0
        analysis = viewModelScope.launch {
            val worker = coroutineContext.job
            try {
                val candidates = writes.withLock {
                    val source = album ?: return@launch
                    withContext(Dispatchers.Default) { session.candidates(source) }
                }
                scanProgress = 0 to candidates.size
                // Never hold the writer lock while decoding or comparing thumbnails.
                withContext(Dispatchers.IO) {
                    scanner.scan(candidates) { count, batch ->
                        withContext(Dispatchers.Main.immediate) {
                            scanProgress = count to candidates.size
                            if (batch.isNotEmpty()) writes.withLock {
                                val ready = batch.filter { group ->
                                    group.all { session.eligible(it) && it.key !in session.clusters }
                                }
                                if (ready.isEmpty()) return@withLock
                                // Keep the database and projection together if Back races a commit.
                                withContext(NonCancellable) {
                                    val firstId = session.nextCluster
                                    withContext(Dispatchers.IO) { db.appendGroups(ready, firstId) }
                                    session.appendGroups(ready)
                                    publish()
                                    if (worker.isActive && starting) {
                                        starting = false
                                        navigate(true)
                                    }
                                }
                            }
                        }
                    }
                }
                if (starting) feedback = "没有找到相似照片，可使用逐张整理"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                feedback = "查找中断，请重新进入 PK"
            } finally {
                if (worker.isActive) {
                    starting = false
                    scanProgress = null
                }
            }
        }
    }

    private fun publish() {
        val pos = session.history.size
        val total = pos + session.remaining.size
        val trash = session.queue(Decision.REMOVE).size
        val stars = session.queue(Decision.FAVORITE).size
        val previous = session.lastSteps().lastOrNull()?.let { it.photo to it.direction }
        val match = if (session.pk) session.matches.firstOrNull().orEmpty() else null
        val upcoming = if (match == null) session.remaining.take(3) else session.matches.getOrNull(1).orEmpty().take(2)
        deck = if (total == 0 && trash + stars == 0) null else
            Deck(upcoming, previous, pos, total, trash, stars, match, session.completedGroups.size,
                session.matches.size + session.completedGroups.size)
        if (deck == null && tab == null) navigate(false)
        tab?.let { grid = session.queue(it).toList().asReversed() }
    }

    fun decide(photo: Photo?, decision: Decision, target: Folder?) {
        operation {
            if (session.pk || photo == null || !session.eligible(photo) || session.remaining.firstOrNull()?.key != photo.key) return@operation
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

    fun pick(group: List<Photo>, winner: Photo, decision: Decision, target: Folder?) {
        operation {
            val library = album ?: return@operation
            if (moveRequest != null || !sorting || group != session.matches.firstOrNull() ||
                winner !in group || group.any { !session.eligible(it) } ||
                (target != null && (target !in library.destinations || !target.accepts(winner.folder)))) {
                revision++
                return@operation
            }
            val steps = session.matchSteps(group, winner, decision, target)
            resolveMatch(steps, false, library)
        }
    }

    private suspend fun resolveMatch(steps: List<Step>, undo: Boolean, library: Album) {
        val winner = steps.last()
        val peers = steps.dropLast(1).map { it.photo.key }
        if (winner.transfer != null) {
            moveRequest = MoveRequest(listOf(winner), undo, peers = peers)
            return
        }
        withContext(Dispatchers.IO) { db.resolve(winner, peers, undo) }
        if (undo) session = withContext(Dispatchers.IO) { db.read(library) }
        else session.applyMatch(steps)
        publish()
    }

    fun undo(expected: Photo?) {
        if (!options.undoEnabled) return
        operation {
            val steps = session.lastSteps()
            val step = steps.lastOrNull() ?: return@operation
            if (step.photo.key != expected?.key) return@operation
            if (session.pk) {
                resolveMatch(steps, true, album ?: return@operation)
                return@operation
            }
            if (step.transfer != null) {
                moveRequest = MoveRequest(step, true)
                return@operation
            }
            withContext(Dispatchers.IO) { db.rewind(step) }
            session.rewind()
            publish()
        }
    }

    fun fileStars(photos: List<Photo>, target: Folder, create: Boolean) {
        operation {
            if (moveRequest != null || tab != Decision.FAVORITE) return@operation
            val source = album ?: return@operation
            if (create) {
                if (source.folders.keys.any { it.id.equals(target.id, true) }) {
                    feedback = "相册已存在"
                    return@operation
                }
                media.createAlbum(target)
                val pinned = options.pinned
                if (pinned != null && options.visible(source).size < 4) configure(options.copy(pinned = pinned + target.id))
                if (photos.isEmpty()) {
                    feedback = "已添加 ${target.name}，存入首张后创建目录"
                    refresh()
                    return@operation
                }
            } else if (target !in source.destinations) {
                feedback = "相册已变化，请重新选择"
                return@operation
            }
            if (photos.size !in 1..200 || photos.distinctBy { it.key }.size != photos.size ||
                !photos.canFileIn(target) || photos.any { session.previous(it) != Decision.FAVORITE }) {
                feedback = "收藏或相册已变化，请重新选择"
                refresh()
                return@operation
            }
            moveRequest = MoveRequest(photos.map {
                Step(it, Decision.FAVORITE, Decision.FAVORITE, Transfer(requireNotNull(it.folder).path, target.path))
            }, undo = false, review = true)
        }
    }

    fun undoFiling() {
        if (options.undoEnabled && filed.isNotEmpty() && tab == Decision.FAVORITE && moveRequest == null) {
            moveRequest = MoveRequest(filed, undo = true, review = true)
        }
    }

    private suspend fun finishFiling(request: MoveRequest) {
        val completed = withContext(Dispatchers.IO) {
            // The review grid is newest-first. Restore the oldest selected entry first.
            val steps = if (request.undo) request.steps.asReversed() else request.steps
            steps.filter { step ->
                ensureActive()
                val path = requireNotNull(step.transfer)
                try {
                    db.prepare(step, request.undo, review = true)
                    media.move(step.photo, if (request.undo) path.reverse() else path)
                    db.finishReview(step.photo, request.undo)
                    true
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Exception) {
                    // The next read reconciles an interrupted row against its actual path.
                    false
                }
            }
        }
        if (completed.isNotEmpty()) {
            filed = when {
                request.undo -> request.steps - completed.toSet()
                !options.undoEnabled -> emptyList()
                else -> completed.map { step ->
                    val folder = requireNotNull(step.photo.folder).copy(path = requireNotNull(step.transfer).to)
                    step.copy(photo = step.photo.copy(folder = folder))
                }
            }
        }
        val count = completed.size
        val missed = request.steps.size - count
        val action = if (request.undo) "Android 已移回" else "Android 相册已收纳"
        feedback = if (missed == 0) "$action $count 张" else "$action $count 张，$missed 张未确认，请核对图库"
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
                if (request.review) {
                    finishFiling(request)
                    return@operation
                }
                val step = request.steps.single()
                val expected = if (request.undo) session.history.lastOrNull()?.photo else session.remaining.firstOrNull()
                if (session.pk && !request.undo) {
                    check(session.matches.first().map { it.key }.toSet() == (request.peers + step.photo.key).toSet())
                } else check(expected?.key == step.photo.key)
                val path = requireNotNull(step.transfer)
                val move = if (request.undo) path.reverse() else path
                val (photos, round) = withContext(Dispatchers.IO) {
                    db.prepare(step, request.undo, peers = request.peers)
                    media.move(step.photo, move)
                    db.resolve(step, request.peers, request.undo)
                    val photos = media.scan()
                    photos to db.read(photos)
                }
                session = round
                album = photos
                publish()
                rescan = getApplication<Application>().access() != access
                // The updated shortcut count already confirms a successful swipe.
                if (request.undo) feedback = "已移回 Android 原相册"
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
        if (kind != Decision.FAVORITE) filed = emptyList()
        tab = kind
        grid = if (kind == null) emptyList() else session.queue(kind).toList().asReversed()
    }

    fun changeMark(photo: Photo, expected: Decision, decision: Decision) {
        operation {
            if (album?.photos?.contains(photo) != true || session.eligible(photo) ||
                (session.previous(photo) ?: Decision.KEEP) != expected) return@operation
            withContext(Dispatchers.IO) { db.changeMark(photo, decision) }
            session.mark(photo, decision)
            publish()
        }
    }

    suspend fun inspectRecords(): List<MediaEntry> = withContext(Dispatchers.IO) {
        media.inspect(db.markedKeys(), batch = false).sortedByDescending { it.trashed }
    }

    suspend fun canTrash(photos: List<Photo>): Boolean = writes.withLock {
        if (tab != Decision.REMOVE || photos.size !in 1..200 ||
            photos.any { session.previous(it) != Decision.REMOVE }) return@withLock false
        val keys = photos.mapTo(hashSetOf()) { it.key }
        if (keys.size != photos.size) return@withLock false
        val current = withContext(Dispatchers.IO) { media.inspect(keys, batch = true).associateBy { it.key } }
        tab == Decision.REMOVE && photos.all { it.canRequestTrash(current[it.key]) }
    }

    var checkingTrash by mutableStateOf(false)
        private set

    fun trashed(keys: List<String>) {
        checkingTrash = true
        operation {
            try {
                val count = withContext(Dispatchers.IO) {
                    val entries = media.inspect(keys.toSet(), batch = true)
                    val verified = confirmedInTrash(keys, entries)
                    db.confirmed(verified)
                    verified.size
                }
                feedback = if (count == keys.size) "Android 回收站已确认 $count 张"
                    else "已核实 $count 张，另有 ${keys.size - count} 张未核实，已保留记录"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                feedback = "无法核实 Android 回收站，已保留待删记录"
            } finally {
                checkingTrash = false
                refresh()
            }
        }
    }

    override fun onCleared() {
        db.close()
    }
}
