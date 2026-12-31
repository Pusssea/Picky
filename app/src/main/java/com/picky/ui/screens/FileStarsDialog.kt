package com.picky.ui.screens

import com.picky.ui.components.tapTarget
import com.picky.ui.components.withTap
import android.provider.MediaStore
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.picky.domain.*
import com.picky.ui.theme.LocalStyle

@Composable
internal fun FileStarsDialog(
    album: Album, photos: List<Photo>, close: () -> Unit, save: (Folder, Boolean) -> Unit
) {
    val s = LocalStyle.current
    var creating by rememberSaveable { mutableStateOf(photos.isEmpty()) }
    var input by rememberSaveable { mutableStateOf("") }
    val volume = photos.firstOrNull()?.folder?.volume ?: MediaStore.VOLUME_EXTERNAL_PRIMARY
    val target = newAlbumFolder(volume, input)
    val duplicate = target != null && album.folders.keys.any { it.id.equals(target.id, true) }
    val folders = remember(album, photos) { album.destinations.filter { photos.canFileIn(it) } }
    val valid = !duplicate && target != null && (photos.isEmpty() || photos.canFileIn(target))
    val back = { if (creating && photos.isNotEmpty()) creating = false else close() }
    AlertDialog(
        onDismissRequest = back,
        title = { Text(if (creating) "新建相册" else "存到 Android 相册") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(s.gap)) {
                if (photos.isNotEmpty()) Text("将 ${photos.size} 张原图移到 Android 目录。兼容应用可能无法同步到手机自带图库。",
                    style = s.type.bodyMedium, color = s.muted)
                if (creating) {
                    OutlinedTextField(input, { input = it }, singleLine = true,
                        label = { Text("相册名称") }, modifier = Modifier.fillMaxWidth(),
                        isError = input.isNotEmpty() && !valid,
                        supportingText = {
                            Text(when {
                                duplicate -> "相册已存在，请换个名称"
                                input.isNotEmpty() && !valid -> "请换个名称，避开特殊字符和应用目录名"
                                else -> "存入首张照片时创建 Android 目录。"
                            })
                        })
                } else {
                    TextButton(withTap { creating = true }) { Text("新建相册") }
                    if (folders.isEmpty()) Text("暂无其他可用相册", color = s.muted)
                    LazyColumn(Modifier.heightIn(max = 340.dp)) {
                        items(folders, key = { it.id }) { folder ->
                            HorizontalDivider()
                            Column(Modifier.fillMaxWidth().tapTarget { save(folder, false) }
                                .padding(vertical = 12.dp)) {
                                Text(folder.name, style = s.type.titleMedium)
                                Text(folder.path, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    color = s.muted, style = s.type.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(withTap(back)) { Text(if (creating && photos.isNotEmpty()) "返回" else "取消") } },
        confirmButton = {
            if (creating) TextButton(withTap { target?.let { save(it, true) } }, enabled = valid) {
                Text(if (photos.isEmpty()) "新建" else "新建并存入")
            }
        }
    )
}
