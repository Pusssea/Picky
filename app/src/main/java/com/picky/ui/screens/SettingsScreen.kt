package com.picky.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.picky.data.*
import com.picky.domain.*
import com.picky.ui.components.*
import com.picky.ui.gesture.MotionSpec
import com.picky.ui.theme.LocalStyle
import kotlin.math.*

private enum class Section(val title: String, val detail: String) {
    GENERAL("手势与预览", "拖动力度、粒子浓度、照片放大"),
    SINGLE("逐张整理", "全部照片和按月选择的底部按钮"),
    PK("相似照片 PK", "点选操作、整组待删按钮"),
    LIBRARY("图库联动", "核对图库、收藏夹相册、移动确认")
}

@Composable
fun SettingsScreen(options: Options, change: (Options) -> Unit, album: Album?,
                   inspect: suspend () -> List<MediaEntry>, back: () -> Unit) {
    val s = LocalStyle.current
    val sample = album?.photos?.firstOrNull()
    var section by rememberSaveable { mutableStateOf<Section?>(null) }
    var calibrate by rememberSaveable { mutableStateOf(false) }
    var inspecting by rememberSaveable { mutableStateOf(false) }
    val close = {
        when {
            inspecting -> inspecting = false
            calibrate -> calibrate = false
            section != null -> section = null
            else -> back()
        }
    }
    BackHandler { close() }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = s.gap).heightIn(min = 60.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Tool(s.icons.back, "返回", onClick = close)
            Text(when {
                inspecting -> "核对图库"
                calibrate && sample != null -> "无感调节"
                else -> section?.title ?: "设置"
            }, style = s.type.titleLarge)
        }
        HorizontalDivider(Modifier.padding(horizontal = s.margin))
        val scroll = key(section) { rememberScrollState() }
        if (inspecting) {
            MediaRecords(album, inspect)
        } else if (calibrate && sample != null) {
            Calibration(sample, options.strength) {
                change(options.copy(strength = it))
                calibrate = false
            }
        } else Column(Modifier.verticalScroll(scroll).padding(horizontal = s.margin, vertical = s.gap),
            verticalArrangement = Arrangement.spacedBy(s.gap)) {
            when (section) {
                null -> SettingsIndex(options, change) { section = it }
                Section.GENERAL -> GestureSettings(options, change, sample != null) { calibrate = true }
                Section.SINGLE -> SingleSettings(options, change)
                Section.PK -> PkSettings(options, change)
                Section.LIBRARY -> {
                    if (album != null) {
                        Text(if (album.folders.keys.any { it.readOnlyShare })
                            "检测到只读共享目录 Pictures/oh_pictures。请在手机自带图库中移动或删除这些原图。"
                            else "Picky 核对 Android 媒体库。通过兼容应用运行时，手机自带图库可能不会同步。",
                            color = s.muted, style = s.type.bodyMedium)
                        OutlinedButton(withTap { inspecting = true }, shape = s.corners) { Text("核对图库") }
                        HorizontalDivider()
                    }
                    if (album != null) AlbumPreferences(album, options, change)
                    HorizontalDivider()
                    MediaAccessSettings()
                }
            }
        }
    }
}

@Composable
private fun <T> SettingChoice(items: List<T>, selected: T, label: (T) -> String, choose: (T) -> Unit) {
    val s = LocalStyle.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < 286.dp * LocalDensity.current.fontScale) {
            Column {
                for (item in items) {
                    Row(Modifier.fillMaxWidth().heightIn(min = s.touchMin)
                        .selectable(item == selected, role = Role.RadioButton, onClick = withTap { choose(item) }),
                        verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(item == selected, onClick = null)
                        Text(label(item), Modifier.padding(start = s.gap))
                    }
                }
            }
        } else SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            items.forEachIndexed { index, item ->
                SegmentedButton(selected = item == selected, onClick = withTap { choose(item) },
                    shape = SegmentedButtonDefaults.itemShape(index, items.size), icon = {},
                    colors = SegmentedButtonDefaults.colors(activeContainerColor = s.ink,
                        activeContentColor = s.paper, inactiveContentColor = s.ink)) {
                    Text(label(item), style = s.type.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun SettingsIndex(options: Options, change: (Options) -> Unit, open: (Section) -> Unit) {
    val s = LocalStyle.current
    Text("外观", style = s.type.titleMedium)
    SettingChoice(Appearance.entries, options.appearance, { it.label }) {
        change(options.copy(appearance = it))
    }
    HorizontalDivider()
    Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).toggleTarget(options.undoEnabled, role = Role.Switch) {
        change(options.copy(undoEnabled = it))
    }, verticalAlignment = Alignment.CenterVertically) {
        Text("添加撤回功能", Modifier.weight(1f), style = s.type.titleMedium)
        Switch(options.undoEnabled, onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = s.ink, checkedThumbColor = s.paper))
    }
    HorizontalDivider()
    Column {
        for (item in Section.entries) {
            Row(Modifier.fillMaxWidth().tapTarget(role = Role.Button) { open(item) }
                .padding(vertical = s.gap), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(item.title, style = s.type.titleMedium)
                    Text(item.detail, color = s.muted, style = s.type.bodyMedium)
                }
                Icon(s.icons.back, null, Modifier.graphicsLayer { rotationZ = 180f }, tint = s.muted)
            }
            if (item != Section.LIBRARY) HorizontalDivider()
        }
    }
}

