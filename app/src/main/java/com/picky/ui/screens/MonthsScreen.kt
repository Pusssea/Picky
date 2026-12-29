package com.picky.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import com.picky.domain.*
import com.picky.ui.components.*
import com.picky.ui.theme.LocalStyle

private fun monthText(key: Int) = "${key / 100} 年 ${key % 100} 月"

@Composable
fun MonthsScreen(
    album: Album, partial: Boolean, request: () -> Unit,
    resume: Deck?, continueSort: () -> Unit, start: (MonthRange) -> Unit
) {
    val s = LocalStyle.current
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    var from by rememberSaveable { mutableStateOf<Int?>(null) }
    var to by rememberSaveable { mutableStateOf<Int?>(null) }
    val range = from?.let { if (it == 0) MonthRange.Everything else MonthRange(it, to ?: it) }
    fun pick(value: MonthRange?) {
        from = value?.start
        to = value?.end
    }
    val count = album.count(range)
    val year = selected?.takeIf { it in album.years } ?: album.years.last()
    val index = album.years.indexOf(year)
    val all = range?.all == true
    Column(Modifier.fillMaxSize().padding(horizontal = s.margin)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val thumb = ((maxHeight - 336.dp) / 4).coerceIn(60.dp, 150.dp)
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth().heightIn(min = 80.dp), verticalAlignment = Alignment.CenterVertically) {
                    Wordmark()
                    Spacer(Modifier.weight(1f))
                    if (partial) TextButton(onClick = request) { Text("管理授权") }
                }
                HorizontalDivider(color = s.ink)
                Row(Modifier.fillMaxWidth().heightIn(min = 68.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("$year", style = s.type.headlineLarge)
                    Tool(s.icons.back, "上一年", index > 0) { selected = album.years[index - 1] }
                    Box(Modifier.graphicsLayer { rotationZ = 180f }) {
                        Tool(s.icons.back, "下一年", index < album.years.lastIndex) {
                            selected = album.years[index + 1]
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Row(Modifier.heightIn(min = 48.dp).toggleable(all, role = Role.Checkbox) {
                        pick(if (it) MonthRange.Everything else null)
                    }, verticalAlignment = Alignment.CenterVertically) {
                        Text("全部照片", color = if (all) s.accent else s.ink, style = s.type.bodyMedium)
                        Spacer(Modifier.width(6.dp))
                        Checkbox(all, onCheckedChange = null, modifier = Modifier.size(20.dp))
                    }
                }
                for (row in 0..3) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(s.gap)) {
                        for (column in 1..3) {
                            val month = year * 100 + row * 3 + column
                            MonthCell(
                                month, album.months[month].orEmpty(), range, thumb, Modifier.weight(1f)
                            ) { pick(MonthRange.tap(range, month)) }
                        }
                    }
                    Spacer(Modifier.height(s.gap))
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

@Composable
private fun MonthCell(month: Int, photos: List<Photo>, range: MonthRange?, thumb: Dp,
                      modifier: Modifier, onClick: () -> Unit) {
    val s = LocalStyle.current
    val enabled = photos.isNotEmpty()
    val inRange = range != null && month in range
    val picked = inRange && enabled
    val edge = picked && (month == range?.start || month == range?.end)
    val bg = if (edge) s.accent else if (inRange) s.selection else s.paper
    val fg = if (edge) s.paper else if (enabled) s.ink else s.muted.copy(alpha = .45f)
    // Draw the gutter behind the clipped thumbnail, without enlarging its touch target.
    // Empty months keep the band continuous but never gain a check or a click action.
    val band = if (range == null || !inRange) modifier else modifier.drawBehind {
        val number = month % 100
        val gap = s.gap.roundToPx().toFloat()
        val w = size.width
        val h = size.height
        val right = number % 3 != 0 && month + 1 in range
        val below = number <= 9 && month + 3 in range
        if (right) drawRect(s.selection, Offset(w / 2, 0f), Size(w / 2 + gap, h))
        if (number % 3 != 1 && month - 1 in range) drawRect(s.selection, size = Size(w / 2, h))
        if (below) drawRect(s.selection, Offset(0f, h / 2), Size(w, h / 2 + gap))
        if (number > 3 && month - 3 in range) drawRect(s.selection, size = Size(w, h / 2))
        if (right && below && month + 4 in range) drawRect(s.selection, Offset(w, h), Size(gap, gap))
    }
    Column(band.clip(s.corners).background(bg)
        .semantics { selected = picked }
        .clickable(enabled = enabled, onClick = onClick)) {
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
        Row(Modifier.fillMaxWidth().heightIn(min = 34.dp).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("${month % 100} 月", color = fg, style = s.type.titleSmall)
            Spacer(Modifier.weight(1f))
            if (enabled) Text("${photos.size}", color = if (edge) fg else s.muted,
                style = s.type.bodySmall, modifier = Modifier.semantics {
                    contentDescription = "${photos.size} 张"
                })
        }
    }
}
