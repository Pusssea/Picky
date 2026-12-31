package com.picky

import android.app.Activity
import androidx.activity.result.IntentSenderRequest
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.picky.data.*
import com.picky.domain.Album
import com.picky.ui.components.*
import com.picky.ui.screens.*
import com.picky.ui.theme.*
import kotlinx.coroutines.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val model: PickyModel = viewModel()
            val dark = when (model.options.appearance) {
                Appearance.SYSTEM -> isSystemInDarkTheme()
                Appearance.LIGHT -> false
                Appearance.DARK -> true
            }
            DisposableEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(0) else SystemBarStyle.light(0, 0)
                enableEdgeToEdge(bars, bars)
                onDispose { }
            }
            PickyTheme(dark, model.options.particles) {
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.Center) {
                        PhotoPreviewHost(model.options.zoomMode) { PickyApp(model) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickyApp(model: PickyModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val grant = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        model.refresh()
    }
    val request = { grant.launch(permissions()) }
    LifecycleResumeEffect(model) {
        model.refresh()
        var pending: Job? = null
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                if (model.moveRequest != null) return
                pending?.cancel()
                pending = scope.launch {
                    delay(500)
                    model.refresh()
                }
            }
        }
        val resolver = context.contentResolver
        resolver.registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, observer)
        onPauseOrDispose {
            pending?.cancel()
            resolver.unregisterContentObserver(observer)
        }
    }

    val writer = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        model.finishMove(it.resultCode == Activity.RESULT_OK)
    }
    val move = model.moveRequest
    var launched by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(move) {
        if (move == null) {
            launched = false
        } else if (!launched) {
            try {
                val uris = move.steps.map { Uri.parse(it.photo.uri) }.filter {
                    context.checkUriPermission(it, android.os.Process.myPid(), android.os.Process.myUid(),
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION) != android.content.pm.PackageManager.PERMISSION_GRANTED
                }
                if (uris.isEmpty()) {
                    model.finishMove(true)
                    return@LaunchedEffect
                }
                val intent = MediaStore.createWriteRequest(context.contentResolver, uris)
                launched = true
                writer.launch(IntentSenderRequest.Builder(intent.intentSender).build())
            } catch (_: Exception) {
                model.finishMove(false, failed = true)
            }
        }
    }
    LaunchedEffect(model.feedback) {
        model.feedback?.let {
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_SHORT).show()
            model.clearFeedback()
        }
    }
    val album = model.album
    val deck = model.deck
    val home = { model.open(Round.ALL) }
    val back = {
        if (model.mode == Round.MONTH && !model.choosingMonths) model.open(Round.MONTH)
        else home()
    }
    val progress = model.scanProgress
    val tab = model.tab
    val trash = rememberTrashRequest(model::canTrash, model::trashed)
    var replacement by remember { mutableStateOf<Set<Int>?>(null) }
    replacement?.let { range ->
        AlertDialog(
            onDismissRequest = { replacement = null },
            title = { Text("开始新一轮整理？") },
            text = { Text("将重新排列未处理的照片。已保留、待删除和已收藏的照片都会跳过。选月模式的撤回历史会清空。") },
            dismissButton = { TextButton({ replacement = null }) { Text("取消") } },
            confirmButton = { TextButton({ replacement = null; model.start(range) }) { Text("开始整理") } }
        )
    }
    var settings by rememberSaveable { mutableStateOf(false) }
    val holder = rememberSaveableStateHolder()
    LaunchedEffect(tab) { if (tab == null) holder.removeState("review") }
    val openSettings = { settings = true }
    LaunchedEffect(model.choosingMonths) {
        if (!model.choosingMonths) holder.removeState("months")
    }
    BackHandler(!settings && (model.mode != Round.ALL || model.starting)) {
        if (move == null && !model.starting) back()
    }
    when {
        move != null || model.checkingTrash -> CircularProgressIndicator()
        settings -> SettingsScreen(model.options, model::configure, album, model::inspectRecords) { settings = false }
        model.access == Access.NONE -> Column(
            Modifier.padding(LocalStyle.current.margin), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Wordmark()
            TextButton(openSettings) { Text("设置") }
            Spacer(Modifier.height(LocalStyle.current.margin))
            Text("选择允许整理的照片，所有操作都在本机完成。")
            Spacer(Modifier.height(LocalStyle.current.margin))
            PrimaryAction("允许访问照片", onClick = request)
            TextButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}")))
            }) { Text("打开系统设置") }
        }
        model.failure -> Notice("暂时无法读取图库", "重试", model::refresh)
        model.mode == Round.PK && progress != null && deck?.groupsTotal == 0 && tab == null -> {
            val (done, total) = progress
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("正在查找相似照片", style = LocalStyle.current.type.titleLarge)
                Spacer(Modifier.height(LocalStyle.current.gap))
                if (total > 0) {
                    LinearProgressIndicator(progress = { done.toFloat() / total })
                    Text("$done / $total")
                } else LinearProgressIndicator()
                TextButton(home) { Text("取消") }
            }
        }
        album == null || model.starting -> CircularProgressIndicator()
        album.photos.isEmpty() -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
            TextButton(openSettings) { Text("设置") }
            Notice("没有可访问的照片", if (model.access == Access.PARTIAL) "重新选择" else "刷新",
                if (model.access == Access.PARTIAL) request else model::refresh)
        }
        tab != null -> holder.SaveableStateProvider("review") {
            ReviewScreen(tab, model.grid, deck, model.options, album, model.filed.size,
                model::fileStars, model::undoFiling, model::show, model::changeMark, trash)
        }
        !model.choosingMonths && deck != null -> key(model.mode, model.revision) {
            if (deck.match != null) PkScreen(deck, album, model.options, back, openSettings, model::show,
                model::pick, progress != null, { model.undo(deck.previous?.first) })
            else SortScreen(deck, back, model::show, model.options, openSettings, album,
                if (model.mode == Round.ALL) model::open else null,
                if (model.access == Access.PARTIAL) request else null, model::refresh,
                { decision, target -> model.decide(deck.upcoming.firstOrNull(), decision, target) },
                { model.undo(deck.previous?.first) })
        }
        else -> holder.SaveableStateProvider("months") {
            val pending by produceState<Album?>(null, album, deck) { value = model.pending(album) }
            val remaining = pending
            if (remaining == null) CircularProgressIndicator()
            else MonthsScreen(remaining, model.access == Access.PARTIAL, request, home, openSettings, deck,
                model::show, model::resumeMonths) { selected ->
                if (deck?.previous != null && model.options.undoEnabled)
                    replacement = selected else model.start(selected)
            }
        }
    }
}
