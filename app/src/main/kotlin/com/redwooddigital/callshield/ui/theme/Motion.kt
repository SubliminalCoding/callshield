package com.redwooddigital.callshield.ui.theme

import android.provider.Settings
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

@Immutable
data class CallShieldMotionScheme(
    val animationsEnabled: Boolean = true,
    val quickBaseMillis: Int = 120,
    val standardBaseMillis: Int = 220,
    val emphasizedBaseMillis: Int = 420,
    val longBaseMillis: Int = 720,
    val chartBaseMillis: Int = 900,
    val staggerStepMillis: Int = 70,
    val standardEasing: Easing = FastOutSlowInEasing,
) {
    val quickMillis: Int
        get() = CallShieldMotionPolicy.durationMillis(quickBaseMillis, animationsEnabled)
    val standardMillis: Int
        get() = CallShieldMotionPolicy.durationMillis(standardBaseMillis, animationsEnabled)
    val emphasizedMillis: Int
        get() = CallShieldMotionPolicy.durationMillis(emphasizedBaseMillis, animationsEnabled)
    val longMillis: Int
        get() = CallShieldMotionPolicy.durationMillis(longBaseMillis, animationsEnabled)
    val chartMillis: Int
        get() = CallShieldMotionPolicy.durationMillis(chartBaseMillis, animationsEnabled)

    fun staggerDelayMillis(index: Int, stepMillis: Int = staggerStepMillis): Long =
        CallShieldMotionPolicy.staggerDelayMillis(index, stepMillis, animationsEnabled)

    fun pressedScale(pressed: Boolean, enabled: Boolean): Float =
        CallShieldMotionPolicy.pressedScale(pressed, enabled, animationsEnabled)
}

internal val LocalCallShieldMotion = staticCompositionLocalOf { CallShieldMotionScheme() }

@Composable
internal fun rememberCallShieldMotionScheme(): CallShieldMotionScheme {
    val context = LocalContext.current
    return remember(context) {
        val animatorScale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        }.getOrDefault(1f)
        CallShieldMotionScheme(
            animationsEnabled = CallShieldMotionPolicy.animationsEnabled(animatorScale),
        )
    }
}

@Composable
fun rememberReduceMotion(): Boolean = !CallShieldTheme.motion.animationsEnabled

fun CallShieldMotionScheme.screenTransform(
    initialOrdinal: Int,
    targetOrdinal: Int,
): ContentTransform {
    val forward = targetOrdinal > initialOrdinal
    val enter: EnterTransition = fadeIn(
        animationSpec = tween(durationMillis = standardMillis, easing = standardEasing),
    ) + slideInHorizontally(
        animationSpec = tween(durationMillis = standardMillis, easing = standardEasing),
        initialOffsetX = { width ->
            if (!animationsEnabled) {
                0
            } else if (forward) {
                width / 10
            } else {
                -width / 10
            }
        },
    )
    val exit: ExitTransition = fadeOut(
        animationSpec = tween(durationMillis = quickMillis, easing = standardEasing),
    ) + slideOutHorizontally(
        animationSpec = tween(durationMillis = quickMillis, easing = standardEasing),
        targetOffsetX = { width ->
            if (!animationsEnabled) {
                0
            } else if (forward) {
                -width / 16
            } else {
                width / 16
            }
        },
    )
    return enter togetherWith exit
}

fun CallShieldMotionScheme.expandFadeTransform(): ContentTransform =
    (
        fadeIn(animationSpec = tween(durationMillis = standardMillis, easing = standardEasing)) +
            expandVertically(animationSpec = tween(durationMillis = standardMillis, easing = standardEasing))
        ) togetherWith (
        fadeOut(animationSpec = tween(durationMillis = quickMillis, easing = standardEasing)) +
            shrinkVertically(animationSpec = tween(durationMillis = quickMillis, easing = standardEasing))
        )
