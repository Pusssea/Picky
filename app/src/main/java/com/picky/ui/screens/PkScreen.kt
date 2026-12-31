package com.picky.ui.screens

import android.graphics.drawable.BitmapDrawable
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.*
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.picky.data.*
import com.picky.domain.*
import com.picky.ui.animation.*
import com.picky.ui.components.*
import com.picky.ui.theme.LocalStyle
import kotlinx.coroutines.launch
import kotlin.math.*

private data class Choice(val winner: Photo, val action: Decision?, val folder: Folder?, val offset: Offset)

@Composable
fun PkScreen(
    deck: Deck, album: Album, options: Options, back: () -> Unit, settings: () -> Unit,
    queue: (Decision) -> Unit, pick: (List<Photo>, Photo, Decision, Folder?) -> Unit,
    scanning: Boolean, undo: () -> Unit
) {
    val s = LocalStyle.current
    val group = requireNotNull(deck.match)
    val context = LocalContext.current
    DisposableEffect(deck.upcoming) {
        val pending = deck.upcoming.map { photo ->
            context.imageLoader.enqueue(pkRequest(context, photo))
        }
        onDispose { pending.forEach { it.dispose() } }
    }
    key(group) {
        var choice by remember { mutableStateOf<Choice?>(null) }
        var aiming by remember { mutableStateOf(false) }
        var ready by remember { mutableStateOf(false) }
        var removing by remember { mutableStateOf(false) }
        val locked = choice != null || aiming
        val reduced = rememberReducedMotion()
        val animation = remember { Animatable(0f) }
        var sheet by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        fun submit(selected: Choice) {
            if (choice != null) return
            choice = selected
            scope.launch {
                animation.snapTo(0f)
                animation.animateTo(1f, tween(if (reduced) 90 else 470, easing = LinearEasing))
                if (selected.action == null) sheet = true
                else pick(group, selected.winner, selected.action, selected.folder)
            }
        }
        BackHandler(locked && !sheet) { }
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = s.gap).heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Tool(s.icons.back, "返回", !locked, onClick = back)
                if (options.undoEnabled) Tool(Icons.Outlined.Settings, "设置", !locked, onClick = settings)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    val current = min(deck.groupsDone + 1, deck.groupsTotal)
                    Text(if (scanning) "PK   第 $current 组" else "PK   $current / ${deck.groupsTotal}", style = s.type.titleMedium)
                    val bar = Modifier.padding(top = 5.dp).width(108.dp).height(2.dp)
                    if (scanning) LinearProgressIndicator(bar, color = s.accent, trackColor = s.rule)
                    else Box(bar.background(s.rule)) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(deck.groupsDone.toFloat() / max(1, deck.groupsTotal))
                            .background(s.accent))
                    }
                }
                if (options.undoEnabled) {
                    Spacer(Modifier.width(s.touchMin))
                    Tool(s.icons.undo, "撤回本组", !locked && deck.previous != null, onClick = undo)
                } else Tool(Icons.Outlined.Settings, "设置", !locked, onClick = settings)
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (group.isEmpty()) {
                    Notice(when {
                        scanning -> "正在查找下一组…"
                        deck.groupsDone == 0 -> "没有找到相似照片"
                        else -> "已完成 ${deck.groupsDone} 组 PK"
                    }, "返回全部照片", back)
                } else Arena(group, options, album, choice, animation.asState(), reduced,
                    { aiming = it }, { ready = it }, { removing = it }, ::submit)
            }
            if (group.isNotEmpty()) {
                val all = removing || choice?.action == Decision.REMOVE
                Row(Modifier.fillMaxWidth().heightIn(min = s.touchMin).padding(horizontal = s.margin),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(if (all) "本组 ${group.size} 张全部加入待删除" else "点选留一张，左滑整组待删",
                        Modifier.weight(1f), color = if (all) lerp(s.removeIcon, s.ink, .15f) else s.muted, style = s.type.bodyMedium)
                    if (options.pkTrashButton) {
                        IconButton(onClick = withTap { submit(Choice(group.last(), Decision.REMOVE, null, Offset.Zero)) },
                            enabled = ready && !locked,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = s.remove.copy(alpha = .10f), contentColor = s.removeIcon)) {
                            Icon(s.icons.trash, "全部删除，将本组 ${group.size} 张加入待删除")
                        }
                    }
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = s.margin))
            QueueBar(deck, !locked, queue)
        }
        if (sheet) {
            val selected = requireNotNull(choice)
            WinnerSheet(selected.winner, album, dismiss = { sheet = false; choice = null }) { decision, target ->
                sheet = false
                pick(group, selected.winner, decision, target)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WinnerSheet(photo: Photo, album: Album, dismiss: () -> Unit, commit: (Decision, Folder?) -> Unit) {
    val s = LocalStyle.current
    val folders = remember(photo, album) { album.destinations.filter { it.accepts(photo.folder) } }
    ModalBottomSheet(onDismissRequest = dismiss, containerColor = s.paper,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp).padding(horizontal = s.margin),
            horizontalAlignment = Alignment.CenterHorizontally) {
            item {
                Text("留下这张照片", Modifier.fillMaxWidth(), style = s.type.titleLarge)
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(withTap { commit(Decision.KEEP, null) }, Modifier.weight(1f).heightIn(min = s.touchMin), shape = s.corners) {
                        Icon(s.icons.keep, null, tint = s.saveIcon)
                        Text("保留", color = s.ink)
                    }
                    OutlinedButton(withTap { commit(Decision.FAVORITE, null) }, Modifier.weight(1f).heightIn(min = s.touchMin), shape = s.corners) {
                        Icon(s.icons.favorite, null, tint = s.starIcon)
                        Text("临时收藏", color = s.ink)
                    }
                }
                if (photo.folder?.readOnlyShare == true) Text("只读共享照片，请在手机自带图库中移动原图。",
                    Modifier.fillMaxWidth(), color = s.muted, style = s.type.bodySmall)
                if (folders.isNotEmpty()) Text("移动原图到 Android 相册", Modifier.fillMaxWidth(), color = s.muted, style = s.type.bodySmall)
            }
            items(folders, key = { it.id }) { folder ->
                Column(Modifier.fillMaxWidth().tapTarget { commit(Decision.FAVORITE, folder) }
                    .padding(vertical = s.gap)) {
                    Text(folder.name, style = s.type.titleMedium)
                    Text(folder.path, color = s.muted, style = s.type.bodySmall)
                }
            }
            item { TextButton(withTap(dismiss)) { Text("重新选择") } }
        }
    }
}

