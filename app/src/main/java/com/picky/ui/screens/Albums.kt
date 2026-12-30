package com.picky.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.picky.data.Options
import com.picky.domain.*
import com.picky.ui.components.*
import com.picky.ui.theme.LocalStyle

private val swatches = listOf(
    Color(0xFFDC635B), Color(0xFFE59332), Color(0xFF3AA879),
    Color(0xFF4088CB), Color(0xFF9569CB), Color(0xFFCD6397)
)
private val labels = listOf("珊瑚红", "琥珀橙", "松石绿", "湖蓝", "紫罗兰", "玫瑰粉")
private fun Options.tint(folder: Folder) =
    swatches[colors[folder.id]?.takeIf { it in swatches.indices }
        ?: Math.floorMod(folder.id.hashCode(), swatches.size)]

@Composable
fun AlbumPreferences(album: Album, options: Options, change: (Options) -> Unit) {
    val s = LocalStyle.current
    val visible = remember(options.pinned, album) { options.visible(album) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var palette by rememberSaveable { mutableStateOf<String?>(null) }
    Row(Modifier.fillMaxWidth().clickable { editing = true }.heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("收藏夹相册", Modifier.weight(1f), style = s.type.titleMedium)
        Text("${visible.size} / 4", style = s.type.bodyMedium, color = s.muted)
        Text("管理", color = s.accent)
    }
    Text("上滑对准 Android 相册可移动原图，居中松手仅临时收藏。", color = s.muted, style = s.type.bodyMedium)
    if (!editing) return
    val folders = remember(album) { album.destinations }
    Dialog(onDismissRequest = { editing = false }) {
        Surface(shape = s.corners, color = s.paper) {
            Column(Modifier.padding(16.dp)) {
                Text("收藏夹相册", style = s.type.titleLarge)
                Text("最多勾选 4 个，点配色调整底色。仅支持在同一存储的 Pictures 和 DCIM 目录内移动。",
                    Modifier.padding(vertical = 10.dp), color = s.muted, style = s.type.bodySmall)
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(folders, key = { it.id }) { folder ->
                        val selected = folder in visible
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.weight(1f).heightIn(min = 64.dp)
                                .toggleable(selected, enabled = selected || visible.size < 4, role = Role.Checkbox) {
                                    val ids = options.pinned ?: visible.mapTo(mutableSetOf()) { item -> item.id }
                                    change(options.copy(pinned = if (it) ids + folder.id else ids - folder.id))
                                }, verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(selected, onCheckedChange = null, enabled = selected || visible.size < 4)
                                Column(Modifier.padding(start = 10.dp)) {
                                    Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(folder.path, color = s.muted, style = s.type.bodySmall,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            TextButton({ palette = folder.id }) {
                                Text("配色", color = s.ink, style = s.type.labelMedium,
                                    modifier = Modifier.background(options.tint(folder).copy(alpha = .16f), s.corners)
                                        .padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
                TextButton({ editing = false }, Modifier.align(Alignment.End)) { Text("完成") }
            }
        }
    }
    folders.find { it.id == palette }?.let { folder ->
        AlertDialog(onDismissRequest = { palette = null }, title = { Text(folder.name) },
            text = {
                Column {
                    for (row in swatches.indices.chunked(3)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            for (index in row) {
                                IconButton({
                                    change(options.copy(colors = options.colors + (folder.id to index)))
                                    palette = null
                                }) {
                                    Box(Modifier.size(32.dp).background(swatches[index], CircleShape)
                                        .semantics { contentDescription = labels[index] }, contentAlignment = Alignment.Center) {
                                        if (options.tint(folder) == swatches[index])
                                            Icon(s.icons.keep, "已选", tint = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }, confirmButton = { TextButton({ palette = null }) { Text("取消") } })
    }
}

@Composable
fun AlbumShortcuts(folders: List<Folder>, options: Options, album: Album, enabled: Boolean, open: (Folder) -> Unit) {
    if (folders.isEmpty()) return
    val s = LocalStyle.current
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = s.gap),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        for (folder in folders) {
            val tint = options.tint(folder)
            Box(Modifier.heightIn(min = s.touchMin).clickable(enabled = enabled) { open(folder) },
                contentAlignment = Alignment.Center) {
                Row(Modifier.background(tint.copy(alpha = .14f), s.corners).padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(folder.name, Modifier.widthIn(max = 112.dp), maxLines = 1,
                        overflow = TextOverflow.Ellipsis, style = s.type.labelMedium)
                    Text(album.folders.getValue(folder).size.toString(), style = s.type.labelMedium)
                }
            }
        }
    }
}

@Composable
fun AlbumTargets(targets: Targets, options: Options, active: Folder?, ready: Boolean, reduced: Boolean) {
    val s = LocalStyle.current
    Column(Modifier.fillMaxWidth().zIndex(4f).background(s.paper.copy(alpha = .97f))) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            targets.slots.forEachIndexed { index, folder ->
                val chosen = ready && folder == active
                val tint = folder?.let { options.tint(it) } ?: s.star
                val lift by animateFloatAsState(if (chosen) 1f else 0f, tween(if (reduced) 0 else 140), label = "album")
                Column(Modifier.weight(targets.weight(index).toFloat()).padding(4.dp)
                    .graphicsLayer {
                        if (!reduced) {
                            translationY = -4.dp.toPx() * lift
                            scaleX = 1f + .05f * lift
                            scaleY = scaleX
                        }
                    }.clip(s.corners).background(tint.copy(alpha = .08f + .22f * lift))
                    .border(if (chosen) 2.dp else 0.dp, if (chosen) tint else Color.Transparent, s.corners)
                    .padding(horizontal = 3.dp, vertical = 8.dp).semantics { selected = chosen },
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.height(22.dp), contentAlignment = Alignment.Center) {
                        if (chosen) Icon(s.icons.keep, "已选", Modifier.size(20.dp))
                        else if (folder == null) Icon(s.icons.favorite, null, Modifier.size(20.dp), tint = s.starIcon)
                        else Spacer(Modifier.width(18.dp).height(2.dp).background(tint))
                    }
                    Text(folder?.name ?: "临时收藏", style = s.type.labelMedium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (active != null && ready) {
            Text("移至 Android 相册 · ${active.path}", Modifier.align(Alignment.CenterHorizontally)
                .padding(horizontal = s.gap).padding(bottom = 6.dp), color = s.ink,
                style = s.type.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun FolderScreen(folder: Folder, photos: List<Photo>, close: () -> Unit) {
    val s = LocalStyle.current
    var key by rememberSaveable(folder.id) { mutableStateOf<String?>(null) }
    val preview = photos.find { it.key == key }
    val back = { if (preview == null) close() else key = null }
    BackHandler { back() }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = s.gap),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tool(s.icons.back, "返回", onClick = back)
            Text(folder.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = s.type.titleLarge)
            Text("${photos.size} 张", color = s.muted)
        }
        Text("Android · ${folder.path}", Modifier.padding(horizontal = s.gap), color = s.muted,
            style = s.type.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (preview != null) {
            Box(Modifier.fillMaxSize().clickable { key = null }, contentAlignment = Alignment.Center) {
                FittedPhoto(preview.uri, "照片预览", Modifier.previewPhoto(preview.uri))
            }
        } else LazyVerticalGrid(columns = GridCells.Adaptive(104.dp), contentPadding = PaddingValues(s.gap),
            horizontalArrangement = Arrangement.spacedBy(s.gap / 2), verticalArrangement = Arrangement.spacedBy(s.gap / 2)) {
            itemsIndexed(photos, key = { _, photo -> photo.key }) { index, photo ->
                AsyncImage(photo.uri, "预览第 ${index + 1} 张", contentScale = ContentScale.Crop,
                    modifier = Modifier.aspectRatio(1f).clip(s.corners).background(s.rule)
                        .previewPhoto(photo.uri, thumbnail = true).clickable { key = photo.key })
            }
        }
    }
}
