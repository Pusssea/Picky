package com.picky.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.picky.domain.*
import com.picky.ui.animation.*
import com.picky.ui.components.*
import com.picky.ui.gesture.MotionSpec as Spec
import com.picky.ui.theme.LocalStyle

data class Deck(
    val upcoming: List<Photo>,
    val previous: Pair<Photo, Decision>?,
    val done: Int,
    val total: Int,
    val trash: Int,
    val stars: Int
)

private enum class Load { READY, FAILED }

@Composable
fun SortScreen(
    deck: Deck, back: () -> Unit, queue: (Decision) -> Unit,
    choose: (Decision) -> Unit, undo: () -> Unit
) {
    val s = LocalStyle.current
    val top = deck.upcoming.firstOrNull()
    val next = deck.upcoming.getOrNull(1)
    val last = deck.previous
    val view = LocalView.current
    val scope = key(top?.key, next?.key, last?.first?.key) { rememberCoroutineScope() }
    val motion = remember(scope) {
        CardMotion(scope) { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    }
    val states = remember { mutableStateMapOf<String, Load>() }
    val ready = top != null && states[top.key] != null && (next == null || states[next.key] != null)
    val active = ready && !motion.busy
    val action by rememberUpdatedState(choose)
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = s.gap).height(56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Tool(s.icons.back, "返回", onClick = back)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${deck.done}   /   ${deck.total}", style = s.type.titleMedium)
                    Spacer(Modifier.height(5.dp))
                    Box(Modifier.width(108.dp).height(2.dp).background(s.rule)) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(deck.done.toFloat() / deck.total.coerceAtLeast(1))
                            .background(s.accent))
                    }
                }
                Tool(s.icons.undo, "撤销", last != null && !motion.busy &&
                    states[last.first.key] != null) {
                    last?.let { motion.undo(it.second, undo) }
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth().clip(androidx.compose.ui.graphics.RectangleShape)
                .onSizeChanged { motion.bounds = it }.swipe(motion, ready && states[top.key] == Load.READY) { action(it) }) {
                if (top == null) Notice("已整理 ${deck.done} 张", "返回月份", back)
                val photos = deck.upcoming + listOfNotNull(last?.first)
                for (photo in photos) key(photo.key) {
                    var ratio by remember { mutableFloatStateOf(0f) }
                    val front = if (motion.undoing) photo == last?.first else photo == top
                    val under = if (motion.undoing) photo == top else photo == next
                    DisposableEffect(photo.key) { onDispose { states.remove(photo.key) } }
                    Box(
                        Modifier.matchParentSize().zIndex(if (front) 2f else if (under) 1f else 0f)
                            .graphicsLayer {
                                if (front) {
                                    translationX = motion.offset.x
                                    translationY = motion.offset.y
                                    rotationZ = motion.angle
                                } else if (under) {
                                    val remaining = 1f - motion.progress
                                    scaleX = 1f - Spec.scaleGap * remaining
                                    scaleY = scaleX
                                    translationY = Spec.liftDp.dp.toPx() * remaining
                                    // Outside the front photo, reveal progressively to avoid showing
                                    // a different aspect ratio through the letterbox at rest.
                                    compositingStrategy = CompositingStrategy.ModulateAlpha
                                    alpha = (1f - Spec.alphaGap * remaining) *
                                        (motion.progress / Spec.revealBy).coerceAtMost(1f)
                                } else alpha = 0f
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = photo.uri, contentDescription = if (front) "当前照片" else null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.padding(horizontal = s.gap)
                                .then(if (ratio > 0f) Modifier.aspectRatio(ratio) else Modifier.fillMaxSize())
                                .clip(s.corners)
                                .drawWithContent {
                                    drawContent()
                                    if (under) drawRect(Color.Black, alpha = Spec.shade * (1f - motion.progress))
                                },
                            onSuccess = {
                                val size = it.painter.intrinsicSize
                                if (size.height > 0) ratio = size.width / size.height
                                states[photo.key] = Load.READY
                            },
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
            }
            if (top != null) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = s.gap),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val enabled = active && states[top.key] == Load.READY
                    ActionDisk(s.icons.trash, "加入待删除", s.remove, enabled) {
                        motion.choose(Decision.REMOVE, action)
                    }
                    ActionDisk(s.icons.favorite, "临时收藏", s.star, enabled, true) {
                        motion.choose(Decision.FAVORITE, action)
                    }
                    ActionDisk(s.icons.keep, "保留", s.save, enabled) {
                        motion.choose(Decision.KEEP, action)
                    }
                }
            } else Spacer(Modifier.height(66.dp + s.gap * 2))
            HorizontalDivider(Modifier.padding(horizontal = s.margin))
            Row(Modifier.fillMaxWidth().heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) {
                val colors = ButtonDefaults.textButtonColors(contentColor = s.ink)
                TextButton({ queue(Decision.REMOVE) }, Modifier.weight(1f), enabled = !motion.busy, colors = colors) {
                    QueueCount(Decision.REMOVE, deck.trash)
                }
                VerticalDivider(Modifier.height(16.dp))
                TextButton({ queue(Decision.FAVORITE) }, Modifier.weight(1f), enabled = !motion.busy, colors = colors) {
                    QueueCount(Decision.FAVORITE, deck.stars)
                }
            }
        }
        EdgeDust(motion, Modifier.matchParentSize())
    }
}

@Composable
private fun ActionDisk(
    icon: ImageVector, name: String, tint: Color, enabled: Boolean, small: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        Modifier.size(if (small) 54.dp else 66.dp)
            .clip(CircleShape).background(tint.copy(alpha = .09f))
            .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, Modifier.size(if (small) 28.dp else 32.dp),
            tint = tint.copy(alpha = if (enabled) 1f else .48f))
    }
}
