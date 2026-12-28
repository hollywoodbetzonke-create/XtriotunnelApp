package com.nh.xtriotunnelapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.nh.xtriotunnelapp.model.TrafficSample
import com.nh.xtriotunnelapp.ui.theme.SignalUpload
import kotlin.math.max

@Composable
fun TrafficSparklineChart(
    samples: List<TrafficSample>,
    isConnected: Boolean,
    modifier: Modifier = Modifier
) {
    val downColor = if (isConnected) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.outline
    }
    val upColor = if (isConnected) {
        SignalUpload
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    }
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
    ) {
        val w = size.width
        val h = size.height
        val padTop = 8.dp.toPx()
        val padBottom = 6.dp.toPx()
        val usableH = (h - padTop - padBottom).coerceAtLeast(1f)

        // Subtle horizontal guide lines
        for (i in 0..2) {
            val y = padTop + (usableH / 2f) * i
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        if (samples.size < 2) return@Canvas
        val peak = max(
            12f,
            samples.maxOfOrNull { max(it.downMbps, it.upMbps) } ?: 12f
        ) * 1.15f
        val stepX = w / (samples.size - 1).toFloat()

        fun buildLinePath(selector: (TrafficSample) -> Float): Path {
            val path = Path()
            samples.forEachIndexed { index, sample ->
                val x = index * stepX
                val ratio = (selector(sample) / peak).coerceIn(0f, 1f)
                val y = padTop + usableH * (1f - ratio)
                if (index == 0) {
                    path.moveTo(x, y)
                } else {
                    val prevRatio = (selector(samples[index - 1]) / peak).coerceIn(0f, 1f)
                    val prevX = (index - 1) * stepX
                    val prevY = padTop + usableH * (1f - prevRatio)
                    val midX = (prevX + x) / 2f
                    path.cubicTo(midX, prevY, midX, y, x, y)
                }
            }
            return path
        }

        val downPath = buildLinePath { it.downMbps }
        val downFill = Path().apply {
            addPath(downPath)
            lineTo(w, h - padBottom)
            lineTo(0f, h - padBottom)
            close()
        }
        drawPath(
            path = downFill,
            brush = Brush.verticalGradient(
                colors = listOf(downColor.copy(alpha = 0.25f), Color.Transparent),
                startY = padTop,
                endY = h
            )
        )
        drawPath(
            path = downPath,
            color = downColor,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val upPath = buildLinePath { it.upMbps }
        drawPath(
            path = upPath,
            color = upColor,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
