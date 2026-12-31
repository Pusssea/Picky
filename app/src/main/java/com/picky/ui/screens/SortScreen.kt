package com.picky.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import com.picky.data.Options
import com.picky.data.Round
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.picky.domain.*
import com.picky.ui.animation.*
import com.picky.ui.components.*
import com.picky.ui.theme.LocalStyle

data class Deck(
    val upcoming: List<Photo>,
    val previous: Pair<Photo, Decision>?,
    val done: Int,
    val total: Int,
    val trash: Int,
    val stars: Int,
    val match: List<Photo>?,
    val groupsDone: Int,
    val groupsTotal: Int
)

private enum class Load { READY, FAILED }

@Composable
fun SortScreen(
    deck: Deck, back: () -> Unit, queue: (Decision) -> Unit,
    options: Options, settings: () -> Unit, album: Album,
    modes: ((Round) -> Unit)?, manageAccess: (() -> Unit)?, refresh: () -> Unit,
    choose: (Decision, Folder?) -> Unit, undo: () -> Unit
) {
    val s = LocalStyle.current
    val top = deck.upcoming.firstOrNull()
    val next = deck.upcoming.getOrNull(1)
    val last = deck.previous.takeIf { options.undoEnabled }
    val view = LocalView.current
    val reducedMotion = rememberReducedMotion()
    val scope = key(top?.key, next?.key, last?.first?.key) { rememberCoroutineScope() }
    val folders = remember(album, options.pinned) { options.visible(album) }
    val targets = remember(folders, top?.folder) { Targets(folders.filter { it.accepts(top?.folder) }) }
    val motion = remember(scope, options.strength, targets) {
        CardMotion(scope, options.strength / 100f, targets) { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    }
    val states = remember { mutableStateMapOf<String, Load>() }
    val ready = top != null && states[top.key] != null && (next == null || states[next.key] != null)
    val active = ready && !motion.busy
    val latest by rememberUpdatedState(choose)
    val action: (Decision) -> Unit = { latest(it, if (it == Decision.FAVORITE) motion.target else null) }
    var viewing by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    val folder = folders.find { it.id == viewing }
    if (folder != null) {
        FolderScreen(folder, album.folders.getValue(folder)) { viewing = null }
        return
    }
    Box(Modifier.fillMaxSize()) {
        val config = LocalConfiguration.current
        val compact = config.screenHeightDp < 420
        val progressLabel = "${deck.done} / ${deck.total}"
        val splitHeader = config.screenWidthDp < 234 + (progressLabel.length * 9 + 46) * config.fontScale
        val actionPadding = if (compact) 2.dp else s.gap
        val disk = if (compact) s.touchMin else s.actionSize
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = s.gap).heightIn(min = if (compact) s.touchMin else 56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val idle = !motion.busy && !motion.dragging
                if (modes == null) Tool(s.icons.back, "返回选月", idle, onClick = back)
                if (modes != null || options.undoEnabled) Tool(Icons.Outlined.Settings, "设置", idle, onClick = settings)
                if (modes != null && !options.undoEnabled) Spacer(Modifier.width(s.touchMin))
                if (modes != null && options.undoEnabled) {
                    Tool(s.icons.undo, "撤回", last != null && idle && states[last.first.key] != null) {
                        last?.let { motion.undo(it.second, undo) }
                    }
                }
                if (splitHeader) Spacer(Modifier.weight(1f))
                else Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(progressLabel, style = s.type.titleMedium)
                    Spacer(Modifier.height(5.dp))
                    ProgressTrack(deck, Modifier.width(108.dp))
                }
                if (modes != null) ModeMenu(idle, modes)
                else if (options.undoEnabled) {
                    Spacer(Modifier.width(s.touchMin))
                    Tool(s.icons.undo, "撤回", last != null && !motion.busy && states[last.first.key] != null) {
                        last?.let { motion.undo(it.second, undo) }
                    }
                } else Tool(Icons.Outlined.Settings, "设置", !motion.busy, onClick = settings)
            }

            if (splitHeader) {
                Row(Modifier.padding(horizontal = s.margin), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(s.gap)) {
                    Text(progressLabel, style = s.type.titleMedium)
                    ProgressTrack(deck, Modifier.weight(1f))
                }
            }
            if (manageAccess != null) {
                TextButton(withTap(manageAccess), Modifier.align(Alignment.CenterHorizontally), enabled = !motion.busy) {
                    Text("仅部分照片 · 管理授权")
                }
            }
            if (top?.folder?.readOnlyShare == true) {
                Text("只读共享照片 · 移动或删除请到手机自带图库",
                    Modifier.align(Alignment.CenterHorizontally), style = s.type.bodySmall, color = s.muted)
            }
            Box(Modifier.weight(1f).fillMaxWidth().clip(androidx.compose.ui.graphics.RectangleShape)
                .onSizeChanged { motion.bounds = it }.swipe(motion, ready && states[top.key] == Load.READY) { action(it) }) {
                if (top == null) {
                    val label = when {
                        album.photos.isEmpty() -> "没有可访问的照片"
                        deck.done == 0 -> "没有待整理的照片"
                        else -> "已整理 ${deck.done} 张"
                    }
                    if (modes == null) Notice(label, "返回选月", back)
                    else Notice(label, "刷新图库", refresh)
                }
                val photos = deck.upcoming + listOfNotNull(last?.first)
                for (photo in photos) key(photo.key) {
                    val front = if (motion.undoing) photo == last?.first else photo == top
                    val under = if (motion.undoing) photo == top else photo == next
                    DisposableEffect(photo.key) { onDispose { states.remove(photo.key) } }
                    Box(
                        Modifier.matchParentSize().zIndex(if (front) 2f else if (under) 1f else 0f)
                            .then(if (front && states[photo.key] == Load.READY) Modifier.semantics {
                                contentDescription = "当前照片"
                                role = Role.Image
                            } else Modifier)
                            .graphicsLayer {
                                if (front) {
                                    translationX = motion.visualOffset.x
                                    translationY = motion.visualOffset.y
                                    rotationZ = if (reducedMotion) 0f else motion.angle
                                } else if (under) {
                                    val progress = motion.progress
                                    val lift = PhotoLift.fraction(progress)
                                    scaleX = if (reducedMotion) 1f else PhotoLift.scale(lift)
                                    scaleY = scaleX
                                    translationY = if (reducedMotion) 0f else PhotoLift.offsetDp(lift).dp.toPx()
                                    compositingStrategy = CompositingStrategy.ModulateAlpha
                                    alpha = PhotoLift.visibleAlpha(progress, lift)
                                } else alpha = 0f
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        FittedPhoto(
                            photo.uri, description = null,
                            modifier = if (front && !motion.undoing && states[photo.key] == Load.READY)
                                Modifier.previewPhoto(photo.uri) else Modifier,
                            onLoaded = { states[photo.key] = Load.READY },
                            onError = { states[photo.key] = Load.FAILED }
                        )
                        if (front) when (states[photo.key]) {
                            null -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                            Load.FAILED -> Notice("照片不可用", "跳过") {
                                if (active) motion.choose(Decision.KEEP, action)
                            }
                            Load.READY -> Unit
                        }
                    }
                }
                // The measured photo viewport excludes the entire toolbar and action row.
                EdgeDust(motion, reducedMotion, Modifier.matchParentSize().zIndex(3f))
                if (motion.dragging && motion.emit == Decision.FAVORITE && targets.slots.size > 1) {
                    AlbumTargets(targets, options, motion.target, motion.progress >= 1f, reducedMotion)
                }
            }
            if (top != null && options.buttons.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = actionPadding),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val enabled = active && states[top.key] == Load.READY
                    if (Decision.REMOVE in options.buttons) ActionDisk(s.icons.trash, "加入待删除", s.remove, s.removeIcon, enabled, disk) {
                        motion.choose(Decision.REMOVE, action)
                    }
                    if (Decision.FAVORITE in options.buttons) ActionDisk(s.icons.favorite, "临时收藏", s.star, s.starIcon, enabled, minOf(disk, s.secondarySize), true) {
                        motion.choose(Decision.FAVORITE, action)
                    }
                    if (Decision.KEEP in options.buttons) ActionDisk(s.icons.keep, "保留", s.save, s.saveIcon, enabled, disk) {
                        motion.choose(Decision.KEEP, action)
                    }
                }
            } else if (options.buttons.isNotEmpty()) Spacer(Modifier.height(disk + actionPadding * 2))
            HorizontalDivider(Modifier.padding(horizontal = s.margin))
            AlbumShortcuts(folders, options, album, !motion.busy) { viewing = it.id }
            QueueBar(deck, !motion.busy, queue)
        }
    }
}

