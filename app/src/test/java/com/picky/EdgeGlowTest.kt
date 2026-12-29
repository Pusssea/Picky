package com.picky

import com.picky.domain.Decision.*
import com.picky.ui.animation.EdgeGlow
import org.junit.Assert.*
import org.junit.Test

class EdgeGlowTest {
    @Test fun onlyTheApproachingEdgeLightsUp() {
        val glow = EdgeGlow()
        glow.frame(16f, REMOVE, .7f)
        assertFalse(glow.visible)
        glow.frame(16f, REMOVE, .9f)
        assertEquals(.5f, glow[REMOVE], .001f)
        glow.frame(16f, REMOVE, 1f)
        assertEquals(1f, glow[REMOVE], .001f)
        assertEquals(0f, glow[FAVORITE], .001f)
        assertEquals(0f, glow[KEEP], .001f)
    }

    @Test fun reversalAndReleaseFadeWithoutRelighting() {
        val glow = EdgeGlow()
        glow.frame(16f, KEEP, 1f)
        glow.frame(50f, FAVORITE, 1f)
        assertTrue(glow[KEEP] in 0.1f..0.9f)
        assertEquals(1f, glow[FAVORITE], .001f)
        glow.frame(120f, FAVORITE, .2f)
        assertEquals(0f, glow[KEEP], .001f)
        glow.frame(160f, null, 1f)
        assertFalse(glow.visible)
    }
}
