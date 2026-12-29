package com.picky.data

import android.Manifest.permission.*
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import android.provider.MediaStore.Images.Media
import com.picky.domain.*
import kotlinx.coroutines.ensureActive
import java.time.Instant
import java.time.ZoneId
import kotlin.coroutines.coroutineContext

enum class Access { NONE, PARTIAL, FULL }

fun permissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= 34 -> arrayOf(READ_MEDIA_IMAGES, READ_MEDIA_VISUAL_USER_SELECTED)
    Build.VERSION.SDK_INT >= 33 -> arrayOf(READ_MEDIA_IMAGES)
    else -> arrayOf(READ_EXTERNAL_STORAGE)
}

fun Context.access(): Access {
    fun granted(name: String) = checkSelfPermission(name) == PackageManager.PERMISSION_GRANTED
    return when {
        granted(permissions().first()) -> Access.FULL
        Build.VERSION.SDK_INT >= 34 && granted(READ_MEDIA_VISUAL_USER_SELECTED) -> Access.PARTIAL
        else -> Access.NONE
    }
}

class MediaLibrary(private val context: Context) {
    suspend fun scan(): Album {
        val columns = arrayOf(Media._ID, Media.VOLUME_NAME, Media.DATE_TAKEN,
            Media.DATE_MODIFIED, Media.DATE_ADDED, Media.GENERATION_ADDED)
        val zone = ZoneId.systemDefault()
        val images = ArrayList<Photo>()
        val cursor = context.contentResolver.query(
            Media.getContentUri(MediaStore.VOLUME_EXTERNAL), columns,
            "${Media.IS_PENDING}=0 AND ${Media.IS_TRASHED}=0 AND ${Media.SIZE}>0",
            null, "${Media.DATE_MODIFIED} DESC"
        ) ?: error("MediaStore unavailable")
        cursor.use {
            while (it.moveToNext()) {
                if (images.size % 256 == 0) coroutineContext.ensureActive()
                val millis = it.getLong(2).takeIf { value -> value > 0 }
                    ?: (it.getLong(3).takeIf { value -> value > 0 } ?: it.getLong(4)) * 1000L
                val local = Instant.ofEpochMilli(millis).atZone(zone)
                val id = it.getLong(0)
                val uri = ContentUris.withAppendedId(Media.getContentUri(it.getString(1)), id)
                images.add(Photo(id, uri.toString(), local.year * 100 + local.monthValue, it.getLong(5)))
            }
        }
        return Album(images)
    }
}
