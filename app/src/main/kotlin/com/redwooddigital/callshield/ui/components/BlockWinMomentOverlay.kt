package com.redwooddigital.callshield.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.redwooddigital.callshield.ui.BlockWinMoment
import com.redwooddigital.callshield.ui.BlockWinMomentPolicy
import com.redwooddigital.callshield.ui.theme.CallShieldTheme
import kotlinx.coroutines.delay
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/**
 * Brief, glowy "blocked" moment for deliberate user block actions. Reduced
 * motion still shows the confirmation, but skips the pulse/burst animation.
 */
@Composable
fun BlockWinMomentOverlay(
    moment: BlockWinMoment?,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val motion = CallShieldTheme.motion
    val haptics = LocalHapticFeedback.current
    var visible by remember { mutableStateOf(false) }
    val burst = remember { Animatable(1f) }

    LaunchedEffect(moment?.id) {
        val current = moment ?: return@LaunchedEffect
        val celebrate = BlockWinMomentPolicy.shouldCelebrate(current.trigger, saved = true)
        if (!celebrate) return@LaunchedEffect

        visible = true
        burst.snapTo(0f)
        if (BlockWinMomentPolicy.shouldHaptic(celebrate, hapticsEnabled)) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        if (BlockWinMomentPolicy.shouldPulse(motion.animationsEnabled, celebrate)) {
            burst.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = motion.emphasizedMillis, easing = motion.standardEasing),
            )
        } else {
            burst.snapTo(1f)
        }
        delay(if (motion.animationsEnabled) 820L else 520L)
        visible = false
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier.zIndex(1f),
        enter = fadeIn(
            animationSpec = tween(durationMillis = motion.quickMillis, easing = motion.standardEasing),
        ) + scaleIn(
            initialScale = if (motion.animationsEnabled) 0.92f else 1f,
            animationSpec = tween(durationMillis = motion.standardMillis, easing = motion.standardEasing),
        ),
        exit = fadeOut(
            animationSpec = tween(durationMillis = motion.quickMillis, easing = motion.standardEasing),
        ) + scaleOut(
            targetScale = if (motion.animationsEnabled) 0.98f else 1f,
            animationSpec = tween(durationMillis = motion.quickMillis, easing = motion.standardEasing),
        ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            BurstCanvas(
                progress = burst.value,
                enabled = motion.animationsEnabled,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxSize(),
            )
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                tonalElevation = 6.dp,
                shadowElevation = 18.dp,
                modifier = Modifier
                    .semantics { contentDescription = "Blocked. Caller added to the blocklist." }
                    .graphicsLayer {
                        val pulse = if (motion.animationsEnabled) (1f - burst.value) * 0.04f else 0f
                        scaleX = 1f + pulse
                        scaleY = 1f + pulse
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                    )
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        Text(
                            text = "Blocked",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Caller added to your shield",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.86f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BurstCanvas(
    progress: Float,
    enabled: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return
    Canvas(modifier = modifier) {
        val p = progress.coerceIn(0f, 1f)
        val alpha = (1f - p).coerceIn(0f, 1f)
        val distance = 34.dp.toPx() * p
        val center = Offset(size.width / 2f, size.height / 2f)
        val particles = listOf(
            Offset(-1.8f, -0.8f),
            Offset(-1.1f, 1.0f),
            Offset(-0.2f, -1.4f),
            Offset(0.9f, -1.1f),
            Offset(1.6f, 0.5f),
            Offset(0.4f, 1.3f),
        )
        particles.forEachIndexed { index, direction ->
            val tint = if (index % 2 == 0) color else Color.White
            drawCircle(
                color = tint.copy(alpha = alpha * 0.78f),
                radius = (3.5f + index % 3).dp.toPx(),
                center = Offset(
                    x = center.x + direction.x * distance,
                    y = center.y + direction.y * distance,
                ),
            )
        }
    }
}
