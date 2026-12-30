package com.picky.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.picky.data.ZoomMode
import com.picky.ui.gesture.*
import com.picky.ui.theme.LocalStyle

private val LocalPreview = staticCompositionLocalOf<PreviewController> { error("Missing preview host") }

internal fun Modifier.previewPhoto(uri: String, thumbnail: Boolean = false): Modifier = composed {
    val host = LocalPreview.current
    val target = remember(uri, thumbnail) { PreviewTarget(uri, thumbnail) }
    DisposableEffect(host, target) {
        host.targets.add(target)
        onDispose {
            host.targets.remove(target)
            if (host.active?.target === target) host.active = null
        }
    }
    onGloballyPositioned { target.layout = it }
}

@Composable
internal fun PhotoPreviewHost(mode: ZoomMode, content: @Composable () -> Unit) {
    val host = remember { PreviewController() }
    CompositionLocalProvider(LocalPreview provides host) {
        Box(Modifier.fillMaxSize().previewGestures(host, mode), contentAlignment = Alignment.Center) {
            content()
            host.active?.let { peek -> key(peek) { PreviewImage(peek) } }
        }
    }
}

@Composable
private fun PreviewImage(peek: PhotoPeek) {
    val s = LocalStyle.current
    val context = LocalContext.current
    // Request detail only for the active photo, never for all nine grid cells.
    val request = remember(peek) {
        ImageRequest.Builder(context).data(peek.target.uri).size(2560, 2560).build()
    }
    val painter = rememberAsyncImagePainter(request)
    Box(Modifier.fillMaxSize().clipToBounds().background(s.paper), contentAlignment = Alignment.Center) {
        when (val state = painter.state) {
            is AsyncImagePainter.State.Success -> {
                val image = state.result.drawable
                val aspect = image.intrinsicWidth.toFloat() / image.intrinsicHeight.coerceAtLeast(1)
                LaunchedEffect(aspect) { peek.setAspect(aspect) }
                Image(painter, "放大预览", contentScale = ContentScale.Fit,
                    modifier = Modifier.aspectRatio(aspect).graphicsLayer {
                        val transform = peek.transform
                        scaleX = transform.scale
                        scaleY = transform.scale
                        translationX = transform.offset.x
                        translationY = transform.offset.y
                    }.clip(s.corners))
            }
            is AsyncImagePainter.State.Error -> Text("无法预览，松手返回", color = s.muted)
            else -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        }
    }
}
