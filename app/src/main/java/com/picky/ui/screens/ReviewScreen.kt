package com.picky.ui.screens

import android.app.Activity
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.picky.domain.*
import com.picky.ui.components.*
import com.picky.ui.animation.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import android.view.HapticFeedbackConstants
import com.picky.ui.theme.LocalStyle
import kotlinx.coroutines.launch

private const val BatchSize = 200

/** Keep the result listener mounted during permission changes and process recreation. */
@Composable
fun rememberTrashRequest(
    check: suspend (List<Photo>) -> Boolean, confirmed: (List<String>) -> Unit
): (List<Photo>) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    var checking by remember { mutableStateOf(false) }
    var pending by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    fun warn() {
        android.widget.Toast.makeText(context, "无法核实照片或打开回收站，请重新复核。待删记录已保留。",
            android.widget.Toast.LENGTH_LONG).show()
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        val keys = pending
        pending = emptyList()
        if (it.resultCode == Activity.RESULT_OK && keys.isNotEmpty()) confirmed(keys)
    }
    if (checking) androidx.compose.ui.window.Dialog(onDismissRequest = {}) { CircularProgressIndicator() }
    return { photos ->
        if (!checking && pending.isEmpty() && photos.isNotEmpty()) {
            checking = true
            scope.launch {
                try {
                    if (!check(photos) || !lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                        warn()
                        return@launch
                    }
                    val intent = MediaStore.createTrashRequest(context.contentResolver,
                        photos.map { Uri.parse(it.uri) }, true)
                    pending = ArrayList(photos.map { it.key })
                    launcher.launch(IntentSenderRequest.Builder(intent.intentSender).build())
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    pending = emptyList()
                    warn()
                } finally {
                    checking = false
                }
            }
        }
    }
}

