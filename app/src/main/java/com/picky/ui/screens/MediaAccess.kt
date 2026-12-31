package com.picky.ui.screens

import com.picky.ui.components.withTap
import android.Manifest.permission.ACCESS_MEDIA_LOCATION
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.picky.data.Access
import com.picky.data.access
import com.picky.ui.theme.LocalStyle

internal fun Context.managesMedia() =
    Build.VERSION.SDK_INT >= 31 && MediaStore.canManageMedia(this)

@Composable
internal fun MediaAccessSettings() {
    val s = LocalStyle.current
    Text("移动照片确认", style = s.type.titleMedium)
    if (Build.VERSION.SDK_INT < 31) {
        Text("Android 11 需要系统确认。可在临时收藏中多选，一次授权移动多张。", color = s.muted, style = s.type.bodyMedium)
        return
    }
    val context = LocalContext.current
    var manager by remember { mutableStateOf(false) }
    var location by remember { mutableStateOf(false) }
    var full by remember { mutableStateOf(false) }
    LifecycleResumeEffect(context) {
        manager = context.managesMedia()
        location = context.checkSelfPermission(ACCESS_MEDIA_LOCATION) == PackageManager.PERMISSION_GRANTED
        full = context.access() == Access.FULL
        onPauseOrDispose { }
    }
    val app = Uri.parse("package:${context.packageName}")
    fun settings(action: String) {
        try {
            context.startActivity(Intent(action, app))
        } catch (_: Exception) {
            Toast.makeText(context, "请在系统设置中查找「特殊应用权限 → 媒体管理」", Toast.LENGTH_LONG).show()
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        location = it
        if (!it) Toast.makeText(context, "未授权，仍可逐次确认或批量移动", Toast.LENGTH_SHORT).show()
    }
    Text(when {
        !full -> "当前照片权限有限，可在临时收藏中批量移动。"
        manager && location -> "已授权。系统支持时，移动照片无需逐次确认。"
        else -> "开启媒体管理并允许访问照片位置信息，可减少系统确认。Picky 不读取照片坐标。"
    }, color = s.muted, style = s.type.bodyMedium)
    Text("媒体管理也可能免去系统回收提示。Picky 会保留应用内复核和确认。", color = s.muted, style = s.type.bodySmall)
    Column(Modifier.fillMaxWidth()) {
        if (!full) {
            TextButton(withTap { settings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }) { Text("管理照片权限") }
        }
        if (full || manager) {
            TextButton(withTap { settings(Settings.ACTION_REQUEST_MANAGE_MEDIA) }) {
                Text(if (manager) "管理已开启的媒体权限" else "前往系统开启媒体管理")
            }
        }
        if (manager && full) {
            TextButton(withTap {
                if (location) settings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                else permission.launch(ACCESS_MEDIA_LOCATION)
            }) { Text(if (location) "管理照片位置权限" else "允许访问照片位置信息") }
        }
    }
}
