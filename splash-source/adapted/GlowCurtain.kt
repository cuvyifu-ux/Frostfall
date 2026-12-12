package com.frostfall.snow.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
private fun GlowCurtain() {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(60)
        started = true
    }
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(2000, easing = FastOutSlowInEasing),
        label = "glowCurtain",
    )
    Canvas(Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height * 0.36f)
        val maxRadius = maxOf(size.width, size.height) * 1.08f
        val radius = maxRadius * progress
        if (radius > 2f) {
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(0xFF070912),
                    0.45f to Color(0xFF252A52).copy(alpha = 0.34f),
                    0.72f to Color(0xFF6676D8).copy(alpha = 0.48f),
                    0.88f to Color(0xFFDCE4FF).copy(alpha = 0.60f),
                    1f to Color.Transparent,
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    0.70f to Color.Transparent,
                    0.86f to Color(0xFF8FA6FF).copy(alpha = 0.10f),
                    0.94f to Color.White.copy(alpha = 0.72f),
                    1f to Color.Transparent,
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = radius * 0.985f,
                center = center,
                style = Stroke(width = 8.dp.toPx()),
            )
            drawCircle(
                color = Color(0xFFB9C8FF).copy(alpha = 0.28f),
                radius = radius * 0.94f,
                center = center,
                style = Stroke(width = 30.dp.toPx()),
            )
        }
    }
}
