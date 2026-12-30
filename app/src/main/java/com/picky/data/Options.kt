package com.picky.data

import androidx.datastore.preferences.core.*
import com.picky.domain.Decision

enum class Appearance(val label: String) { SYSTEM("跟随系统"), LIGHT("浅色"), DARK("深色") }

data class Options(
    val appearance: Appearance = Appearance.SYSTEM,
    val strength: Int = 100,
    val buttons: Set<Decision> = Decision.entries.toSet()
)

private val mode = stringPreferencesKey("appearance")
private val force = intPreferencesKey("swipe_percent")
private val actions = stringSetPreferencesKey("tap_actions")

fun Preferences.options() = Options(
    Appearance.entries.find { it.name == this[mode] } ?: Appearance.SYSTEM,
    (this[force] ?: 100).coerceIn(60, 150),
    Decision.entries.filterTo(mutableSetOf()) { this[actions]?.contains(it.name) != false }
)

fun MutablePreferences.save(options: Options) {
    this[mode] = options.appearance.name
    this[force] = options.strength
    this[actions] = options.buttons.mapTo(mutableSetOf()) { it.name }
}
