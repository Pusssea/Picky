package com.picky.ui.screens

import com.picky.ui.components.withTap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.picky.domain.Album
import com.picky.domain.MediaEntry
import com.picky.ui.theme.LocalStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun MediaRecords(album: Album?, inspect: suspend () -> List<MediaEntry>) {
    val s = LocalStyle.current
    var query by rememberSaveable { mutableStateOf("") }
    var revision by remember { mutableIntStateOf(0) }
    var entries by remember(album, revision) { mutableStateOf<List<MediaEntry>?>(null) }
    var failed by remember(album, revision) { mutableStateOf(false) }
    LaunchedEffect(album, revision) {
        if (album == null) return@LaunchedEffect
        try {
            entries = inspect()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        }
    }
    val visible = entries
    val matches by produceState<List<MediaEntry>>(emptyList(), visible, query) {
        val term = query.trim()
        value = withContext(Dispatchers.Default) {
            if (term.isEmpty()) visible.orEmpty() else visible.orEmpty().filter {
                it.name.contains(term, true) || it.folder?.path?.contains(term, true) == true
            }
        }
    }
    val trashed = remember(matches) { matches.count { it.trashed } }
    Column(Modifier.fillMaxSize().padding(horizontal = s.margin)) {
        HorizontalDivider()
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(vertical = s.gap),
            singleLine = true, label = { Text("搜索文件名或目录") })
        LazyColumn(Modifier.weight(1f)) {
            item {
                Text("仅显示 Picky 处理过且 Android 当前可见的照片。查不到时无法判断原图是否已删除，请同时核对手机自带图库。",
                    color = s.muted, style = s.type.bodyMedium)
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(when {
                        album == null || failed -> "暂时无法读取媒体库"
                        visible == null -> "正在核对…"
                        matches.isEmpty() -> "没有可见的匹配记录"
                        else -> "共 ${matches.size} 张，回收站 $trashed 张"
                    }, Modifier.weight(1f), style = s.type.titleMedium)
                    TextButton(withTap { revision++ }, enabled = failed || visible != null) { Text("刷新") }
                }
            }
            if (visible != null) items(matches, key = { it.key }) { row ->
                HorizontalDivider()
                Column(Modifier.padding(vertical = 12.dp)) {
                    Text(row.name, style = s.type.titleMedium)
                    val location = when {
                        row.trashed -> "Android 回收站"
                        row.folder?.readOnlyShare == true -> "只读共享"
                        else -> "Android 相册"
                    }
                    Text("$location · ${row.folder?.path ?: "目录未知"}", style = s.type.bodyMedium,
                        color = if (row.trashed) s.accent else s.muted)
                }
            }
        }
    }
}
