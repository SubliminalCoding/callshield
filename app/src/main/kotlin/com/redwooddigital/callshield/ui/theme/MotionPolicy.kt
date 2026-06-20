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

/** Pure policy helpers for the living home hero. */
object CallShieldHeroMotionPolicy {
    fun countTargetValue(blockedCount: Int): Int =
        blockedCount.coerceAtLeast(0)

    fun countStartValue(blockedCount: Int, animationsEnabled: Boolean): Int {
        val target = countTargetValue(blockedCount)
        return if (animationsEnabled && target > 0) 0 else target
    }

    fun glowAlpha(isProtected: Boolean, animationsEnabled: Boolean, pulse: Float): Float {
        if (!isProtected) return 0.10f
        if (!animationsEnabled) return 0.24f
        return 0.20f + 0.10f * pulse.coerceIn(0f, 1f)
    }

    fun shieldScale(isProtected: Boolean, animationsEnabled: Boolean, pulse: Float): Float {
        if (!isProtected || !animationsEnabled) return 1f
        return 1f + 0.035f * pulse.coerceIn(0f, 1f)
    }

    fun shieldAlpha(isProtected: Boolean): Float =
        if (isProtected) 0.92f else 0.37f

    fun shouldBreathe(isProtected: Boolean, animationsEnabled: Boolean): Boolean =
        isProtected && animationsEnabled
}
