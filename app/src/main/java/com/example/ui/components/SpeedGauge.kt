package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalSkColors
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun SpeedGauge(
    speedMbps: Double,
    maxMbps: Double = 100.0,
    phaseLabel: String,
    modifier: Modifier = Modifier
) {
    val skColors = LocalSkColors.current
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val primary = MaterialTheme.colorScheme.primary
    val emerald = skColors.wifi
    val amber = skColors.mobile

    val normalized = (speedMbps / maxMbps).coerceIn(0.0, 1.0).toFloat()
    val animatedFraction by animateFloatAsState(
        targetValue = normalized,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.78f),
        label = "gauge_sweep"
    )

    Box(
        modifier = modifier.aspectRatio(1.2f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            val strokeWidth = size.minDimension * 0.085f
            val diameter = min(size.width, size.height) - strokeWidth
            val topLeft = Offset(
                (size.width - diameter) / 2f,
                (size.height - diameter) / 2f + diameter * 0.06f
            )
            val arcSize = Size(diameter, diameter)
            val startAngle = 140f
            val sweepTotal = 260f

            // Background track
            drawArc(
                color = trackColor,
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Active gradient arc
            if (animatedFraction > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to primary,
                        0.45f to emerald,
                        0.85f to amber,
                        1.0f to primary
                    ),
                    startAngle = startAngle,
                    sweepAngle = sweepTotal * animatedFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            // Tick marks
            val center = Offset(topLeft.x + diameter / 2f, topLeft.y + diameter / 2f)
            val tickRadiusOuter = diameter / 2f - strokeWidth * 0.9f
            val tickRadiusInner = tickRadiusOuter - 12f
            for (i in 0..10) {
                val angleDeg = startAngle + (sweepTotal / 10f) * i
                val rad = Math.toRadians(angleDeg.toDouble())
                val start = Offset(
                    center.x + (tickRadiusInner * cos(rad)).toFloat(),
                    center.y + (tickRadiusInner * sin(rad)).toFloat()
                )
                val end = Offset(
                    center.x + (tickRadiusOuter * cos(rad)).toFloat(),
                    center.y + (tickRadiusOuter * sin(rad)).toFloat()
                )
                drawLine(
                    color = if (i / 10f <= animatedFraction) primary else Color.Gray.copy(alpha = 0.35f),
                    start = start,
                    end = end,
                    strokeWidth = if (i % 5 == 0) 4f else 2f,
                    cap = StrokeCap.Round
                )
            }

            // Glowing indicator dot on arc tip
            val tipDeg = startAngle + sweepTotal * animatedFraction
            val tipRad = Math.toRadians(tipDeg.toDouble())
            val tipCenter = Offset(
                center.x + ((diameter / 2f) * cos(tipRad)).toFloat(),
                center.y + ((diameter / 2f) * sin(tipRad)).toFloat()
            )
            drawCircle(color = primary.copy(alpha = 0.35f), radius = strokeWidth * 0.85f, center = tipCenter)
            drawCircle(color = Color.White, radius = strokeWidth * 0.36f, center = tipCenter)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 18.dp)
        ) {
            Text(
                text = String.format(Locale.US, "%.1f", speedMbps),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Mbps",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = phaseLabel.ifBlank { "Ready" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CircularPlanGauge(
    progress: Float,
    usedText: String,
    remainingText: String,
    isWarning: Boolean,
    modifier: Modifier = Modifier
) {
    val skColors = LocalSkColors.current
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val activeColor = when {
        progress >= 0.95f -> skColors.blocked
        isWarning -> skColors.mobile
        else -> MaterialTheme.colorScheme.primary
    }
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "plan_gauge"
    )

    Box(modifier = modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val stroke = size.minDimension * 0.1f
            val d = size.minDimension - stroke
            val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = tl,
                size = Size(d, d),
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            if (animated > 0.005f) {
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = tl,
                    size = Size(d, d),
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${(progress * 100f).toInt().coerceIn(0, 100)}%",
                style = MaterialTheme.typography.displaySmall,
                color = activeColor,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = usedText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "$remainingText left",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