@Composable
private fun GestureSettings(options: Options, change: (Options) -> Unit, hasSample: Boolean, calibrate: () -> Unit) {
    val s = LocalStyle.current
    var value by remember(options.strength) { mutableFloatStateOf(options.strength.toFloat()) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("拖动判定力度", style = s.type.titleMedium, modifier = Modifier.weight(1f))
        TextButton(withTap { value = 100f; change(options.copy(strength = 100)) }) { Text("恢复默认") }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Slider(value, { value = it }, Modifier.weight(1f), valueRange = 60f..150f,
            colors = SliderDefaults.colors(inactiveTrackColor = s.rule),
            onValueChangeFinished = { change(options.copy(strength = value.roundToInt())) })
        TextButton(withTap(calibrate), enabled = hasSample) { Text("无感调节") }
    }
    Text("${value.roundToInt()}%  ·  数值越大，需要拖得越远", color = s.muted, style = s.type.bodyMedium)
    HorizontalDivider()
    var density by remember(options.particles) { mutableFloatStateOf(options.particles.toFloat()) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("粒子浓度", Modifier.weight(1f), style = s.type.titleMedium)
        Text(if (density.roundToInt() == 0) "关闭" else "${density.roundToInt()}%", color = s.muted)
    }
    Slider(density, { density = it }, valueRange = 0f..150f, steps = 14,
        colors = SliderDefaults.colors(inactiveTrackColor = s.rule, activeTickColor = s.accent,
            inactiveTickColor = s.rule),
        onValueChangeFinished = { change(options.copy(particles = density.roundToInt())) })
    HorizontalDivider()
    Text("照片放大", style = s.type.titleMedium)
    SettingChoice(ZoomMode.entries, options.zoomMode, { it.label }) {
        change(options.copy(zoomMode = it))
    }
    Text(when (options.zoomMode) {
        ZoomMode.PINCH -> "双指张开放大，捏合缩小，松手还原。"
        ZoomMode.HOLD -> "单指长按放大，松手还原。"
        ZoomMode.OFF -> "已关闭双指缩放和长按放大。"
    }, color = s.muted, style = s.type.bodySmall)
}

@Composable
private fun PkSettings(options: Options, change: (Options) -> Unit) {
    val s = LocalStyle.current
    Text("PK 点选后", style = s.type.titleMedium)
    SettingChoice(PkTap.entries, options.pkTap, { it.label }) {
        change(options.copy(pkTap = it))
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).toggleTarget(options.pkTrashButton, role = Role.Switch) {
        change(options.copy(pkTrashButton = it))
    }, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("PK 全部删除按钮", style = s.type.titleMedium)
            Text("关闭后仍可左滑将整组加入待删除", color = s.muted, style = s.type.bodySmall)
        }
        Switch(options.pkTrashButton, onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = s.ink, checkedThumbColor = s.paper))
    }
}

@Composable
private fun SingleSettings(options: Options, change: (Options) -> Unit) {
    val s = LocalStyle.current
    Text("底部点按操作", style = s.type.titleMedium)
    Column {
        for ((action, label) in listOf(Decision.REMOVE to "待删除", Decision.FAVORITE to "临时收藏", Decision.KEEP to "保留")) {
            val enabled = action in options.buttons
            Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).toggleTarget(enabled, role = Role.Switch) {
                change(options.copy(buttons = if (it) options.buttons + action else options.buttons - action))
            }, verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f))
                Switch(enabled, onCheckedChange = null,
                    colors = SwitchDefaults.colors(checkedTrackColor = s.ink, checkedThumbColor = s.paper))
            }
        }
    }
    Text("全部照片与按月选择共用这些按钮。关闭按钮后仍可滑动。", color = s.muted, style = s.type.bodyMedium)
}

@Composable
private fun ColumnScope.Calibration(photo: Photo, original: Int, save: (Int) -> Unit) {
    val s = LocalStyle.current
    var offset by remember { mutableStateOf(Offset.Zero) }
    var result by rememberSaveable { mutableStateOf<Int?>(null) }
    Text("向左、右或上拖动示例照片，在想触发操作的位置松手。不会整理这张照片。",
        Modifier.padding(horizontal = s.margin), color = s.muted, style = s.type.bodyMedium)
    Box(Modifier.weight(1f).fillMaxWidth().clipToBounds().pointerInput(photo.key) {
        detectDragGestures(onDragCancel = { offset = Offset.Zero }, onDragEnd = {
            val horizontal = abs(offset.x) >= abs(offset.y)
            val delta = if (horizontal) abs(offset.x) else -offset.y
            val threshold = if (horizontal) size.width * MotionSpec.horizontal else size.height * MotionSpec.vertical
            if (delta >= 20.dp.toPx()) result = (100 * delta / threshold).roundToInt().coerceIn(60, 150)
            offset = Offset.Zero
        }) { change, amount -> change.consume(); offset += amount }
    }, contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().padding(vertical = s.gap).graphicsLayer {
            translationX = offset.x
            translationY = offset.y
        }, contentAlignment = Alignment.Center) { FittedPhoto(photo.uri, "示例照片") }
    }
    Box(Modifier.padding(horizontal = s.margin, vertical = s.gap)) {
        PrimaryAction(result?.let { "应用 $it%" } ?: "当前 $original% · 等待拖动", result != null) {
            result?.let(save)
        }
    }
}
