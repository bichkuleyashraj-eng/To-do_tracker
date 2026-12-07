package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.usage.AppUsageReader
import kotlin.math.max

/**
 * Smooth bezier area progress chart (100% offline Compose Canvas)
 * for Daily Habit % and Yearly Monthly % charts.
 */
@Composable
fun SmoothAreaProgressChart(
    values: List<Float>,
    xLabels: List<String>,
    highlightIndex: Int = -1,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    fillTopColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.32f),
    fillBottomColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.02f),
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val mutedText = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface
    val milestoneColor = MaterialTheme.colorScheme.tertiary

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .height(160.dp)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text("100%", style = MaterialTheme.typography.labelSmall, color = mutedText)
                Text("50%", style = MaterialTheme.typography.labelSmall, color = mutedText)
                Text("0%", style = MaterialTheme.typography.labelSmall, color = mutedText)
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(160.dp)
            ) {
                val w = size.width
                val h = size.height
                val topPad = 10.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val chartH = (h - topPad - bottomPad).coerceAtLeast(1f)

                listOf(0f, 0.5f, 1f).forEach { fraction ->
                    val y = topPad + chartH * fraction
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (values.isEmpty()) return@Canvas

                val stepX = if (values.size > 1) w / (values.size - 1) else w
                val points = values.mapIndexed { idx, rawVal ->
                    val clamped = rawVal.coerceIn(0f, 100f)
                    val x = if (values.size > 1) idx * stepX else w / 2f
                    val y = topPad + chartH * (1f - clamped / 100f)
                    Offset(x, y)
                }

                val strokePath = Path()
                val fillPath = Path()

                points.forEachIndexed { idx, pt ->
                    if (idx == 0) {
                        strokePath.moveTo(pt.x, pt.y)
                        fillPath.moveTo(pt.x, topPad + chartH)
                        fillPath.lineTo(pt.x, pt.y)
                    } else {
                        val prev = points[idx - 1]
                        val cx = (prev.x + pt.x) / 2f
                        strokePath.cubicTo(cx, prev.y, cx, pt.y, pt.x, pt.y)
                        fillPath.cubicTo(cx, prev.y, cx, pt.y, pt.x, pt.y)
                    }
                }

                if (points.isNotEmpty()) {
                    fillPath.lineTo(points.last().x, topPad + chartH)
                    fillPath.close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(fillTopColor, fillBottomColor),
                        startY = topPad,
                        endY = topPad + chartH
                    )
                )

                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )

                points.forEachIndexed { idx, pt ->
                    val isHighlighted = idx == highlightIndex
                    if (isHighlighted) {
                        drawLine(
                            color = lineColor.copy(alpha = 0.25f),
                            start = Offset(pt.x, topPad),
                            end = Offset(pt.x, topPad + chartH),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                        )
                        drawCircle(color = surfaceColor, radius = 6.dp.toPx(), center = pt)
                        drawCircle(color = milestoneColor, radius = 4.dp.toPx(), center = pt)
                    } else if (values.size <= 14) {
                        drawCircle(color = surfaceColor, radius = 4.dp.toPx(), center = pt)
                        drawCircle(color = lineColor, radius = 2.6.dp.toPx(), center = pt)
                    } else if (values[idx] > 0f) {
                        drawCircle(color = lineColor, radius = 2.dp.toPx(), center = pt)
                    }
                }
            }
        }

        if (xLabels.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 34.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val labelIndices = when {
                    xLabels.size <= 12 -> xLabels.indices.toList()
                    else -> listOf(0, 4, 9, 14, 19, 24, xLabels.lastIndex)
                        .distinct()
                        .filter { it < xLabels.size }
                }
                labelIndices.forEach { idx ->
                    val isDay10 = xLabels[idx] == "10"
                    Text(
                        text = xLabels[idx],
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isDay10) FontWeight.Bold else FontWeight.Normal,
                        color = if (isDay10) milestoneColor else mutedText
                    )
                }
            }
        }
    }
}

