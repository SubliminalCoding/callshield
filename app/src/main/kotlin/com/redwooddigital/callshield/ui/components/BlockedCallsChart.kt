package com.redwooddigital.callshield.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.redwooddigital.callshield.data.BlockedCallChartData
import com.redwooddigital.callshield.ui.theme.CallShieldTheme

/**
 * Premium gradient area chart of calls-blocked-over-time, drawn on a single
 * Compose [Canvas] for efficiency (no per-point composables). The line is a
 * smooth curve through the daily buckets; the fill is a vertical gradient that
 * fades to nothing; each day is marked with a dot and the latest day is
 * emphasized.
 *
 * The entrance is a left-to-right "draw on" reveal. When [reduceMotion] is true
 * (system animations disabled) the chart renders fully drawn with no motion —
 * accessibility first.
 */
@Composable
fun BlockedCallsChart(
    data: BlockedCallChartData,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
    height: Dp = 132.dp,
) {
    val motion = CallShieldTheme.motion
    val lineColor = MaterialTheme.colorScheme.primary
    val fillTop = lineColor.copy(alpha = 0.34f)
    val fillBottom = lineColor.copy(alpha = 0f)
    val dotColor = lineColor
    val dotCore = MaterialTheme.colorScheme.surface
    val baselineColor = MaterialTheme.colorScheme.outlineVariant

    val reveal = remember(data, reduceMotion) {
        Animatable(if (reduceMotion) 1f else 0f)
    }
    LaunchedEffect(data, reduceMotion) {
        if (!reduceMotion) {
            reveal.snapTo(0f)
            reveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = motion.chartMillis, easing = motion.standardEasing),
            )
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        val points = data.points
        if (points.isEmpty()) return@Canvas

        val topPad = 10f
        val bottomPad = 8f
        val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
        val baselineY = size.height - bottomPad

        fun px(xFraction: Float) = xFraction * size.width
        fun py(yFraction: Float) = topPad + (1f - yFraction.coerceIn(0f, 1f)) * usableHeight

        // Subtle baseline so an all-zero stretch still reads as a chart, not a void.
        drawLine(
            color = baselineColor,
            start = Offset(0f, baselineY),
            end = Offset(size.width, baselineY),
            strokeWidth = 1.5f,
        )

        // Smooth curve through the points using midpoint horizontal tangents.
        val linePath = Path()
        val first = points.first()
        linePath.moveTo(px(first.xFraction), py(first.yFraction))
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val cur = points[i]
            val prevX = px(prev.xFraction)
            val prevY = py(prev.yFraction)
            val curX = px(cur.xFraction)
            val curY = py(cur.yFraction)
            val midX = (prevX + curX) / 2f
            linePath.cubicTo(midX, prevY, midX, curY, curX, curY)
        }

        // Area fill = line path closed down to the baseline.
        val areaPath = Path().apply {
            addPath(linePath)
            lineTo(px(points.last().xFraction), baselineY)
            lineTo(px(first.xFraction), baselineY)
            close()
        }

        val revealWidth = size.width * reveal.value
        clipRect(left = 0f, top = 0f, right = revealWidth, bottom = size.height) {
            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(fillTop, fillBottom),
                    startY = topPad,
                    endY = baselineY,
                ),
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 4f),
            )
        }

        // Dots: only those already revealed, so they pop in with the wipe.
        points.forEach { point ->
            val cx = px(point.xFraction)
            if (cx <= revealWidth + 0.5f) {
                val cy = py(point.yFraction)
                val emphasized = point == points.last()
                val outer = if (emphasized) 7f else 5f
                drawCircle(color = dotColor, radius = outer, center = Offset(cx, cy))
                drawCircle(color = dotCore, radius = outer / 2.4f, center = Offset(cx, cy))
            }
        }
    }
}
