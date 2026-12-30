package com.picky.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlin.math.ceil
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import com.picky.domain.*
import com.picky.ui.components.*
import com.picky.ui.theme.LocalStyle

private fun monthText(key: Int) = "${key / 100} 年 ${key % 100} 月"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthsScreen(
    album: Album, partial: Boolean, request: () -> Unit,
    settings: () -> Unit, resume: Deck?, queue: (Decision) -> Unit, continueSort: () -> Unit, start: (Set<Int>, Boolean) -> Unit
) {
    val s = LocalStyle.current
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    var selection by rememberSaveable { mutableStateOf(intArrayOf()) }
    val range = selection.toSet().intersect(album.months.keys)
    val count = album.count(range)
    val year = selected?.takeIf { it in album.years } ?: album.years.lastOrNull() ?: 0
    val index = album.years.indexOf(year)
    val all = range.isNotEmpty() && range.size == album.months.size
    Column(Modifier.fillMaxSize().padding(horizontal = s.margin)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val thumb = ((maxHeight - 216.dp) / 4 - 40.dp - s.monthInset).coerceIn(60.dp, 150.dp)
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth().heightIn(min = 80.dp), verticalAlignment = Alignment.CenterVertically) {
                    Wordmark()
                    Spacer(Modifier.weight(1f))
                    if (partial) TextButton(onClick = request) { Text("管理授权") }
                    Tool(Icons.Outlined.Settings, "设置", onClick = settings)
                }
                HorizontalDivider(color = s.ink)
                if (album.folders.keys.any { it.readOnlyShare }) {
                    Text("共享目录中的原图只读。移动或删除请到手机自带图库操作。",
                        Modifier.padding(top = s.gap), style = s.type.bodySmall, color = s.muted)
                }
                if (year != 0) {
                    OutlinedButton(onClick = { start(emptySet(), true) },
                        modifier = Modifier.fillMaxWidth().padding(top = s.gap).heightIn(min = s.touchMin),
                        shape = s.corners, colors = ButtonDefaults.outlinedButtonColors(contentColor = s.ink)) {
                        val pending = (resume?.groupsTotal ?: 0) - (resume?.groupsDone ?: 0)
                        Text(if (pending > 0) "继续相似照片 PK" else "相似照片 PK", style = s.type.titleMedium)
                        Spacer(Modifier.weight(1f))
                        if (pending > 0) Text("剩 $pending 组", Modifier.padding(end = s.gap),
                            color = s.muted, style = s.type.bodyMedium)
                        Box(Modifier.graphicsLayer { rotationZ = 180f }) { Icon(s.icons.back, null) }
                    }
                }
                if (year == 0) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("没有待整理的照片", style = s.type.titleLarge)
                        Text("已处理和自定义相册里的照片已跳过", color = s.muted,
                            modifier = Modifier.padding(top = s.gap))
                    }
                } else {
                    FlowRow(Modifier.fillMaxWidth().heightIn(min = 68.dp),
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(Modifier.align(Alignment.CenterVertically), verticalAlignment = Alignment.CenterVertically) {
                            Text("$year", style = s.type.headlineLarge)
                            Tool(s.icons.back, "上一年", index > 0) { selected = album.years[index - 1] }
                            Box(Modifier.graphicsLayer { rotationZ = 180f }) {
                                Tool(s.icons.back, "下一年", index < album.years.lastIndex) {
                                    selected = album.years[index + 1]
                                }
                            }
                        }
                        Row(Modifier.align(Alignment.CenterVertically).heightIn(min = s.touchMin).toggleable(all, role = Role.Checkbox) {
                            selection = if (it) album.months.keys.toIntArray() else intArrayOf()
                        }, verticalAlignment = Alignment.CenterVertically) {
                            Text("全部待整理", color = if (all) s.accent else s.ink, style = s.type.bodyMedium)
                            Spacer(Modifier.width(6.dp))
                            Checkbox(all, onCheckedChange = null, modifier = Modifier.size(20.dp))
                        }
                    }
                    MonthGrid(year, thumb, album, range) { selection = it.toIntArray() }
                }
            }
        }
        HorizontalDivider()
        val continuing = range.isEmpty() && resume != null && resume.match == null &&
            resume.done < resume.total
        if (resume != null && (resume.trash > 0 || resume.stars > 0)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("待整理 ${album.photos.size} 张", Modifier.weight(1f), style = s.type.bodyMedium, color = s.muted)
                for (kind in listOf(Decision.REMOVE, Decision.FAVORITE)) {
                    TextButton({ queue(kind) }, colors = ButtonDefaults.textButtonColors(contentColor = s.ink)) {
                        QueueCount(kind, if (kind == Decision.REMOVE) resume.trash else resume.stars)
                    }
                }
            }
        }
        if (range.isNotEmpty() || continuing) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                if (range.isNotEmpty()) {
                    val label = when {
                        all -> "全部待整理"
                        range.size == 1 -> monthText(range.first())
                        else -> "已选 ${range.size} 个月"
                    }
                    Text(label, Modifier.weight(1f), style = s.type.bodyMedium)
                    Text("$count 张", style = s.type.bodyMedium, color = s.muted)
                } else {
                    Text("上次整理", Modifier.weight(1f), color = s.muted)
                    Text("${resume?.done} / ${resume?.total}")
                }
            }
        } else Spacer(Modifier.height(48.dp))
        if (year != 0 || continuing) PrimaryAction(
            when {
                continuing -> "继续整理"
                range.isEmpty() -> "选择月份"
                else -> "开始整理"
            },
            enabled = count > 0 || continuing
        ) {
            if (range.isNotEmpty()) start(range, false) else continueSort()
        }
        Spacer(Modifier.height(s.gap))
    }
}

