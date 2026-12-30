package com.picky.ui.animation

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import com.picky.domain.Decision
import com.picky.ui.gesture.MotionSpec as Spec
import com.picky.ui.theme.Editorial
import com.picky.ui.theme.LocalStyle
import kotlin.math.min
import kotlin.random.Random

private fun Editorial.feedback(side: Decision) = when (side) {
    Decision.REMOVE -> remove
    Decision.KEEP -> save
    Decision.FAVORITE -> star
}

/** Each edge can fade independently when the finger changes direction. */
internal class EdgeGlow {
    private val levels = FloatArray(Decision.entries.size)
    operator fun get(edge: Decision) = levels[edge.ordinal]
    val visible get() = levels.any { it > 0f }

    fun frame(dt: Float, direction: Decision?, progress: Float) {
        val t = ((progress - Spec.glowStart) / (1f - Spec.glowStart)).coerceIn(0f, 1f)
        val strength = t * t * (3f - 2f * t)
        for (edge in Decision.entries) {
            val target = if (direction == edge) strength else 0f
            levels[edge.ordinal] = maxOf(target, this[edge] - dt / Spec.glowFadeMs)
        }
    }
}

// Distances in dp, lifetime in ms. Profiles are shared across the entire pool.
private enum class Trail(
    val lifeMin: Int, val lifeMax: Int, val spread: Float, val drift: Float,
    val radius: Float, val fillMs: Float
) {
    Scatter(210, 380, 9f, 18f, .66f, 200f),
    Flow(410, 620, 7f, 32f, .83f, 320f),
    Rise(370, 600, 21f, 8f, .72f, 310f)
}

private fun Decision.trail() = when (this) {
    Decision.REMOVE -> Trail.Scatter
    Decision.KEEP -> Trail.Flow
    Decision.FAVORITE -> Trail.Rise
}

private class Grain {
    lateinit var side: Decision
    var age = 0f
    var life = 0f
    var origin = 0f
    var drift = 0f
    var range = 0f
    var radius = 0f
    var alpha = 0f
}

/** Fixed pool. Particles keep their birth edge even when the drag turns. */
internal class DustPool(private val intensity: Float = 1f) {
    private val grains = Array(Spec.dustCount * 2) { Grain() }
    private var cursor = 0
    private var quota = 0f
    private var emitting: Decision? = null
    var alive = false
        private set

    internal fun liveCount(side: Decision) = grains.count { it.age < it.life && it.side == side }

    fun frame(dt: Float, direction: Decision?, progress: Float, accent: Boolean = false) {
        var active = 0
        alive = false
        for (g in grains) {
            if (g.age >= g.life) continue
            g.age += dt
            if (g.age < g.life) {
                alive = true
                if (g.side == direction) active++
            }
        }
        if (direction != emitting) {
            quota = 0f
            emitting = direction
        }
        if (direction == null || progress <= 0f || intensity <= 0f) return
        val trail = direction.trail()
        // Reserve headroom for a single threshold accent without growing the pool.
        val target = if (direction == Decision.FAVORITE) 42 else 54
        val desired = ((Spec.dustMinCount + (target - Spec.dustMinCount) * progress) * intensity).toInt()
        // Accumulate births by elapsed time, never by the number of rendered frames.
        quota += desired * dt / trail.fillMs
        val base = min(quota.toInt(), (desired - active).coerceAtLeast(0))
        val extra = if (accent && direction == Decision.FAVORITE && progress >= 1f) (5 * intensity).toInt() else 0
        val count = min(base + extra, (Spec.dustCount - active).coerceAtLeast(0))
        quota -= quota.toInt()
        repeat(count) {
            // Do not recycle a still-visible grain when the drag turns or restarts.
            var checked = 0
            while (grains[cursor].age < grains[cursor].life) {
                if (++checked >= grains.size) return
                cursor = (cursor + 1) % grains.size
            }
            val g = grains[cursor]
            cursor = (cursor + 1) % grains.size
            g.side = direction
            g.age = 0f
            g.life = Random.nextInt(trail.lifeMin, trail.lifeMax).toFloat()
            g.origin = .06f + Random.nextFloat() * .88f
            g.drift = trail.drift * if (direction == Decision.KEEP) {
                -.5f - Random.nextFloat() * .5f
            } else Random.nextFloat() * 2f - 1f
            g.range = trail.spread * (.35f + Random.nextFloat() * .65f) * (.52f + .48f * progress)
            g.radius = Random.nextFloat()
            g.alpha = .64f + Random.nextFloat() * .36f
            alive = true
        }
    }

