package com.picky.ui.animation

/** Stateless transforms for the already mounted next photo. All distances are in dp. */
internal object PhotoLift {
    private const val revealEnd = .18f

    private fun smooth(p: Float) = p * p * (3f - 2f * p)

    // Blend linear tracking with smoothstep so the edges still respond to the finger.
    fun fraction(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return (p + smooth(p)) * .5f
    }

    fun scale(fraction: Float) = .90f + .10f * fraction
    fun offsetDp(fraction: Float) = 24f * (1f - fraction)

    fun depthAlpha(fraction: Float) =
        .35f + .65f * fraction + .10f * fraction * (1f - fraction)

    // Suppress letterbox bleed at rest, including during the last frames of undo.
    fun visibleAlpha(progress: Float, fraction: Float) =
        depthAlpha(fraction) * smooth((progress / revealEnd).coerceIn(0f, 1f))
}
