package com.picky.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.net.Uri
import android.util.Size
import com.picky.domain.*
import kotlinx.coroutines.*
import kotlin.coroutines.coroutineContext

class SimilarScanner(private val resolver: ContentResolver) {
    suspend fun scan(photos: List<Photo>, progress: (Int) -> Unit): List<List<Photo>> {
        val groups = SimilarGroups()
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
            if (index % 8 == 0 || index == photos.lastIndex) progress(index + 1)
        }
        return groups.result()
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