    fun draw(scope: DrawScope, style: Editorial) = with(scope) {
        val dust = style.dust
        for (g in grains) {
            if (g.age >= g.life) continue
            val t = g.age / g.life
            val travel = when (g.side) {
                Decision.REMOVE -> t * (2f - t)
                Decision.KEEP -> .15f + .85f * t
                Decision.FAVORITE -> 1f - t
            }
            val pad = dust.maxRadius * density
            val top = g.side == Decision.FAVORITE
            val band = if (top) min(size.height * .1f, 26f * density) else style.gap.toPx()
            val inward = pad + min(g.range * density, (band - 2f * pad).coerceAtLeast(0f)) * travel
            val drift = g.drift * t * density
            val y = size.height * g.origin + drift.coerceIn(-size.height * .05f, size.height * .05f)
            val center = when (g.side) {
                Decision.REMOVE -> Offset(inward, y)
                Decision.KEEP -> Offset(size.width - inward, y)
                Decision.FAVORITE -> Offset(size.width * g.origin + drift, inward)
            }
            drawCircle(
                color = style.feedback(g.side),
                radius = (dust.minRadius + g.radius * (dust.maxRadius - dust.minRadius)) *
                    g.side.trail().radius * density * (1f - .42f * t),
                center = center, alpha = dust.opacity * g.alpha * min(1f, t * 12f) * (1f - t * t)
            )
        }
    }
}

@Composable
fun EdgeDust(motion: CardMotion, reducedMotion: Boolean, modifier: Modifier) {
    val style = LocalStyle.current
    val pool = remember(style.dust) { DustPool(style.dust.intensity) }
    val glow = remember { EdgeGlow() }
    val depth = with(LocalDensity.current) { style.dust.glowDepth.toPx() }
    val brushes = remember(style, depth) {
        Decision.entries.associateWith { edge ->
            val color = style.feedback(edge)
            Brush.radialGradient(
                0f to color, .45f to color.copy(alpha = .45f), 1f to color.copy(alpha = 0f),
                center = Offset.Zero, radius = depth
            )
        }
    }
    var tick by remember { mutableIntStateOf(0) }
    val emitting by remember(motion) { derivedStateOf { motion.emit != null && motion.progress > 0f } }
    LaunchedEffect(motion, emitting, reducedMotion) {
        if (reducedMotion) motion.takeGoldAccent()
        var last = 0L
        while ((!reducedMotion && motion.emit != null && motion.progress > 0f) || pool.alive || glow.visible) {
            withFrameMillis { now ->
                val dt = if (last == 0L) 16f else (now - last).toFloat().coerceAtMost(80f)
                val edge = if (reducedMotion) null else motion.emit
                pool.frame(dt, edge, motion.progress, motion.takeGoldAccent())
                glow.frame(dt, if (motion.dragging) edge else null, motion.progress)
                last = now
                tick++
            }
        }
    }
    Canvas(modifier) {
        @Suppress("UNUSED_EXPRESSION")
        tick
        if (reducedMotion) {
            // A stationary rule retains direction and threshold feedback without a frame loop.
            motion.emit?.let { edge ->
                val line = 2f * density
                val top = edge == Decision.FAVORITE
                val x = if (edge == Decision.KEEP) size.width - line else 0f
                val extent = if (top) Size(size.width, line) else Size(line, size.height)
                drawRect(style.feedback(edge), Offset(x, 0f), extent, alpha = motion.progress)
            }
        }
        if (glow.visible) {
            for (edge in Decision.entries) {
                val intensity = glow[edge]
                if (intensity <= 0f) continue
                val top = edge == Decision.FAVORITE
                val origin = when (edge) {
                    Decision.REMOVE -> Offset(0f, size.height * .48f)
                    Decision.KEEP -> Offset(size.width, size.height * .48f)
                    Decision.FAVORITE -> Offset(size.width / 2, 0f)
                }
                val sx = if (top) size.width * .48f / depth else style.gap.toPx() / depth
                val sy = if (top) .65f else size.height * .39f / depth
                withTransform({
                    translate(origin.x, origin.y)
                    scale(sx, sy, Offset.Zero)
                }) {
                    drawCircle(brushes.getValue(edge), radius = depth, center = Offset.Zero,
                        alpha = intensity * style.dust.glowOpacity)
                }
            }
        }
        if (pool.alive) pool.draw(this, style)
    }
}
