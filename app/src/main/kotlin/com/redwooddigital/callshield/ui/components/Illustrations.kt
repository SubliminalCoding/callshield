package com.redwooddigital.callshield.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * On-brand, asset-free vector illustrations drawn on a single Compose [Canvas].
 * These replace flat icons in empty states and the first-run hero so empty
 * screens feel designed, not blank. All art uses the theme accent palette so it
 * stays coherent in light and dark.
 *
 * Each illustration self-animates a gentle entrance (scale + fade, and for the
 * shield a checkmark that draws on). When [reduceMotion] is true the art renders
 * fully formed with no motion — accessibility first.
 */

/** Shield with a checkmark — the brand mark. Used for the stats empty state and
 *  as the assembling hero in first-run onboarding. */
@Composable
fun ShieldCheckIllustration(
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
) {
    val reduceMotion = rememberIllustrationReduceMotion()
    val fillTop = MaterialTheme.colorScheme.primary
    val fillBottom = MaterialTheme.colorScheme.secondary
    val checkColor = MaterialTheme.colorScheme.onPrimary
    val ringColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)

    val progress = remember(reduceMotion) { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 720, easing = FastOutSlowInEasing))
        }
    }

    Canvas(modifier = modifier.size(size)) {
        val p = progress.value
        // Soft halo ring grows in first.
        drawCircle(
            color = ringColor,
            radius = (this.size.minDimension / 2f) * (0.55f + 0.45f * p),
            center = center,
        )
        // Shield eases up into place.
        val shieldScale = 0.86f + 0.14f * p
        scale(scale = shieldScale, pivot = center) {
            val shield = shieldPath(this.size)
            drawPath(
                path = shield,
                brush = Brush.verticalGradient(
                    colors = listOf(fillTop, fillBottom),
                    startY = 0f,
                    endY = this.size.height,
                ),
            )
        }
        // Checkmark draws on over the last 45% of the timeline.
        val checkPhase = ((p - 0.55f) / 0.45f).coerceIn(0f, 1f)
        if (checkPhase > 0f) {
            drawCheck(this.size, checkColor, checkPhase)
        }
    }
}

/** Empty blocklist: a shield with a friendly "+" inviting the first add. */
@Composable
fun EmptyBlocklistIllustration(
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
) {
    val fillTop = MaterialTheme.colorScheme.primary
    val fillBottom = MaterialTheme.colorScheme.secondary
    val plusColor = MaterialTheme.colorScheme.onPrimary
    val ringColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)

    val progress = entranceProgress(rememberIllustrationReduceMotion())

    Canvas(modifier = modifier.size(size)) {
        val p = progress
        drawCircle(
            color = ringColor,
            radius = (this.size.minDimension / 2f) * (0.55f + 0.45f * p),
            center = center,
        )
        scale(scale = 0.86f + 0.14f * p, pivot = center) {
            drawPath(
                path = shieldPath(this.size),
                brush = Brush.verticalGradient(listOf(fillTop, fillBottom), 0f, this.size.height),
            )
        }
        val w = this.size.width
        val h = this.size.height
        val arm = w * 0.13f * p
        val cx = w * 0.5f
        val cy = h * 0.5f
        val stroke = (w * 0.055f)
        drawLine(plusColor, Offset(cx - arm, cy), Offset(cx + arm, cy), stroke, StrokeCap.Round)
        drawLine(plusColor, Offset(cx, cy - arm), Offset(cx, cy + arm), stroke, StrokeCap.Round)
    }
}

/** Empty call log: a calm phone glyph with a quiet pulse ring — "nothing has
 *  needed screening yet." */
@Composable
fun EmptyCallLogIllustration(
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
) {
    val discTop = MaterialTheme.colorScheme.primary
    val discBottom = MaterialTheme.colorScheme.secondary
    val glyph = MaterialTheme.colorScheme.onPrimary
    val ringColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)

    val progress = entranceProgress(rememberIllustrationReduceMotion())

    Canvas(modifier = modifier.size(size)) {
        val p = progress
        val r = (this.size.minDimension / 2f)
        drawCircle(color = ringColor, radius = r * (0.6f + 0.4f * p), center = center)
        drawCircle(
            brush = Brush.verticalGradient(listOf(discTop, discBottom), 0f, this.size.height),
            radius = r * 0.62f * (0.9f + 0.1f * p),
            center = center,
        )
        // Phone handset: a rounded bar rotated, scaled by entrance.
        rotate(degrees = -32f, pivot = center) {
            scale(scale = 0.8f + 0.2f * p, pivot = center) {
                val w = this.size.width
                val h = this.size.height
                val path = Path().apply {
                    val left = w * 0.40f
                    val right = w * 0.60f
                    val top = h * 0.34f
                    val bottom = h * 0.66f
                    moveTo(left, top)
                    cubicTo(left - w * 0.04f, top, left - w * 0.04f, top + h * 0.10f, left + w * 0.02f, top + h * 0.12f)
                    lineTo(left + w * 0.02f, bottom - h * 0.12f)
                    cubicTo(left - w * 0.04f, bottom - h * 0.10f, left - w * 0.04f, bottom, left, bottom)
                    lineTo(right, bottom)
                    cubicTo(right + w * 0.04f, bottom, right + w * 0.04f, bottom - h * 0.10f, right - w * 0.02f, bottom - h * 0.12f)
                    lineTo(right - w * 0.02f, top + h * 0.12f)
                    cubicTo(right + w * 0.04f, top + h * 0.10f, right + w * 0.04f, top, right, top)
                    close()
                }
                drawPath(path = path, color = glyph)
            }
        }
    }
}

/** True when the user has turned system animations off (accessibility). Kept
 *  file-private so it never collides with the swarm's motion-system module. */
@Composable
private fun rememberIllustrationReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
}

/** Shared scale+fade entrance driver for the simpler illustrations. */
@Composable
private fun entranceProgress(reduceMotion: Boolean): Float {
    val anim = remember(reduceMotion) { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) {
            anim.snapTo(0f)
            anim.animateTo(1f, tween(durationMillis = 560, easing = FastOutSlowInEasing))
        }
    }
    return anim.value
}

/** Classic rounded shield centered in [area]. */
private fun shieldPath(area: Size): Path {
    val w = area.width
    val h = area.height
    return Path().apply {
        moveTo(w * 0.5f, h * 0.06f)
        lineTo(w * 0.84f, h * 0.20f)
        lineTo(w * 0.84f, h * 0.50f)
        cubicTo(w * 0.84f, h * 0.76f, w * 0.69f, h * 0.90f, w * 0.5f, h * 0.96f)
        cubicTo(w * 0.31f, h * 0.90f, w * 0.16f, h * 0.76f, w * 0.16f, h * 0.50f)
        lineTo(w * 0.16f, h * 0.20f)
        close()
    }
}

/** Draw a checkmark that "writes on" from 0..[phase] of its length. */
private fun DrawScope.drawCheck(area: Size, color: Color, phase: Float) {
    val w = area.width
    val h = area.height
    val full = Path().apply {
        moveTo(w * 0.36f, h * 0.50f)
        lineTo(w * 0.46f, h * 0.62f)
        lineTo(w * 0.66f, h * 0.38f)
    }
    val measure = PathMeasure().apply { setPath(full, false) }
    val drawn = Path()
    measure.getSegment(0f, measure.length * phase, drawn, true)
    drawPath(
        path = drawn,
        color = color,
        style = Stroke(width = w * 0.07f, cap = StrokeCap.Round),
    )
}
