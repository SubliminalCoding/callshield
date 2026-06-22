package com.redwooddigital.callshield.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.ui.theme.CallShieldHeroMotionPolicy
import com.redwooddigital.callshield.ui.theme.CallShieldTheme
import kotlin.math.roundToInt

/**
 * The dramatic centerpiece of the Home screen. A big, confident status card with
 * a gradient field, a clear PROTECTED / PAUSED state, and a live blocked-count.
 * Reads as one summary to screen readers.
 */
@Composable
fun StatusHero(
    isProtected: Boolean,
    blockedCount: Int,
    modifier: Modifier = Modifier,
    headline: String? = null,
    supportingText: String? = null,
    actionText: String? = null,
    actionEnabled: Boolean = true,
    onAction: (() -> Unit)? = null,
) {
    val extra = CallShieldTheme.extraColors
    val motion = CallShieldTheme.motion
    val onHero = Color.White
    val stateWord = if (isProtected) "PROTECTED" else "PAUSED"
    val title = headline ?: if (isProtected) "You're protected" else "Protection paused"
    val support = supportingText ?: if (isProtected) {
        "CallShield is checking incoming calls in this profile."
    } else {
        "Turn on CallShield so it can block calls here."
    }
    val countLabel = "$blockedCount call${if (blockedCount == 1) "" else "s"} blocked"
    val indicatorText = if (isProtected) "Active in this profile" else "Setup needed"
    val indicatorColor = if (isProtected) extra.protected else extra.paused
    val topColor by animateColorAsState(
        targetValue = if (isProtected) extra.heroGradientTop else extra.paused,
        animationSpec = tween(durationMillis = motion.emphasizedMillis, easing = motion.standardEasing),
        label = "heroTopColor",
    )
    val bottomColor by animateColorAsState(
        targetValue = if (isProtected) extra.heroGradientBottom else blend(extra.paused),
        animationSpec = tween(durationMillis = motion.emphasizedMillis, easing = motion.standardEasing),
        label = "heroBottomColor",
    )
    val gradient = Brush.verticalGradient(listOf(topColor, bottomColor))
    val countTarget = CallShieldHeroMotionPolicy.countTargetValue(blockedCount)
    val animatedCount = remember(motion.animationsEnabled) {
        Animatable(
            CallShieldHeroMotionPolicy.countStartValue(
                blockedCount = countTarget,
                animationsEnabled = motion.animationsEnabled,
            ).toFloat(),
        )
    }
    LaunchedEffect(countTarget, motion.animationsEnabled) {
        if (motion.animationsEnabled) {
            animatedCount.animateTo(
                targetValue = countTarget.toFloat(),
                animationSpec = tween(durationMillis = motion.longMillis, easing = motion.standardEasing),
            )
        } else {
            animatedCount.snapTo(countTarget.toFloat())
        }
    }
    val markScale by animateFloatAsState(
        targetValue = if (isProtected) 1f else 0.94f,
        animationSpec = tween(durationMillis = motion.standardMillis, easing = motion.standardEasing),
        label = "heroMarkStateScale",
    )
    val animatedIndicatorColor by animateColorAsState(
        targetValue = indicatorColor,
        animationSpec = tween(durationMillis = motion.standardMillis, easing = motion.standardEasing),
        label = "indicatorColor",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "$title. $stateWord. $indicatorText. $countLabel. $support"
            },
        shape = MaterialTheme.shapes.extraLarge,
        tonalElevation = 3.dp,
        shadowElevation = 12.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(24.dp),
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LivingShieldMark(
                        isProtected = isProtected,
                        markScale = markScale,
                        onHero = onHero,
                        modifier = Modifier.size(62.dp),
                    )
                    Spacer(Modifier.size(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        AnimatedHeroStatus(
                            state = HeroStatusVisual(
                                stateWord = stateWord,
                                indicatorText = indicatorText,
                                title = title,
                                indicatorColor = animatedIndicatorColor,
                            ),
                            onHero = onHero,
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = animatedCount.value.roundToInt().coerceAtMost(countTarget).toString(),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Black,
                        color = onHero,
                    )
                    Spacer(Modifier.size(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = null,
                            tint = onHero.copy(alpha = 0.9f),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = "call${if (blockedCount == 1) "" else "s"} blocked",
                            style = MaterialTheme.typography.titleMedium,
                            color = onHero.copy(alpha = 0.9f),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = support,
                    style = MaterialTheme.typography.bodyLarge,
                    color = onHero.copy(alpha = 0.92f),
                )
                if (actionText != null && onAction != null) {
                    Spacer(Modifier.height(18.dp))
                    PrimaryButton(
                        text = actionText,
                        onClick = onAction,
                        enabled = actionEnabled,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = MaterialTheme.colorScheme.primary,
                            disabledContainerColor = Color.White.copy(alpha = 0.38f),
                            disabledContentColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.52f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                    )
                }
            }
        }
    }
}

private data class HeroStatusVisual(
    val stateWord: String,
    val indicatorText: String,
    val title: String,
    val indicatorColor: Color,
)