@Composable
private fun MonthGrid(year: Int, thumb: Dp, album: Album, range: Set<Int>, update: (Set<Int>) -> Unit) {
    val cells = remember(year) { mutableMapOf<Int, LayoutCoordinates>() }
    var grid by remember(year) { mutableStateOf<LayoutCoordinates?>(null) }
    val current by rememberUpdatedState(range)
    val haptic = LocalHapticFeedback.current
    Column(Modifier.onGloballyPositioned { grid = it }
        .pointerInput(year, album.months.keys) {
            fun hit(point: Offset): Int? {
                val parent = grid?.takeIf { it.isAttached } ?: return null
                return cells.entries.firstOrNull { (_, cell) ->
                    cell.isAttached && parent.localBoundingBoxOf(cell, clipBounds = false).contains(point)
                }?.key
            }
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val first = hit(down.position) ?: return@awaitEachGesture
                val press = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val picked = current.toMutableSet()
                picked.add(first)
                update(picked)
                var last = down.position
                do {
                    // Consume UP before the individual cell can toggle the first month off.
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == press.id } ?: break
                    if (change.isConsumed) break
                    change.consume()
                    val delta = change.position - last
                    val steps = ceil(delta.getDistance() / 6.dp.toPx()).toInt().coerceAtLeast(1)
                    var changed = false
                    for (i in 1..steps) {
                        hit(last + delta * (i.toFloat() / steps))?.let { if (picked.add(it)) changed = true }
                    }
                    if (changed) update(picked)
                    last = change.position
                } while (change.pressed)
            }
        }) {
        for (row in 0..3) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                for (column in 1..3) {
                    val month = year * 100 + row * 3 + column
                    val photos = album.months[month].orEmpty()
                    MonthCell(month, photos, month in range, thumb,
                        Modifier.weight(1f).fillMaxHeight().onGloballyPositioned {
                            if (photos.isNotEmpty()) cells[month] = it else cells.remove(month)
                        }) { update(range.toggleMonth(month)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthCell(month: Int, photos: List<Photo>, picked: Boolean, thumb: Dp,
                      modifier: Modifier, onClick: () -> Unit) {
    val s = LocalStyle.current
    val enabled = photos.isNotEmpty()
    val fg = if (enabled) s.ink else s.muted.copy(alpha = .45f)
    Column(modifier.padding(2.dp).clip(RoundedCornerShape(s.monthRadius))
        .background(if (picked) s.selection else Color.Transparent)
        .semantics { selected = picked }
        .clickable(enabled = enabled, onClick = onClick)
        .padding(start = s.monthInset, top = s.monthInset, end = s.monthInset)) {
        Box(Modifier.fillMaxWidth().height(thumb).clip(s.corners).background(s.rule.copy(alpha = .52f))) {
            if (enabled) AsyncImage(
                photos.first().uri, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop
            )
            if (picked) Box(Modifier.align(Alignment.TopEnd).padding(5.dp)
                .size(21.dp).background(s.accent, androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center) {
                Icon(s.icons.keep, null, Modifier.size(16.dp), tint = s.paper)
            }
        }
        FlowRow(Modifier.fillMaxWidth().heightIn(min = 36.dp).padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.Center) {
            Text("${month % 100} 月", Modifier.align(Alignment.CenterVertically).padding(end = 4.dp), color = fg, style = s.type.titleSmall)
            if (enabled) Text("${photos.size}", color = if (picked) s.ink else s.muted,
                style = s.type.bodySmall, modifier = Modifier.align(Alignment.CenterVertically).semantics {
                    contentDescription = "${photos.size} 张"
                })
        }
    }
}