@Composable
fun ReviewScreen(
    kind: Decision, photos: List<Photo>, deck: Deck?, options: com.picky.data.Options, album: Album, filedCount: Int,
    file: (List<Photo>, Folder, Boolean) -> Unit, undoFiling: () -> Unit,
    show: (Decision?) -> Unit, change: (Photo, Decision, Decision) -> Unit, trash: (List<Photo>) -> Unit
) {
    val s = LocalStyle.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val view = LocalView.current
    val removing = kind == Decision.REMOVE
    val undoEnabled = options.undoEnabled
    var selected by rememberSaveable(kind) { mutableStateOf<String?>(null) }
    val preview = selected?.let { key -> photos.find { it.key == key } }
    val eligible = remember(photos, removing) {
        if (removing) photos.filter { it.folder?.readOnlyShare == false } else emptyList()
    }
    val reviewed = remember(eligible) { eligible.take(BatchSize) }
    val excluded = photos.size - eligible.size
    var confirm by remember(photos) { mutableStateOf(false) }
    var choosing by rememberSaveable(kind) { mutableStateOf(false) }
    var picked by rememberSaveable(kind) { mutableStateOf(listOf<String>()) }
    var filing by rememberSaveable(kind) { mutableStateOf(false) }
    val batch = remember(photos, picked, preview) {
        when {
            preview != null -> listOf(preview)
            picked.isEmpty() -> emptyList()
            else -> {
                val keys = picked.toSet()
                photos.filter { it.key in keys }
            }
        }
    }
    fun resetSelection() {
        choosing = false
        picked = emptyList()
        selected = null
        filing = false
    }
    fun removeFromList(photo: Photo, next: Decision = Decision.KEEP) {
        resetSelection()
        change(photo, kind, next)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(if (!removing) "已取消收藏" else if (next == Decision.KEEP) "已保留" else "已加入临时收藏",
                if (undoEnabled) "撤回" else null, duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                change(photo, next, kind)
            }
        }
    }
    val goBack = { if (choosing || preview != null) resetSelection() else show(null) }
    BackHandler { goBack() }
    Box(Modifier.fillMaxSize()) {
        Column {
            Row(Modifier.fillMaxWidth().padding(horizontal = s.gap).heightIn(min = 60.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Tool(s.icons.back, "返回", onClick = goBack)
                for (tab in listOf(Decision.REMOVE, Decision.FAVORITE)) {
                    Tab(selected = kind == tab, onClick = withTap { selected = null; show(tab) },
                        modifier = Modifier.weight(1f), selectedContentColor = s.ink, unselectedContentColor = s.muted) {
                        Column(Modifier.heightIn(min = 48.dp), verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            QueueCount(tab, if (tab == Decision.REMOVE) deck?.trash ?: 0 else deck?.stars ?: 0)
                            Spacer(Modifier.height(5.dp))
                            Box(Modifier.width(28.dp).height(2.dp)
                                .background(if (kind == tab) s.accent else s.paper))
                        }
                    }
                }
            }
            if (!removing && preview == null) {
                Row(Modifier.fillMaxWidth().padding(horizontal = s.gap),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (choosing) {
                        TextButton(withTap { resetSelection() }) { Text("取消") }
                        Text("已选 ${batch.size} 张", Modifier.weight(1f), style = s.type.bodyMedium)
                        TextButton(withTap {
                            picked = if (batch.size == minOf(BatchSize, photos.size)) emptyList()
                                else photos.take(BatchSize).map { it.key }
                        }) {
                            Text(if (batch.size == minOf(BatchSize, photos.size)) "取消全选"
                                else if (photos.size > BatchSize) "前 $BatchSize 张" else "全选")
                        }
                    } else {
                        TextButton(withTap { filing = true }) { Text("新建相册") }
                        Spacer(Modifier.weight(1f))
                        if (undoEnabled && filedCount > 0) {
                            TextButton(withTap(undoFiling)) { Text("撤回存入 $filedCount 张") }
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                when {
                    preview != null && removing -> key(preview.key) {
                        RestorePhoto(preview, options.strength, { selected = null }) { removeFromList(preview, it) }
                    }
                    preview != null -> Box(
                        Modifier.fillMaxSize().tapTarget(onClickLabel = "关闭预览") { selected = null },
                        contentAlignment = Alignment.Center
                    ) {
                        FittedPhoto(preview.uri, "照片预览", Modifier.previewPhoto(preview.uri))
                    }
                    photos.isEmpty() -> Notice("暂无照片")
                    else -> key(kind) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(104.dp), contentPadding = PaddingValues(s.gap),
                            horizontalArrangement = Arrangement.spacedBy(s.gap / 2),
                            verticalArrangement = Arrangement.spacedBy(s.gap / 2)
                        ) {
                            itemsIndexed(photos, key = { _, photo -> photo.key }) { index, photo ->
                                val checked = photo.key in picked
                                val action = if (choosing) Modifier.toggleTarget(checked, role = Role.Checkbox,
                                    enabled = checked || picked.size < BatchSize) {
                                    picked = if (it) picked + photo.key else picked - photo.key
                                } else Modifier.tapTarget { selected = photo.key }
                                Box(Modifier.aspectRatio(1f).clip(s.corners).background(s.rule)
                                    .previewPhoto(photo.uri, thumbnail = true).then(action)) {
                                    AsyncImage(photo.uri, "第 ${index + 1} 张", Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop)
                                    if (photo.folder?.readOnlyShare == true || (removing && photo.folder == null)) {
                                        Text(if (photo.folder == null) "目录未知" else "只读",
                                            Modifier.align(Alignment.BottomStart).padding(6.dp)
                                                .background(s.paper, s.corners).padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = s.type.labelMedium, color = s.ink)
                                    }
                                    if (choosing) {
                                        Box(Modifier.align(Alignment.TopEnd).padding(6.dp)
                                            .size(24.dp).background(if (checked) s.accent else s.paper,
                                                androidx.compose.foundation.shape.CircleShape),
                                            contentAlignment = Alignment.Center) {
                                            if (checked) Icon(s.icons.keep, null, tint = s.paper)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (!removing && photos.isNotEmpty()) {
                Column(Modifier.padding(horizontal = s.margin, vertical = s.gap)) {
                    val unsupported = batch.any { it.folder?.movable != true } ||
                        batch.map { it.folder?.volume }.distinct().size > 1
                    if (batch.any { it.folder?.readOnlyShare == true })
                        Text("包含只读共享照片，请在手机自带图库中移动原图。", style = s.type.bodySmall, color = s.muted)
                    else if (unsupported) Text("请选择同一存储中 Pictures 或 DCIM 目录下的照片。",
                        style = s.type.bodySmall, color = s.muted)
                    PrimaryAction(if (preview == null && !choosing) "选择照片存到 Android 相册" else "存到 Android 相册",
                        enabled = !unsupported && (!choosing || batch.isNotEmpty())) {
                        if (preview == null && !choosing) choosing = true else filing = true
                    }
                    if (preview != null) {
                        TextButton(withTap { removeFromList(preview) }, Modifier.align(Alignment.CenterHorizontally)) { Text("取消收藏") }
                    }
                }
            } else if (removing && photos.isNotEmpty()) {
                Column(Modifier.padding(horizontal = s.margin, vertical = s.gap)) {
                    if (preview != null) {
                        PrimaryAction("改为保留") { removeFromList(preview) }
                    } else {
                        if (excluded > 0) Text("$excluded 张来自只读或未知目录，将保留在列表中。请在手机自带图库中处理。",
                            Modifier.padding(bottom = s.gap), style = s.type.bodySmall, color = s.muted)
                        val batch = if (eligible.size > BatchSize) "前 " else ""
                        PrimaryAction(if (reviewed.isEmpty()) "没有可回收的照片" else "将 $batch${reviewed.size} 张移入 Android 回收站",
                            enabled = reviewed.isNotEmpty(), color = s.accent) { confirm = true }
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp))
    }
    if (filing && !removing) {
        FileStarsDialog(album, batch, { filing = false }) { folder, create ->
            resetSelection()
            file(batch, folder, create)
        }
    }
    if (confirm) {
        val managed = LocalContext.current.managesMedia()
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("移入 Android 回收站？") },
            text = {
                val note = if (managed) "系统可能不再提示。" else "取消后保留待删记录。"
                val scope = if (excluded == 0) "本次处理" else "跳过只读和未知目录，处理"
                Text("$scope ${reviewed.size} 张，恢复期限由系统决定。$note\n\n通过兼容应用运行时，手机自带图库可能不会同步。")
            },
            dismissButton = { TextButton(onClick = withTap { confirm = false }) { Text("取消") } },
            confirmButton = {
                TextButton(onClick = withTap { confirm = false; trash(reviewed) }) { Text(if (managed) "确认移入回收站" else "继续确认") }
            }
        )
    }
}

@Composable
private fun RestorePhoto(photo: Photo, strength: Int, close: () -> Unit, restore: (Decision) -> Unit) {
    val s = LocalStyle.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val motion = remember(scope, strength) {
        CardMotion(scope, strength / 100f, Targets(emptyList()), selection = true) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }
    var ready by remember { mutableStateOf(false) }
    val reduced = rememberReducedMotion()
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        TextButton(withTap { restore(Decision.FAVORITE) }, enabled = !motion.busy) {
            Icon(s.icons.favorite, null, tint = s.starIcon)
            Spacer(Modifier.width(6.dp))
            Text("改为收藏", color = s.ink)
        }
        Box(Modifier.weight(1f).fillMaxWidth().clip(androidx.compose.ui.graphics.RectangleShape)
            .onSizeChanged { motion.bounds = it }.swipe(motion, ready, commit = restore),
            contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxSize().tapTarget(onClick = close).graphicsLayer {
                translationX = motion.visualOffset.x
                translationY = motion.visualOffset.y
            }, contentAlignment = Alignment.Center) {
                FittedPhoto(photo.uri, "待删除照片，右滑保留，上滑收藏",
                    Modifier.previewPhoto(photo.uri), onLoaded = { ready = true })
            }
            EdgeDust(motion, reduced, Modifier.matchParentSize())
        }
    }
}