private fun pkRequest(context: android.content.Context, photo: Photo) =
    ImageRequest.Builder(context).data(photo.uri).size(960, 960).allowHardware(false).build()

private fun rectangles(size: IntSize, count: Int, gap: Float, ratio: Float): List<Rect> {
    // Maximize the fitted photo area for this screen and the group's aspect ratio.
    val columns = (1..count).maxBy { cols ->
        val rows = (count + cols - 1) / cols
        min((size.width - gap * (cols + 1)) / cols, (size.height - gap * (rows + 1)) / rows * ratio)
    }
    val rows = (count + columns - 1) / columns
    val w = (size.width - gap * (columns + 1)) / columns
    val h = (size.height - gap * (rows + 1)) / rows
    return List(count) { i ->
        val row = i / columns
        val lineSize = min(columns, count - row * columns)
        val x = gap + (i % columns + (columns - lineSize) / 2f) * (w + gap)
        val y = gap + row * (h + gap)
        Rect(x, y, x + w, y + h)
    }
}

@Composable
private fun Arena(
    photos: List<Photo>, options: Options, album: Album, choice: Choice?, fraction: State<Float>,
    reduced: Boolean, aiming: (Boolean) -> Unit, loadedGroup: (Boolean) -> Unit,
    removing: (Boolean) -> Unit, submit: (Choice) -> Unit
) {
    val s = LocalStyle.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val motion = remember(scope, options.strength) {
        CardMotion(scope, options.strength / 100f, Targets(emptyList()), selection = true, allowRemove = true) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }
    val folders = remember(album, options.pinned) { options.visible(album) }
    val ratios = remember { mutableStateMapOf<String, Float>() }
    val samples = remember { mutableStateMapOf<String, Dissolve>() }
    var failed by remember { mutableStateOf(false) }
    var grabbed by remember { mutableIntStateOf(-1) }
    val ready = !failed && ratios.size == photos.size && choice == null
    LaunchedEffect(motion.busy) { aiming(motion.busy) }
    LaunchedEffect(ready) { loadedGroup(ready) }
    val removingGroup = motion.emit == Decision.REMOVE && motion.progress >= 1f
    LaunchedEffect(removingGroup) { removing(removingGroup) }
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds().onSizeChanged { motion.bounds = it }) {
        val size = IntSize(constraints.maxWidth, constraints.maxHeight)
        val density = LocalDensity.current
        val gap = with(density) { 10.dp.toPx() }
        val loaded = photos.first().key in ratios
        val aspect = ratios[photos.first().key] ?: 1f
        val cells = remember(size, gap, aspect) { rectangles(size, photos.size, gap, aspect) }
        val grab by rememberUpdatedState<(Offset) -> Boolean> { point ->
            grabbed = cells.indices.firstOrNull { index ->
                val rect = cells[index]
                val ratio = ratios[photos[index].key] ?: return@firstOrNull false
                val width = min(rect.width, rect.height * ratio)
                val delta = point - rect.center
                abs(delta.x) <= width / 2 && abs(delta.y) <= width / ratio / 2
            } ?: -1
            if (grabbed >= 0) {
                val rect = cells[grabbed]
                motion.cell = IntSize(rect.width.roundToInt(), rect.height.roundToInt())
                motion.targets = Targets(folders.filter { it.accepts(photos[grabbed].folder) })
            }
            grabbed >= 0
        }
        val choose by rememberUpdatedState(submit)
        Box(Modifier.matchParentSize().swipe(motion, ready, { grab(it) }) { direction ->
            if (grabbed in photos.indices) {
                choose(Choice(photos[grabbed], direction, motion.target, motion.releaseOffset))
            }
        }) {
            photos.forEachIndexed { index, photo ->
                val rect = cells[index]
                val selected = choice?.winner == photo
                val win = selected && choice?.action != Decision.REMOVE
                val moving = grabbed == index && motion.busy
                val ratio = ratios[photo.key] ?: 1f
                val width = min(rect.width, rect.height * ratio).coerceAtLeast(1f)
                val height = (width / ratio).coerceAtLeast(1f)
                val maxScale = min((size.width - 2 * gap) / width, (size.height - 2 * gap) / height)
                val center = Offset(size.width * .5f, size.height * .5f)
                Box(Modifier.offset {
                    IntOffset((rect.center.x - width / 2).roundToInt(), (rect.center.y - height / 2).roundToInt())
                }.size(with(density) { width.toDp() }, with(density) { height.toDp() })
                    .zIndex(if (win || moving) 1f else 0f)
                    .graphicsLayer {
                        val lift = if (win) FastOutSlowInEasing.transform(fraction.value) else 0f
                        val offset = when {
                            win && !reduced -> requireNotNull(choice).offset * (1f - lift) + (center - rect.center) * lift
                            selected && !reduced -> requireNotNull(choice).offset
                            moving -> motion.visualOffset
                            else -> Offset.Zero
                        }
                        translationX = offset.x
                        translationY = offset.y
                        if (win && !reduced) {
                            scaleX = 1f + (maxScale - 1f) * lift
                            scaleY = scaleX
                        }
                    }) {
                    val request = remember(photo.key) { pkRequest(context, photo) }
                    AsyncImage(request, "选择第 ${index + 1} 张", contentScale = ContentScale.Fit,
                        modifier = Modifier.matchParentSize()
                            .then(if (ready) Modifier.previewPhoto(photo.uri, thumbnail = true) else Modifier)
                            .graphicsLayer {
                            alpha = when {
                                !loaded -> 0f
                                win || choice == null -> 1f
                                else -> (1f - fraction.value * 3).coerceIn(0f, 1f)
                            }
                            clip = true
                            shape = if (win && !reduced) {
                                val scale = 1f + (maxScale - 1f) * FastOutSlowInEasing.transform(fraction.value)
                                val radius = s.corners.topStart.toPx(this.size, this)
                                RoundedCornerShape(radius / scale)
                            } else s.corners
                        }.tapTarget(enabled = ready && !motion.busy, role = Role.Button) {
                            if (!motion.busy && choice == null) {
                                val action = when (options.pkTap) {
                                    PkTap.ASK -> null
                                    PkTap.KEEP -> Decision.KEEP
                                    PkTap.STAR -> Decision.FAVORITE
                                }
                                submit(Choice(photo, action, null, Offset.Zero))
                            }
                        },
                        onSuccess = {
                            val drawable = it.result.drawable
                            ratios[photo.key] = drawable.intrinsicWidth.toFloat() / drawable.intrinsicHeight.coerceAtLeast(1)
                            if (drawable is BitmapDrawable && !reduced && s.dust.intensity > 0f)
                                samples[photo.key] = Dissolve(drawable.bitmap, s.dust.intensity)
                        }, onError = { failed = true })
                    if (!win && choice != null && !reduced) samples[photo.key]?.Draw(fraction, Modifier.matchParentSize())
                }
            }
            if (failed) Text("有照片无法显示，请返回逐张整理", Modifier.align(Alignment.Center)
                .background(s.paper, s.corners).padding(s.gap))
            else if (ratios.size < photos.size) CircularProgressIndicator(Modifier.align(Alignment.Center))
        }
        EdgeDust(motion, reduced, Modifier.matchParentSize().zIndex(3f))
        if (motion.dragging && motion.emit == Decision.FAVORITE) {
            AlbumTargets(motion.targets, options, motion.target, motion.progress >= 1f, reduced)
        }
    }
}