@Composable
private fun ActionDisk(
    icon: ImageVector, name: String, tint: Color, foreground: Color, enabled: Boolean, diameter: androidx.compose.ui.unit.Dp, small: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        Modifier.size(diameter)
            .clip(CircleShape).background(tint.copy(alpha = .09f))
            .tapTarget(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, Modifier.size(if (small) 28.dp else 32.dp),
            tint = if (enabled) foreground else tint.copy(alpha = .48f))
    }
}

@Composable
internal fun QueueBar(deck: Deck, enabled: Boolean, queue: (Decision) -> Unit) {
    val s = LocalStyle.current
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 420
    Row(Modifier.fillMaxWidth().heightIn(min = if (compact) s.touchMin else s.secondarySize), verticalAlignment = Alignment.CenterVertically) {
        val colors = ButtonDefaults.textButtonColors(contentColor = s.ink)
        TextButton(withTap { queue(Decision.REMOVE) }, Modifier.weight(1f), enabled = enabled, colors = colors) {
            QueueCount(Decision.REMOVE, deck.trash)
        }
        VerticalDivider(Modifier.height(16.dp))
        TextButton(withTap { queue(Decision.FAVORITE) }, Modifier.weight(1f), enabled = enabled, colors = colors) {
            QueueCount(Decision.FAVORITE, deck.stars)
        }
    }
}

@Composable
private fun ProgressTrack(deck: Deck, modifier: Modifier) {
    val s = LocalStyle.current
    Box(modifier.height(2.dp).background(s.rule)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(deck.done.toFloat() / deck.total.coerceAtLeast(1))
            .background(s.accent))
    }
}

@Composable
private fun ModeMenu(enabled: Boolean, open: (Round) -> Unit) {
    val s = LocalStyle.current
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(withTap { expanded = true }, enabled = enabled, colors = ButtonDefaults.textButtonColors(contentColor = s.ink)) {
            Text("其他模式")
            Icon(Icons.Default.ArrowDropDown, null)
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }, containerColor = s.paper,
            shape = s.corners, modifier = Modifier.widthIn(min = 208.dp)) {
            DropdownMenuItem(text = { Text("按月选择") }, onClick = withTap { expanded = false; open(Round.MONTH) })
            DropdownMenuItem(text = { Text("相似照片 PK") }, onClick = withTap { expanded = false; open(Round.PK) })
            HorizontalDivider()
            for (name in listOf("模式三", "模式四")) {
                DropdownMenuItem(text = { Text(name) }, enabled = false, onClick = {},
                    trailingIcon = { Text("敬请期待", style = s.type.bodySmall) })
            }
        }
    }
}
