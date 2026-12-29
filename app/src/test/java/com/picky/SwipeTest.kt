package com.picky

import com.picky.domain.Decision.*
import com.picky.ui.gesture.SwipeRules
import org.junit.Assert.*
import org.junit.Test

class SwipeTest {
    private val swipe = SwipeRules(1000f, 1500f, 2f)

    @Test fun thresholdAndHapticsAreIndependentOfCommit() {
        assertFalse(swipe.move(-279f, 5f))
        assertTrue(swipe.move(-280f, 2f))
        assertEquals(REMOVE, swipe.release(0f, 0f))
        swipe.move(-240f, 5f)
        assertFalse(swipe.move(-300f, 5f))
        swipe.move(-15f, 0f)
        assertNull(swipe.release(-8000f, 0f))
    }

    @Test fun axisHasHysteresisButCanChange() {
        swipe.move(80f, -40f)
        swipe.move(300f, -325f)
        assertEquals(KEEP, swipe.release(0f, 0f))
        swipe.move(260f, -350f)
        assertEquals(FAVORITE, swipe.release(0f, 0f))
        swipe.move(240f, 600f)
        assertNull(swipe.release(0f, 4000f))
        assertEquals(0f, swipe.progress)
    }

    @Test fun flingNeedsAlignedSpeedAndDistance() {
        swipe.move(100f, 15f)
        assertNull(swipe.release(-3000f, 0f))
        assertNull(swipe.release(3000f, 3100f))
        assertEquals(KEEP, swipe.release(3000f, 0f))
        swipe.move(0f, -100f)
        assertNull(swipe.release(0f, -5000f))
        swipe.move(0f, -120f)
        assertEquals(FAVORITE, swipe.release(0f, -5000f))
    }
}
