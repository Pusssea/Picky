package com.picky.data

import android.Manifest.permission.*
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.ContentValues
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.MediaStore.Images.Media
import com.picky.domain.*
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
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
    private val albumIds = stringSetPreferencesKey("created_albums")

    suspend fun createAlbum(folder: Folder) {
        require(newAlbumFolder(folder.volume, folder.name) == folder)
        context.preferences.edit { it[albumIds] = it[albumIds].orEmpty() + folder.id }
    }

    private suspend fun createdAlbums(): Set<Folder> =
        context.preferences.data.first()[albumIds].orEmpty().mapTo(mutableSetOf()) {
            Folder(it.substringBefore(':'), it.substringAfter(':'))
        }

    // Recheck the URI generation and path after the system permission sheet closes.
    fun move(photo: Photo, transfer: Transfer) {
        val source = requireNotNull(photo.folder)
        require(source.path == transfer.from && Folder(source.volume, transfer.to).accepts(source))
        val resolver = context.contentResolver
        val uri = Uri.parse(photo.uri)
        fun currentPath(): String? = resolver.query(uri, arrayOf(Media.RELATIVE_PATH, Media.GENERATION_ADDED),
            null, null, null)?.use {
            if (it.moveToFirst() && it.getLong(1) == photo.generation) it.getString(0) else null
        }
        check(currentPath() == transfer.from)
        val values = ContentValues().apply { put(Media.RELATIVE_PATH, transfer.to) }
        check(resolver.update(uri, values, "${Media.GENERATION_ADDED}=? AND ${Media.RELATIVE_PATH}=?",
            arrayOf(photo.generation.toString(), transfer.from)) == 1)
        check(currentPath() == transfer.to)
    }

    // Normal scans exclude trash. Ask explicitly and only trust exact volume/ID/generation
    // matches. A provider may hide rows even after granting the system request.
    suspend fun inspect(keys: Set<String>, batch: Boolean): List<MediaEntry> {
        if (keys.isEmpty()) return emptyList()
        val args = Bundle().apply {
            putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_INCLUDE)
            if (batch) {
                val ids = keys.map { it.substringBeforeLast('#').substringAfterLast('/') }
                putString(ContentResolver.QUERY_ARG_SQL_SELECTION, "${Media._ID} IN (${ids.joinToString { "?" }})")
                putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, ids.toTypedArray())
            }
        }
        val columns = arrayOf(Media._ID, Media.VOLUME_NAME, Media.GENERATION_ADDED,
            Media.RELATIVE_PATH, Media.DISPLAY_NAME, Media.IS_TRASHED)
        val cursor = context.contentResolver.query(Media.getContentUri(MediaStore.VOLUME_EXTERNAL),
            columns, args, null) ?: error("MediaStore unavailable")
        val result = mutableListOf<MediaEntry>()
        cursor.use {
            while (it.moveToNext()) {
                coroutineContext.ensureActive()
                val volume = it.getString(1) ?: continue
                if (it.isNull(2) || it.isNull(5)) continue
                val uri = ContentUris.withAppendedId(Media.getContentUri(volume), it.getLong(0))
                val key = "$uri#${it.getLong(2)}"
                if (key !in keys) continue
                val folder = it.getString(3)?.takeIf(String::isNotBlank)?.let { path -> Folder(volume, path) }
                result.add(MediaEntry(key, folder, it.getString(4).orEmpty(), it.getInt(5) == 1))
            }
        }
        return result
    }

    suspend fun scan(): Album {
        val columns = arrayOf(Media._ID, Media.VOLUME_NAME, Media.DATE_TAKEN,
            Media.DATE_MODIFIED, Media.DATE_ADDED, Media.GENERATION_ADDED, Media.RELATIVE_PATH)
        val zone = ZoneId.systemDefault()
        val folders = mutableMapOf<String, Folder>()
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
                val folder = it.getString(6)?.takeIf(String::isNotBlank)?.let { path ->
                    val volume = it.getString(1)
                    folders.getOrPut("$volume:$path") { Folder(volume, path) }
                }
                images.add(Photo(id, uri.toString(), local.year * 100 + local.monthValue, it.getLong(5), folder))
            }
        }
        return Album(images, createdAlbums())
    }
}
