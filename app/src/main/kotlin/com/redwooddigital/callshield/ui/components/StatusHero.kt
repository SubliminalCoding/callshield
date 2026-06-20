package com.redwooddigital.callshield.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.ui.theme.CallShieldTheme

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
    val gradient = if (isProtected) {
        Brush.verticalGradient(listOf(extra.heroGradientTop, extra.heroGradientBottom))
    } else {
        Brush.verticalGradient(listOf(extra.paused, blend(extra.paused)))
    }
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
    val animatedCount by animateIntAsState(
        targetValue = blockedCount,
        animationSpec = tween(durationMillis = motion.emphasizedMillis, easing = motion.standardEasing),
        label = "blockedCount",
    )
    val animatedIndicatorColor by animateColorAsState(
        targetValue = indicatorColor,
        animationSpec = tween(durationMillis = motion.standardMillis, easing = motion.standardEasing),
        label = "indicatorColor",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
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
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier.size(56.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isProtected) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                contentDescription = null,
                                tint = onHero,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                    Spacer(Modifier.size(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        HeroIndicator(
                            stateWord = stateWord,
                            indicatorText = indicatorText,
                            indicatorColor = animatedIndicatorColor,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = onHero,
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = animatedCount.toString(),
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
