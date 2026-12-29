package com.picky

import com.picky.ui.animation.PhotoLift
import org.junit.Assert.*
import org.junit.Test

class PhotoLiftTest {
    @Test fun depthAndVisibleAlphaHaveDifferentRestStates() {
        val rest = PhotoLift.fraction(0f)
        assertEquals(.35f, PhotoLift.depthAlpha(rest), .0001f)
        assertEquals(0f, PhotoLift.visibleAlpha(0f, rest), 0f)
        assertEquals(.90f, PhotoLift.scale(rest), .0001f)
        assertEquals(24f, PhotoLift.offsetDp(rest), 0f)
        val top = PhotoLift.fraction(1f)
        assertEquals(1f, PhotoLift.visibleAlpha(1f, top), .0001f)
        assertEquals(1f, PhotoLift.scale(top), .0001f)
        assertEquals(0f, PhotoLift.offsetDp(top), 0f)
    }

    @Test fun followsReferenceStopsInEitherDirection() {
        val alpha = floatArrayOf(0f, .50f, .70f, .88f, 1f)
        val scale = floatArrayOf(.90f, .92f, .95f, .98f, 1f)
        val offset = floatArrayOf(24f, 19f, 12f, 5f, 0f)
        for (i in listOf(0, 1, 2, 3, 4, 3, 2, 1, 0)) {
            val p = i / 4f
            val f = PhotoLift.fraction(p)
            assertEquals(alpha[i], PhotoLift.visibleAlpha(p, f), .01f)
            assertEquals(scale[i], PhotoLift.scale(f), .002f)
            assertEquals(offset[i], PhotoLift.offsetDp(f), .2f)
        }
    }

    @Test fun clampsOvershootAndRevealsWithoutSteps() {
        var previous = 0f
        for (i in -100..1100) {
            val p = i / 1000f
            val f = PhotoLift.fraction(p)
            val alpha = PhotoLift.visibleAlpha(p, f)
            assertTrue(f in 0f..1f)
            assertTrue(alpha in previous..1f)
            assertTrue(alpha - previous < .005f)
            previous = alpha
        }
    }
}
