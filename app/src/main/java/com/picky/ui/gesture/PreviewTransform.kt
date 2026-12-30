package com.picky.ui.gesture

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.min

/** Zoom relative to an uncropped fit. Coordinates are in pixels from the viewport centre. */
internal data class PreviewTransform(val scale: Float = 1f, val offset: Offset = Offset.Zero) {
    fun change(view: Size, fit: Size, focus: Offset, pan: Offset, zoom: Float): PreviewTransform {
        val next = (scale * zoom).coerceIn(1f, 6f)
        if (next == 1f) return PreviewTransform()
        val position = focus + (offset - focus) * (next / scale) + pan
        val x = ((fit.width * next - view.width) / 2f).coerceAtLeast(0f)
        val y = ((fit.height * next - view.height) / 2f).coerceAtLeast(0f)
        return PreviewTransform(next, Offset(position.x.coerceIn(-x, x), position.y.coerceIn(-y, y)))
    }

    companion object {
        fun fit(view: Size, aspect: Float): Size {
            val width = min(view.width, view.height * aspect)
            return Size(width, width / aspect)
        }
    }
}