/**
 * Daily App Screen Time (minutes) vs Daily Budget Bar Chart (100% offline Compose Canvas).
 */
@Composable
fun ScreenTimeBarChart(
    dailyMinutes: List<Int>,
    dailyGoalMinutes: Int,
    selectedDayIndex: Int = -1,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.secondary
    val overBudgetColor = MaterialTheme.colorScheme.error
    val emptyBarColor = MaterialTheme.colorScheme.surfaceVariant
    val goalLineColor = MaterialTheme.colorScheme.primary
    val mutedText = MaterialTheme.colorScheme.onSurfaceVariant
    val highlightColor = MaterialTheme.colorScheme.tertiary

    val maxVal = max(
        (dailyMinutes.maxOrNull() ?: 0),
        (dailyGoalMinutes * 1.25f).toInt().coerceAtLeast(60)
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .height(154.dp)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = AppUsageReader.formatDuration(maxVal),
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedText
                )
                Text(
                    text = AppUsageReader.formatDuration(dailyGoalMinutes),
                    style = MaterialTheme.typography.labelSmall,
                    color = goalLineColor
                )
                Text("0m", style = MaterialTheme.typography.labelSmall, color = mutedText)
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(154.dp)
            ) {
                val w = size.width
                val h = size.height
                val topPad = 8.dp.toPx()
                val bottomPad = 4.dp.toPx()
                val chartH = (h - topPad - bottomPad).coerceAtLeast(1f)
                val count = dailyMinutes.size.coerceAtLeast(1)
                val slotW = w / count
                val barW = (slotW * 0.64f).coerceAtLeast(3.dp.toPx())
                val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())

                dailyMinutes.forEachIndexed { idx, mins ->
                    val x = idx * slotW + (slotW - barW) / 2f
                    val ratio = (mins.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                    val barH = if (mins > 0) (chartH * ratio).coerceAtLeast(4.dp.toPx()) else 3.dp.toPx()
                    val y = topPad + chartH - barH

                    val color = when {
                        mins == 0 -> emptyBarColor
                        mins > dailyGoalMinutes -> overBudgetColor
                        idx == selectedDayIndex -> highlightColor
                        else -> barColor
                    }

                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, y),
                        size = Size(barW, barH),
                        cornerRadius = corner
                    )
                }

                val goalRatio = (dailyGoalMinutes.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val goalY = topPad + chartH * (1f - goalRatio)
                drawLine(
                    color = goalLineColor,
                    start = Offset(0f, goalY),
                    end = Offset(w, goalY),
                    strokeWidth = 1.6.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 42.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val days = dailyMinutes.size
            val ticks = listOf(1, 5, 10, 15, 20, 25, days).distinct().filter { it in 1..days }
            ticks.forEach { d ->
                Text(
                    text = "$d",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (d == 10) FontWeight.Bold else FontWeight.Normal,
                    color = if (d == 10) highlightColor else mutedText
                )
            }
        }
    }
}

/**
 * Animated 270° circular Screen Time gauge for the App Time Hero Card.
 */
@Composable
fun ScreenTimeArcGauge(
    usedMinutes: Int,
    goalMinutes: Int,
    modifier: Modifier = Modifier
) {
    val rawProgress = if (goalMinutes > 0) usedMinutes.toFloat() / goalMinutes.toFloat() else 0f
    val animatedSweep by animateFloatAsState(
        targetValue = (rawProgress.coerceIn(0f, 1f)) * 270f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 220f),
        label = "screen_time_arc_sweep"
    )
    val isOver = usedMinutes > goalMinutes && goalMinutes > 0
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeColor = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier.size(144.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = 13.dp.toPx()
            val inset = strokeW / 2f
            val arcSize = Size(size.width - strokeW, size.height - strokeW)
            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            if (animatedSweep > 0f) {
                drawArc(
                    color = activeColor,
                    startAngle = 135f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = AppUsageReader.formatDuration(usedMinutes),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "of ${AppUsageReader.formatDuration(goalMinutes)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
