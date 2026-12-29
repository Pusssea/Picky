package com.picky

import androidx.compose.ui.geometry.Offset
import com.picky.domain.Decision.*
import com.picky.ui.gesture.DragPhysics as Physics
import com.picky.ui.gesture.SwipeRules
import org.junit.Assert.*
import org.junit.Test

class DragPhysicsTest {
    @Test fun upwardSlopeTightensAndReleasesContinuously() {
        var previous = 0f
        for (i in 1..2500) {
            val p = i / 1000f
            val distance = Physics.lift(p)
            val slope = (distance - previous) * 1000f
            assertTrue(slope in .549f..1.001f)
            assertEquals(Physics.liftSlope(p), slope, .003f)
            previous = distance
        }
        assertEquals(.85f, Physics.lift(1f), .0001f)
        assertEquals(1f, Physics.liftSlope(0f), 0f)
        assertEquals(.55f, Physics.liftSlope(1f), .0001f)
        assertTrue(Physics.liftSlope(1.5f) > .95f)
    }

    @Test fun thresholdHapticAndFlingUseRawInput() {
        val rules = SwipeRules(720f, 1040f, 2f)
        val threshold = rules.verticalThreshold
        assertFalse(rules.move(0f, -threshold + 1f))
        assertNull(rules.release(0f, 0f))
        assertTrue(rules.move(0f, -threshold))
        val raw = Offset(0f, -threshold)
        assertEquals(-threshold * .85f, Physics.visual(raw, threshold).y, .001f)
        assertEquals(1f, rules.progress, 0f)
        assertEquals(FAVORITE, rules.release(0f, 0f))
        assertEquals(550f, Physics.flightSpeed(FAVORITE, raw, threshold, 0f, -1000f), .01f)
        rules.move(0f, -threshold / 2)
        assertNull(rules.release(0f, 0f))
        assertEquals(FAVORITE, rules.release(0f, -2150f))
        assertFalse(rules.move(0f, -threshold * 1.2f))
    }

    @Test fun reverseAndAxisChangesKeepPositionAndTiltContinuous() {
        val rules = SwipeRules(720f, 1040f, 2f)
        val threshold = rules.verticalThreshold
        val original = Physics.visual(Offset(150f, -150f), threshold)
        rules.move(240f, -150f)
        rules.move(150f, -150f)
        assertEquals(KEEP, rules.direction)
        rules.move(150f, -240f)
        rules.move(150f, -150f)
        assertEquals(FAVORITE, rules.direction)
        assertEquals(original, Physics.visual(Offset(150f, -150f), threshold))
        assertEquals(Offset.Zero, Physics.visual(Offset.Zero, threshold))
        assertEquals(0f, Physics.angle(Offset(16f, -200f), 720), 0f)
        assertEquals(-8f, Physics.angle(Offset(-900f, 0f), 720), 0f)
        assertEquals(8f, Physics.angle(Offset(900f, 0f), 720), 0f)
        assertTrue(Physics.flightRate(REMOVE) > Physics.flightRate(KEEP))
    }
}
