package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val startXFraction: Float,
    val startYFraction: Float,
    val driftX: Float,
    val speedY: Float,
    val sizeDp: Float,
    val color: Color,
    val initialRotation: Float,
    val spinDegrees: Float,
    val swayFrequency: Float,
    val swayAmplitude: Float,
    val isCircle: Boolean
)

/**
 * Lightweight, non-blocking Jetpack Compose confetti burst rendered over celebratory cards.
 * Uses DrawScope size dynamically so it scales cleanly across phones, foldables, and tablets.
 */
@Composable
fun CelebrationConfettiOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier,
    particleCount: Int = 56
) {
    if (triggerKey <= 0) return

    val progress = remember(triggerKey) { Animatable(0f) }
    val particles = remember(triggerKey, particleCount) {
        val palette = listOf(
            Color(0xFFF5B700), // ATU Gold
            Color(0xFFFFE082), // Warm Gold Highlight
            Color(0xFF2979FF), // ATU Electric Blue
            Color(0xFF22C55E), // Success Emerald
            Color(0xFFFFFFFF), // Crisp White
            Color(0xFFFF7043)  // Celebratory Coral
        )
        val rng = Random(triggerKey * 9973 + 42)
        List(particleCount) { idx ->
            val angle = rng.nextDouble(-PI * 0.85, -PI * 0.15)
            val burstStrength = rng.nextFloat() * 0.35f + 0.15f
            ConfettiParticle(
                startXFraction = 0.5f + (rng.nextFloat() - 0.5f) * 0.55f,
                startYFraction = rng.nextFloat() * 0.18f,
                driftX = (cos(angle) * burstStrength).toFloat(),
                speedY = 0.72f + rng.nextFloat() * 0.58f + (sin(angle) * -0.18f).toFloat(),
                sizeDp = 5f + rng.nextFloat() * 6f,
                color = palette[idx % palette.size],
                initialRotation = rng.nextFloat() * 360f,
                spinDegrees = (rng.nextFloat() - 0.5f) * 540f,
                swayFrequency = 2f + rng.nextFloat() * 3f,
                swayAmplitude = 10f + rng.nextFloat() * 18f,
                isCircle = idx % 4 == 0
            )
        }
    }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 3_200, easing = LinearOutSlowInEasing)
        )
    }

    val t = progress.value
    if (t >= 1f) return
    val alpha = if (t < 0.72f) 1f else ((1f - t) / 0.28f).coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        particles.forEach { p ->
            val sway = sin(t * p.swayFrequency * PI).toFloat() * p.swayAmplitude
            val px = (p.startXFraction + p.driftX * t) * w + sway
            val py = (p.startYFraction + p.speedY * t * t * 1.15f + p.speedY * t * 0.35f) * h
            val pxSize = p.sizeDp.dp.toPx()
            val c = p.color.copy(alpha = alpha)

            if (p.isCircle) {
                drawCircle(
                    color = c,
                    radius = pxSize * 0.5f,
                    center = Offset(px, py)
                )
            } else {
                rotate(
                    degrees = p.initialRotation + p.spinDegrees * t,
                    pivot = Offset(px, py)
                ) {
                    drawRoundRect(
                        color = c,
                        topLeft = Offset(px - pxSize * 0.65f, py - pxSize * 0.35f),
                        size = Size(pxSize * 1.3f, pxSize * 0.7f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
            }
        }
    }
}
