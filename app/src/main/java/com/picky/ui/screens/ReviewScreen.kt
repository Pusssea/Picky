package com.picky.ui.screens

import android.app.Activity
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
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
import com.picky.ui.theme.LocalStyle
import kotlinx.coroutines.launch

private const val BatchSize = 200

/** Keep the result listener mounted during permission changes and process recreation. */
@Composable
fun rememberTrashRequest(confirmed: (List<String>) -> Unit): (List<Photo>) -> Unit {
    val context = LocalContext.current
    var pending by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        if (it.resultCode == Activity.RESULT_OK && pending.isNotEmpty()) confirmed(pending)
        pending = emptyList()
    }
    return { photos ->
        if (pending.isEmpty() && photos.isNotEmpty()) {
            try {
                val intent = MediaStore.createTrashRequest(context.contentResolver,
                    photos.map { Uri.parse(it.uri) }, true)
                pending = ArrayList(photos.map { it.key })
                launcher.launch(IntentSenderRequest.Builder(intent.intentSender).build())
            } catch (_: Exception) {
                pending = emptyList()
                android.widget.Toast.makeText(context, "无法打开系统回收站，照片仍在列表中",
                    android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }
}

@Composable
fun ReviewScreen(
    kind: Decision, photos: List<Photo>, deck: Deck, undoEnabled: Boolean,
    show: (Decision?) -> Unit, change: (Photo, Decision?) -> Unit, trash: (List<Photo>) -> Unit
) {
    val s = LocalStyle.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val removing = kind == Decision.REMOVE
    var selected by rememberSaveable(kind) { mutableStateOf<String?>(null) }
    val preview = selected?.let { key -> photos.find { it.key == key } }
    var confirm by remember(photos) { mutableStateOf(false) }
    val goBack = { if (preview == null) show(null) else selected = null }
    BackHandler { goBack() }
    Box(Modifier.fillMaxSize()) {
        Column {
            Row(Modifier.fillMaxWidth().padding(horizontal = s.gap).heightIn(min = 60.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Tool(s.icons.back, "返回", onClick = goBack)
                for (tab in listOf(Decision.REMOVE, Decision.FAVORITE)) {
                    Tab(selected = kind == tab, onClick = { selected = null; show(tab) },
                        modifier = Modifier.weight(1f), selectedContentColor = s.ink, unselectedContentColor = s.muted) {
                        Column(Modifier.heightIn(min = 48.dp), verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            QueueCount(tab, if (tab == Decision.REMOVE) deck.trash else deck.stars)
                            Spacer(Modifier.height(5.dp))
                            Box(Modifier.width(28.dp).height(2.dp)
                                .background(if (kind == tab) s.accent else s.paper))
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                when {
                    preview != null -> Box(
                        Modifier.fillMaxSize().clickable(onClickLabel = "关闭预览") { selected = null },
                        contentAlignment = Alignment.Center
                    ) {
                        FittedPhoto(preview.uri, "照片预览")
                    }
                    photos.isEmpty() -> Notice("暂无照片")
                    else -> key(kind) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(104.dp), contentPadding = PaddingValues(s.gap),
                            horizontalArrangement = Arrangement.spacedBy(s.gap / 2),
                            verticalArrangement = Arrangement.spacedBy(s.gap / 2)
                        ) {
                            itemsIndexed(photos, key = { _, photo -> photo.key }) { index, photo ->
                                AsyncImage(
                                    photo.uri, "预览第 ${index + 1} 张", contentScale = ContentScale.Crop,
                                    modifier = Modifier.aspectRatio(1f).clip(s.corners).background(s.rule)
                                        .clickable { selected = photo.key }
                                )
                            }
                        }
                    }
                }
            }
            if (preview != null || (removing && photos.isNotEmpty())) {
                Box(Modifier.padding(horizontal = s.margin, vertical = s.gap)) {
                    if (preview != null) {
                        PrimaryAction(if (removing) "移出列表" else "取消收藏") {
                            selected = null
                            change(preview, null)
                            scope.launch {
                                snackbar.currentSnackbarData?.dismiss()
                                if (snackbar.showSnackbar("已移出", if (undoEnabled) "撤回" else null, duration = SnackbarDuration.Short)
                                    == SnackbarResult.ActionPerformed) change(preview, kind)
                            }
                        }
                    } else {
                        val count = minOf(photos.size, BatchSize)
                        val batch = if (count < photos.size) "前 " else ""
                        PrimaryAction("将 $batch$count 张移入系统回收站", color = s.accent) { confirm = true }
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp))
    }
    if (confirm) {
        val managed = LocalContext.current.managesMedia()
        val batch = photos.take(BatchSize)
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("将 ${batch.size} 张照片移入系统回收站？") },
            text = { Text(if (managed) "确认后将直接移入系统回收站，系统可能不再提示。恢复期限由系统决定。"
                else "照片将从图库移出。恢复期限由系统决定，取消后列表会保留这些照片。") },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("取消") } },
            confirmButton = {
                TextButton(onClick = { confirm = false; trash(batch) }) { Text(if (managed) "确认移入回收站" else "继续确认") }
            }
        )
    }
}