@Composable
private fun AnimatedHeroStatus(
    state: HeroStatusVisual,
    onHero: Color,
) {
    val motion = CallShieldTheme.motion
    AnimatedContent(
        targetState = state,
        transitionSpec = {
            (
                fadeIn(animationSpec = tween(motion.standardMillis, easing = motion.standardEasing)) +
                    scaleIn(initialScale = 0.98f, animationSpec = tween(motion.standardMillis, easing = motion.standardEasing))
                ) togetherWith (
                fadeOut(animationSpec = tween(motion.quickMillis, easing = motion.standardEasing)) +
                    scaleOut(targetScale = 0.98f, animationSpec = tween(motion.quickMillis, easing = motion.standardEasing))
                )
        },
        label = "hero status transition",
    ) { visual ->
        Column {
            HeroIndicator(
                stateWord = visual.stateWord,
                indicatorText = visual.indicatorText,
                indicatorColor = visual.indicatorColor,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = visual.title,
                style = MaterialTheme.typography.headlineLarge,
                color = onHero,
            )
        }
    }
}

@Composable
private fun LivingShieldMark(
    isProtected: Boolean,
    markScale: Float,
    onHero: Color,
    modifier: Modifier = Modifier,
) {
    val motion = CallShieldTheme.motion
    val shouldBreathe = CallShieldHeroMotionPolicy.shouldBreathe(
        isProtected = isProtected,
        animationsEnabled = motion.animationsEnabled,
    )
    val pulse = if (shouldBreathe) {
        val transition = rememberInfiniteTransition(label = "hero shield breath")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = motion.longMillis, easing = motion.standardEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "hero shield pulse",
        )
        value
    } else {
        0f
    }
    val glowAlpha = CallShieldHeroMotionPolicy.glowAlpha(
        isProtected = isProtected,
        animationsEnabled = motion.animationsEnabled,
        pulse = pulse,
    )
    val breathScale = CallShieldHeroMotionPolicy.shieldScale(
        isProtected = isProtected,
        animationsEnabled = motion.animationsEnabled,
        pulse = pulse,
    )

    Canvas(modifier = modifier) {
        val min = size.minDimension
        drawCircle(
            color = onHero.copy(alpha = glowAlpha),
            radius = min * (0.42f + 0.04f * pulse),
            center = center,
        )
        drawCircle(
            color = onHero.copy(alpha = if (isProtected) 0.18f else 0.13f),
            radius = min * 0.36f,
            center = center,
        )
        scale(scale = markScale * breathScale, pivot = center) {
            val shield = heroShieldPath(size.width, size.height)
            drawPath(
                path = shield,
                color = onHero.copy(alpha = CallShieldHeroMotionPolicy.shieldAlpha(isProtected)),
            )
            if (isProtected) {
                drawLine(
                    color = Color(0xFF153B1D),
                    start = androidx.compose.ui.geometry.Offset(size.width * 0.38f, size.height * 0.51f),
                    end = androidx.compose.ui.geometry.Offset(size.width * 0.47f, size.height * 0.61f),
                    strokeWidth = min * 0.055f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color(0xFF153B1D),
                    start = androidx.compose.ui.geometry.Offset(size.width * 0.47f, size.height * 0.61f),
                    end = androidx.compose.ui.geometry.Offset(size.width * 0.65f, size.height * 0.39f),
                    strokeWidth = min * 0.055f,
                    cap = StrokeCap.Round,
                )
            } else {
                drawLine(
                    color = Color(0xFF4A2600),
                    start = androidx.compose.ui.geometry.Offset(size.width * 0.50f, size.height * 0.32f),
                    end = androidx.compose.ui.geometry.Offset(size.width * 0.50f, size.height * 0.56f),
                    strokeWidth = min * 0.052f,
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = Color(0xFF4A2600),
                    radius = min * 0.032f,
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.50f, size.height * 0.66f),
                )
            }
            drawPath(
                path = shield,
                color = onHero.copy(alpha = 0.28f),
                style = Stroke(width = min * 0.024f),
            )
        }
    }
}

@Composable
private fun HeroIndicator(
    stateWord: String,
    indicatorText: String,
    indicatorColor: Color,
) {
    Surface(
        color = Color.White.copy(alpha = 0.16f),
        shape = MaterialTheme.shapes.small,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(indicatorColor),
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = "$stateWord - $indicatorText",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.9f),
            )
        }
    }
}

/** Slightly darken a color for the bottom of the paused gradient. */
private fun blend(color: Color): Color = Color(
    red = color.red * 0.72f,
    green = color.green * 0.72f,
    blue = color.blue * 0.72f,
    alpha = color.alpha,
)

private fun heroShieldPath(width: Float, height: Float): Path =
    Path().apply {
        moveTo(width * 0.50f, height * 0.13f)
        lineTo(width * 0.76f, height * 0.24f)
        lineTo(width * 0.76f, height * 0.48f)
        cubicTo(width * 0.76f, height * 0.70f, width * 0.63f, height * 0.82f, width * 0.50f, height * 0.88f)
        cubicTo(width * 0.37f, height * 0.82f, width * 0.24f, height * 0.70f, width * 0.24f, height * 0.48f)
        lineTo(width * 0.24f, height * 0.24f)
        close()
    }
