package com.picky.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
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
    resume: Deck?, continueSort: () -> Unit, start: (MonthRange) -> Unit
) {
    val s = LocalStyle.current
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    // Keep the first tap distinct from the chronological start of a reverse selection.
    var anchor by rememberSaveable { mutableStateOf<Int?>(null) }
    var end by rememberSaveable { mutableStateOf<Int?>(null) }
    val range = anchor?.let { first ->
        val last = end ?: first
        if (first == 0) MonthRange.Everything else MonthRange(minOf(first, last), maxOf(first, last))
    }
    val count = album.count(range)
    val year = selected?.takeIf { it in album.years } ?: album.years.last()
    val index = album.years.indexOf(year)
    val all = range?.all == true
    Column(Modifier.fillMaxSize().padding(horizontal = s.margin)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val thumb = ((maxHeight - 160.dp) / 4 - 36.dp - s.monthInset).coerceIn(60.dp, 150.dp)
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth().heightIn(min = 80.dp), verticalAlignment = Alignment.CenterVertically) {
                    Wordmark()
                    Spacer(Modifier.weight(1f))
                    if (partial) TextButton(onClick = request) { Text("管理授权") }
                }
                HorizontalDivider(color = s.ink)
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
                        anchor = if (it) 0 else null
                        end = null
                    }, verticalAlignment = Alignment.CenterVertically) {
                        Text("全部照片", color = if (all) s.accent else s.ink, style = s.type.bodyMedium)
                        Spacer(Modifier.width(6.dp))
                        Checkbox(all, onCheckedChange = null, modifier = Modifier.size(20.dp))
                    }
                }
                for (row in 0..3) {
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        for (column in 1..3) {
                            val month = year * 100 + row * 3 + column
                            MonthCell(
                                month, album.months[month].orEmpty(), range, month == anchor,
                                thumb, Modifier.weight(1f).fillMaxHeight()
                            ) {
                                val next = MonthRange.tap(range, month)
                                if (next == null || next.start == next.end) {
                                    anchor = next?.start
                                    end = null
                                } else end = month
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider()
        val continuing = range == null && resume != null
        if (range != null || resume != null) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                if (range != null) {
                    val label = when {
                        all -> "全部照片"
                        range.start == range.end -> monthText(range.start)
                        else -> "${monthText(range.start)} – ${monthText(range.end)}"
                    }
                    Text(label, Modifier.weight(1f), style = s.type.bodyMedium)
                    Text("$count 张", style = s.type.bodyMedium, color = s.muted)
                } else {
                    Text("上次整理", Modifier.weight(1f), color = s.muted)
                    Text("${resume?.done} / ${resume?.total}")
                }
            }
        } else Spacer(Modifier.height(48.dp))
        PrimaryAction(
            if (continuing) "继续整理" else if (range == null) "选择月份" else "开始整理",
            enabled = count > 0 || continuing
        ) {
            if (range != null) start(range) else continueSort()
        }
        Spacer(Modifier.height(s.gap))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthCell(month: Int, photos: List<Photo>, range: MonthRange?, anchor: Boolean, thumb: Dp,
                      modifier: Modifier, onClick: () -> Unit) {
    val s = LocalStyle.current
    val enabled = photos.isNotEmpty()
    val inRange = range != null && month in range
    val picked = inRange && enabled
    val fg = if (anchor) s.paper else if (enabled) s.ink else s.muted.copy(alpha = .45f)
    // Only round the outside corners of the band. The photo keeps its own inset and radius.
    val number = month % 100
    val left = number % 3 != 1 && range != null && month - 1 in range
    val right = number % 3 != 0 && range != null && month + 1 in range
    val above = number > 3 && range != null && month - 3 in range
    val below = number <= 9 && range != null && month + 3 in range
    val band = RoundedCornerShape(
        topStart = if (above || left) 0.dp else s.monthRadius,
        topEnd = if (above || right) 0.dp else s.monthRadius,
        bottomStart = if (below || left) 0.dp else s.monthRadius,
        bottomEnd = if (below || right) 0.dp else s.monthRadius
    )
    Column(modifier.background(if (inRange) s.selection else Color.Transparent, band)
        .clip(RoundedCornerShape(s.monthRadius))
        .background(if (anchor) s.accent else Color.Transparent)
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
            if (enabled) Text("${photos.size}", color = if (anchor) fg else s.muted,
                style = s.type.bodySmall, modifier = Modifier.align(Alignment.CenterVertically).semantics {
                    contentDescription = "${photos.size} 张"
                })
        }
    }
}
