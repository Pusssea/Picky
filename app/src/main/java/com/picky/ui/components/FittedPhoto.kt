package com.picky.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.picky.ui.theme.LocalStyle

/** Center in the parent Box. Clip the fitted image itself, including portrait and panorama edges. */
@Composable
fun FittedPhoto(
    uri: String,
    description: String?,
    modifier: Modifier = Modifier,
    onLoaded: () -> Unit = {},
    onError: () -> Unit = {}
) {
    val style = LocalStyle.current
    var ratio by remember(uri) { mutableFloatStateOf(0f) }
    AsyncImage(
        model = uri, contentDescription = description, contentScale = ContentScale.Fit,
        modifier = Modifier.padding(horizontal = style.gap)
            .then(if (ratio > 0f) Modifier.aspectRatio(ratio) else Modifier.fillMaxSize())
            .clip(style.corners)
            .then(modifier),
        onSuccess = {
            val size = it.painter.intrinsicSize
            if (size.height > 0f) ratio = size.width / size.height
            onLoaded()
        },
        onError = { onError() }
    )
}
