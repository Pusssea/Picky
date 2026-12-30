package com.picky

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.picky.data.*
import org.junit.Assert.*
import org.junit.Test

class ZoomModeTest {
    @Test fun zoomDefaultsToPinchAndPersistsExactlyOneMode() {
        assertEquals(ZoomMode.PINCH, emptyPreferences().options().zoomMode)
        val preferences = mutablePreferencesOf()
        for (mode in listOf(ZoomMode.HOLD, ZoomMode.OFF, ZoomMode.PINCH)) {
            val options = Options(strength = 80, zoomMode = mode)
            preferences.save(options)
            assertEquals(options, preferences.options())
        }
    }
}
