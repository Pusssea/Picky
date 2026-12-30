package com.picky.data

import androidx.datastore.preferences.core.*
import com.picky.domain.*

enum class ZoomMode(val label: String) { PINCH("双指缩放"), HOLD("长按放大"), OFF("关闭") }

enum class PkTap(val label: String) { ASK("选择相册"), KEEP("直接保留"), STAR("临时收藏") }

enum class Appearance(val label: String) { SYSTEM("跟随系统"), LIGHT("浅色"), DARK("深色") }

data class Options(
    val appearance: Appearance = Appearance.SYSTEM,
    val strength: Int = 100,
    val buttons: Set<Decision> = Decision.entries.toSet(),
    val pinned: Set<String>? = null,
    val colors: Map<String, Int> = emptyMap(),
    val undoEnabled: Boolean = false,
    val particles: Int = 100,
    val pkTap: PkTap = PkTap.ASK,
    val pkTrashButton: Boolean = true,
    val zoomMode: ZoomMode = ZoomMode.PINCH
) {
    fun visible(album: Album): List<Folder> = album.destinations
        .filter { pinned?.contains(it.id) ?: it.movable }.take(4)
}

private val zoom = stringPreferencesKey("photo_zoom")
private val pkTrash = booleanPreferencesKey("pk_trash_button")
private val tapMode = stringPreferencesKey("pk_tap")
private val undo = booleanPreferencesKey("undo_enabled")
private val intensity = intPreferencesKey("particle_percent")
private val pins = stringSetPreferencesKey("folders")
private val palette = stringSetPreferencesKey("folder_colors")
private val mode = stringPreferencesKey("appearance")
private val force = intPreferencesKey("swipe_percent")
private val actions = stringSetPreferencesKey("tap_actions")

fun Preferences.options() = Options(
    Appearance.entries.find { it.name == this[mode] } ?: Appearance.SYSTEM,
    (this[force] ?: 100).coerceIn(60, 150),
    Decision.entries.filterTo(mutableSetOf()) { this[actions]?.contains(it.name) != false },
    this[pins],
    this[palette].orEmpty().mapNotNull { item ->
        item.substringBefore(':').toIntOrNull()?.let { item.substringAfter(':') to it }
    }.toMap(),
    this[undo] ?: false,
    (this[intensity] ?: 100).coerceIn(0, 150),
    PkTap.entries.find { it.name == this[tapMode] } ?: PkTap.ASK,
    this[pkTrash] ?: true,
    ZoomMode.entries.find { it.name == this[zoom] } ?: ZoomMode.PINCH
)

fun MutablePreferences.save(options: Options) {
    this[zoom] = options.zoomMode.name
    this[pkTrash] = options.pkTrashButton
    this[tapMode] = options.pkTap.name
    this[undo] = options.undoEnabled
    this[intensity] = options.particles
    options.pinned?.let { this[pins] = it }
    this[palette] = options.colors.mapTo(mutableSetOf()) { "${it.value}:${it.key}" }
    this[mode] = options.appearance.name
    this[force] = options.strength
    this[actions] = options.buttons.mapTo(mutableSetOf()) { it.name }
}
