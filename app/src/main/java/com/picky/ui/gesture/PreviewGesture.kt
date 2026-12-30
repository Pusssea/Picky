package com.picky.ui.gesture

import androidx.compose.foundation.gestures.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.toSize
import com.picky.data.ZoomMode
import kotlin.math.abs

internal class PreviewTarget(val uri: String, val thumbnail: Boolean) {
    var layout: LayoutCoordinates? = null
}

internal class PhotoPeek(val target: PreviewTarget, val view: Size, private val focus: Offset, hold: Boolean) {
    private var fit = view
    private val initialZoom = if (hold && !target.thumbnail) 2f else 1f
    var transform by mutableStateOf(PreviewTransform())
        private set

    fun setAspect(aspect: Float) {
        fit = PreviewTransform.fit(view, aspect)
        if (transform == PreviewTransform() && initialZoom > 1f) {
            val start = Offset(focus.x * fit.width, focus.y * fit.height)
            transform = transform.change(view, fit, start, Offset.Zero, initialZoom)
        } else transform = transform.change(view, fit, Offset.Zero, Offset.Zero, 1f)
    }

    fun update(event: PointerEvent, zoom: Float) {
        val centroid = event.calculateCentroid(useCurrent = false)
        if (!centroid.isSpecified) return
        transform = transform.change(view, fit, centroid - view.center, event.calculatePan(), zoom)
    }
}

internal class PreviewController {
    val targets = mutableSetOf<PreviewTarget>()
    var layout: LayoutCoordinates? = null
    var active by mutableStateOf<PhotoPeek?>(null)

    fun hit(point: Offset): Pair<PreviewTarget, Rect>? {
        val parent = layout?.takeIf { it.isAttached } ?: return null
        for (target in targets) {
            val node = target.layout?.takeIf { it.isAttached } ?: continue
            val bounds = parent.localBoundingBoxOf(node)
            if (bounds.contains(point)) return target to bounds
        }
        return null
    }
}

// An ancestor sees both fingers even when they land on different thumbnails.
// Leave ordinary taps, scroll and swipe alone until a preview takes ownership.
internal fun Modifier.previewGestures(host: PreviewController, mode: ZoomMode): Modifier =
    onGloballyPositioned { host.layout = it }.pointerInput(host, mode) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val (target, bounds) = host.hit(down.position) ?: return@awaitEachGesture
            val slop = viewConfiguration.touchSlop
            val timeout = viewConfiguration.longPressTimeoutMillis
            val hold = mode == ZoomMode.HOLD && withTimeoutOrNull(timeout) {
                while (true) {
                    val changes = awaitPointerEvent(PointerEventPass.Initial).changes
                    if (changes.size > 1 || !changes.first().pressed ||
                        (changes.first().position - down.position).getDistance() > slop) break
                }
                false
            } == null
            if (!hold) {
                // An ordinary one-finger drag belongs to the card or scroll container.
                var moved = false
                while (currentEvent.changes.size == 1) {
                    val change = currentEvent.changes.first()
                    moved = moved || (change.position - down.position).getDistance() > slop
                    if (!change.pressed) {
                        if (!moved && change.uptimeMillis - down.uptimeMillis >= timeout) change.consume()
                        return@awaitEachGesture
                    }
                    awaitPointerEvent(PointerEventPass.Initial)
                }
                currentEvent.changes.forEach { it.consume() }
            }
            val focus = Offset((down.position.x - bounds.center.x) / bounds.width,
                (down.position.y - bounds.center.y) / bounds.height)
            val peek = PhotoPeek(target, size.toSize(), focus, hold)
            var distance = if (hold) 0f else currentEvent.changes.span()
            var finished = !hold && mode != ZoomMode.PINCH
            if (hold && target in host.targets) host.active = peek
            try {
                // Suppress the entire tail including the last UP, even with zoom off.
                while (currentEvent.changes.any { it.pressed }) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.changes.size != (if (hold) 1 else 2) ||
                        event.changes.any { !it.pressed } || target !in host.targets) {
                        finished = true
                        host.active = null
                    }
                    if (!finished) {
                        if (hold) peek.update(event, 1f)
                        else {
                            val next = event.changes.span()
                            if (host.active != null || abs(next - distance) > slop) {
                                host.active = peek
                                peek.update(event, next / distance)
                                distance = next
                            }
                        }
                    }
                    event.changes.forEach { it.consume() }
                }
            } finally {
                host.active = null
            }
        }
    }

private fun List<PointerInputChange>.span() =
    (this[0].position - this[1].position).getDistance().coerceAtLeast(1f)
