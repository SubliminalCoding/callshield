package com.redwooddigital.callshield.ui.theme

/** Pure policy helpers behind the Compose motion system. */
object CallShieldMotionPolicy {
    fun animationsEnabled(animatorDurationScale: Float): Boolean =
        animatorDurationScale > 0f

    fun durationMillis(baseMillis: Int, animationsEnabled: Boolean): Int =
        if (animationsEnabled) baseMillis.coerceAtLeast(0) else 0

    fun staggerDelayMillis(index: Int, stepMillis: Int, animationsEnabled: Boolean): Long =
        if (animationsEnabled) {
            index.coerceAtLeast(0).toLong() * stepMillis.coerceAtLeast(0).toLong()
        } else {
            0L
        }

    fun pressedScale(pressed: Boolean, enabled: Boolean, animationsEnabled: Boolean): Float =
        if (pressed && enabled && animationsEnabled) 0.985f else 1f
}
