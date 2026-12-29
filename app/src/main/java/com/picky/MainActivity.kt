package com.picky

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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.picky.data.*
import com.picky.ui.components.*
import com.picky.ui.screens.*
import com.picky.ui.theme.*
import kotlinx.coroutines.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.light(0, 0)
        enableEdgeToEdge(bars, bars)
        setContent {
            PickyTheme {
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.Center) {
                        PickyApp()
                    }
                }
            }
        }
    }
}

@Composable
private fun PickyApp(model: PickyModel = viewModel()) {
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

    val album = model.album
    val deck = model.deck
    val back = { model.sorting = false }
    BackHandler(model.sorting) { back() }
    when {
        model.access == Access.NONE -> Column(
            Modifier.padding(Style.current.margin), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Wordmark()
            Spacer(Modifier.height(Style.current.margin))
            Text("选择允许整理的照片，所有操作都在本机完成。")
            Spacer(Modifier.height(Style.current.margin))
            PrimaryAction("允许访问照片", onClick = request)
            TextButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}")))
            }) { Text("打开系统设置") }
        }
        model.failure -> Notice("暂时无法读取图库", "重试", model::refresh)
        album == null -> CircularProgressIndicator()
        album.photos.isEmpty() -> Notice("没有可访问的照片",
            if (model.access == Access.PARTIAL) "重新选择" else "刷新",
            if (model.access == Access.PARTIAL) request else model::refresh)
        model.sorting && deck != null -> SortScreen(deck, back, {},
            { model.decide(deck.upcoming.firstOrNull()?.id, it) }, model::undo)
        else -> MonthsScreen(album, model.access == Access.PARTIAL, request, deck,
            { model.sorting = true }, model::start)
    }
}
