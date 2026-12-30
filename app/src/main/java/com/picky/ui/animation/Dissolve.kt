package com.picky.ui.animation

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.*
import kotlin.random.Random

/** Keep only a tiny colour sample. Scatter in the bounds of the actual fitted image. */
class Dissolve(bitmap: Bitmap, intensity: Float) {
    private val columns = (18 * sqrt(intensity)).roundToInt().coerceAtLeast(1)
    private val rows = (columns * bitmap.height.toFloat() / bitmap.width).roundToInt().coerceIn(4, 32)
    private val random = Random(459)
    private val pixels = IntArray(columns * rows)
    private val dx = FloatArray(pixels.size) { random.nextFloat() * 2 - 1 }
    private val dy = FloatArray(pixels.size) { random.nextFloat() }
    init {
        val preview = Bitmap.createScaledBitmap(bitmap, columns, rows, true)
        preview.getPixels(pixels, 0, columns, 0, 0, columns, rows)
        if (preview !== bitmap) preview.recycle()
    }

    @Composable
    fun Draw(progress: State<Float>, modifier: Modifier) {
        Canvas(modifier) {
            val fraction = progress.value
            if (fraction <= 0f || fraction >= 1f) return@Canvas
            val w = size.width / columns
            val h = size.height / rows
            for (index in pixels.indices) {
                val t = ((fraction - dy[index] * .22f) / .78f).coerceIn(0f, 1f)
                val spread = 1f - (1f - t) * (1f - t)
                val start = Offset((index % columns + .5f) * w, (index / columns + .5f) * h)
                val offset = Offset(dx[index] * 46.dp.toPx(), -(18f + dy[index] * 68f) * density)
                drawCircle(Color(pixels[index]), min(w, h) * .59f * (1f - t),
                    start + offset * spread, alpha = min(1f, fraction * 8f) * (1f - t))
            }
        }
    }
}
