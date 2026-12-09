package com.homeverse.ai.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.homeverse.ai.ui.theme.HV

data class Slice(val value: Long, val color: Color)

/** Animated donut chart. Empty data draws a dim ring. */
@Composable
fun DonutChart(slices: List<Slice>, modifier: Modifier = Modifier, diameter: Dp = 170.dp, thickness: Dp = 26.dp) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(slices) { progress.snapTo(0f); progress.animateTo(1f, tween(900)) }
    Canvas(modifier.size(diameter)) {
        val stroke = thickness.toPx()
        val inset = stroke / 2
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val total = slices.sumOf { it.value }.toFloat()
        if (total <= 0f) {
            drawArc(Color.White.copy(alpha = 0.08f), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            return@Canvas
        }
        var start = -90f
        val gap = if (slices.size > 1) 2f else 0f
        for (s in slices) {
            val sweep = s.value / total * 360f * progress.value
            drawArc(s.color, start, (sweep - gap).coerceAtLeast(0.5f), false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
            start += sweep
        }
    }
}

/** Daily spending bars, scaled to the month's biggest day. */
@Composable
fun BarChart(values: List<Long>, modifier: Modifier = Modifier, height: Dp = 120.dp) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(values) { progress.snapTo(0f); progress.animateTo(1f, tween(700)) }
    Canvas(modifier.fillMaxWidth().height(height)) {
        val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()
        val n = values.size.coerceAtLeast(1)
        val slot = size.width / n
        val barW = slot * 0.62f
        values.forEachIndexed { i, v ->
            val h = (v / max) * size.height * progress.value
            val x = i * slot + (slot - barW) / 2
            if (v > 0) {
                drawRoundRect(Brush.verticalGradient(listOf(HV.Cyan, HV.Blue), startY = size.height - h, endY = size.height),
                    Offset(x, size.height - h), Size(barW, h), CornerRadius(barW / 3))
            } else {
                drawRoundRect(Color.White.copy(alpha = 0.07f), Offset(x, size.height - 3.dp.toPx()), Size(barW, 3.dp.toPx()), CornerRadius(2f))
            }
        }
    }
}
