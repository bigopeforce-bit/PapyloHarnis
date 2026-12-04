package com.androidharness.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BootScreen(appName: String, modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "boot")
    val pulse by infinite.animateFloat(
        initialValue = 0.92f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    val glow by infinite.animateFloat(
        initialValue = 0.25f, targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow",
    )
    val sweep by infinite.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "sweep",
    )
    val dots by infinite.animateFloat(
        initialValue = 0f, targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "dots",
    )
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val bg = MaterialTheme.colorScheme.surface

    Box(
        modifier = modifier.fillMaxSize().background(
            Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.18f), bg, bg),
                radius = 900f,
            )
        ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(160.dp)) {
                Canvas(Modifier.size(160.dp).graphicsLayer { rotationZ = sweep }) {
                    drawArc(
                        brush = Brush.sweepGradient(listOf(Color.Transparent, primary, tertiary, Color.Transparent)),
                        startAngle = 0f, sweepAngle = 300f, useCenter = false,
                        style = Stroke(width = 8f, cap = StrokeCap.Round),
                    )
                }
                Canvas(Modifier.size(126.dp).graphicsLayer { rotationZ = -sweep * 0.7f }) {
                    drawArc(
                        color = primary.copy(alpha = 0.25f),
                        startAngle = 40f, sweepAngle = 220f, useCenter = false,
                        style = Stroke(width = 4f, cap = StrokeCap.Round),
                    )
                }
                Canvas(Modifier.size(92.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }) {
                    drawCircle(
                        brush = Brush.radialGradient(listOf(primary.copy(alpha = glow), primary.copy(alpha = 0.08f))),
                        radius = size.minDimension / 2f,
                    )
                    drawCircle(color = primary, radius = size.minDimension / 2f, style = Stroke(width = 3f))
                    drawCircle(color = tertiary.copy(alpha = 0.9f), radius = 10f, center = Offset(size.width / 2f, size.height / 2f))
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = appName,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(10.dp))
            val dotCount = dots.toInt().coerceIn(0, 3)
            Text(
                text = "Booting" + ".".repeat(dotCount),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
