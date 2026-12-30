package com.picky.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.net.Uri
import android.util.Size
import com.picky.domain.*
import kotlinx.coroutines.*
import kotlin.coroutines.coroutineContext

class SimilarScanner(private val resolver: ContentResolver) {
    suspend fun scan(photos: List<Photo>, emit: suspend (Int, List<List<Photo>>) -> Unit) {
        val groups = SimilarGroups()
        var batchSize = 12
        var pending = 0
        for ((index, photo) in photos.withIndex()) {
            coroutineContext.ensureActive()
            val signature = try {
                thumbnail(photo)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                null // Missing, corrupt and newly inaccessible images stay undecided.
            }
            if (signature != null) groups.add(photo, signature)
            if (++pending == batchSize || index == photos.lastIndex) {
                val ready = groups.drain()
                emit(index + 1, ready)
                if (ready.isNotEmpty()) batchSize = 48
                pending = 0
            }
        }
    }

    private fun thumbnail(photo: Photo): Signature {
        val bitmap = resolver.loadThumbnail(Uri.parse(photo.uri), Size(96, 96), null)
        try {
            val grid = Bitmap.createScaledBitmap(bitmap, 9, 8, true)
            try {
                val pixels = IntArray(72)
                grid.getPixels(pixels, 0, 9, 0, 0, 9, 8)
                return Signature(pixels, bitmap.width.toFloat() / bitmap.height)
            } finally {
                if (grid !== bitmap) grid.recycle()
            }
        } finally {
            bitmap.recycle()
        }
    }
}
