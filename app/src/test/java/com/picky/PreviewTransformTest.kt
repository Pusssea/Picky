package com.picky

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.picky.ui.gesture.PreviewTransform
import org.junit.Assert.*
import org.junit.Test

class PreviewTransformTest {
    private val view = Size(720f, 1400f)

    @Test fun fitPreservesLandscapeAndLongScreenshots() {
        assertEquals(Size(720f, 360f), PreviewTransform.fit(view, 2f))
        assertEquals(Size(175f, 1400f), PreviewTransform.fit(view, .125f))
    }

    @Test fun pinchKeepsDetailUnderTheMovingFingers() {
        val focus = Offset(90f, -50f)
        val pan = Offset(12f, 30f)
        val result = PreviewTransform().change(view, view, focus, pan, 2f)
        assertEquals(focus + pan, focus * result.scale + result.offset)
    }

    @Test fun panStaysInsideAndReturningToFitResetsPosition() {
        val fit = PreviewTransform.fit(view, .125f)
        val moved = PreviewTransform().change(view, fit, Offset.Zero, Offset(80f, -5000f), 2f)
        assertEquals(Offset(0f, -700f), moved.offset)
        assertEquals(PreviewTransform(), moved.change(view, fit, Offset.Zero, Offset.Zero, .2f))
        assertEquals(6f, moved.change(view, fit, Offset.Zero, Offset.Zero, 10f).scale, 0f)
    }
}
