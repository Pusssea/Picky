package com.picky.ui.animation

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.picky.domain.Decision
import com.picky.ui.gesture.MotionSpec as Spec
import com.picky.ui.theme.Editorial
import com.picky.ui.theme.LocalStyle
import kotlin.math.min
import kotlin.random.Random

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
private class Pool {
    private val grains = Array(Spec.dustCount * 2) { Grain() }
    private var cursor = 0
    private var quota = 0f
    var alive = false

    fun frame(dt: Float, direction: Decision?, progress: Float) {
        var active = 0
        alive = false
        for (g in grains) {
            g.age += dt
            if (g.age < g.life) {
                alive = true
                if (g.side == direction) active++
            }
        }
        if (direction == null || progress <= 0f) {
            quota = 0f
            return
        }
        val desired = (Spec.dustMinCount + (Spec.dustCount - Spec.dustMinCount) * progress).toInt()
        quota += (desired * dt / 430f) + (desired - active).coerceAtLeast(0) * .22f
        val count = min(quota.toInt(), (desired - active).coerceAtLeast(0))
        quota = (quota - count).coerceAtMost(3f)
        repeat(count) {
            val g = grains[cursor]
            cursor = (cursor + 1) % grains.size
            g.side = direction
            g.age = 0f
            g.life = Random.nextInt(Spec.dustLifeMin, Spec.dustLifeMax).toFloat()
            g.origin = .06f + Random.nextFloat() * .88f
            g.drift = Random.nextFloat() * 36f - 18f
            g.range = Random.nextInt(Spec.dustSpreadMin, Spec.dustSpreadMax) * (.52f + .48f * progress)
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
            val inward = (1f + g.range * t * (.48f + .52f * t)) * density
            val drift = g.drift * t * density
            val y = size.height * g.origin + drift
            val center = when (g.side) {
                Decision.REMOVE -> Offset(inward, y)
                Decision.KEEP -> Offset(size.width - inward, y)
                Decision.FAVORITE -> Offset(size.width * g.origin + drift, inward)
            }
            drawCircle(
                color = when (g.side) {
                    Decision.REMOVE -> style.remove
                    Decision.KEEP -> style.save
                    Decision.FAVORITE -> style.star
                },
                radius = (dust.minRadius + g.radius * (dust.maxRadius - dust.minRadius)) * density * (1f - .42f * t),
                center = center, alpha = dust.opacity * g.alpha * min(1f, t * 12f) * (1f - t * t)
            )
        }
    }
}

@Composable
fun EdgeDust(motion: CardMotion, modifier: Modifier) {
    val style = LocalStyle.current
    val pool = remember { Pool() }
    var tick by remember { mutableIntStateOf(0) }
    val emitting by remember(motion) { derivedStateOf { motion.emit != null } }
    LaunchedEffect(motion, emitting) {
        var last = 0L
        while (motion.emit != null || pool.alive) {
            withFrameMillis { now ->
                val dt = if (last == 0L) 16f else (now - last).toFloat().coerceAtMost(80f)
                pool.frame(dt, motion.emit, motion.progress)
                last = now
                tick++
            }
        }
    }
    Canvas(modifier) {
        @Suppress("UNUSED_EXPRESSION")
        tick
        pool.draw(this, style)
    }
}
