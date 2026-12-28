package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import kotlin.math.PI
import kotlin.math.sin

private data class EmberParticle(
    val xFraction: Float,
    val startY: Float,
    val speed: Float,
    val radiusDp: Float,
    val driftAmplitude: Float,
    val phase: Float,
    val color: Color,
    val maxAlpha: Float
)

@Composable
internal fun AnimatedFireEmbersBackground(
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val transition = rememberInfiniteTransition(label = "fire_embers")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ember_progress"
    )
    val glowPulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ember_glow_pulse"
    )

    val particles = remember {
        val colors = listOf(SolarGold, SolarAmber, Color(0xFFFF7A1A), CrimsonFire)
        List(38) { idx ->
            val seed = idx + 1
            val x = ((seed * 37) % 100) / 100f
            val y = ((seed * 53) % 100) / 100f
            val speed = 0.65f + ((seed * 19) % 10) * 0.11f
            val radius = 1.1f + ((seed * 13) % 6) * 0.45f
            val drift = 8f + ((seed * 23) % 14)
            val phase = (seed * 0.77f) % (2f * PI.toFloat())
            val color = colors[idx % colors.size]
            val alpha = 0.42f + ((seed * 17) % 5) * 0.11f
            EmberParticle(x, y, speed, radius, drift, phase, color, alpha)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = ObsidianBg)

        // Warm upper halo behind the floating Fire8 flame-sword logo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    SolarAmber.copy(alpha = 0.24f * intensity),
                    Color(0xFF5A2600).copy(alpha = 0.14f * intensity),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.5f, size.height * 0.24f),
                radius = size.maxDimension * 0.44f * glowPulse
            )
        )

        // Soft bottom fiery horizon glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFF6D00).copy(alpha = 0.16f * intensity),
                    CrimsonFire.copy(alpha = 0.08f * intensity),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.5f, size.height * 1.02f),
                radius = size.maxDimension * 0.56f
            )
        )

        // Rising golden and amber sparks
        particles.forEach { p ->
            val travel = (p.startY - progress * p.speed).mod(1f)
            val py = travel * size.height
            val sway = sin((progress * 2f * PI.toFloat() * p.speed) + p.phase) * p.driftAmplitude.dp.toPx()
            val px = (p.xFraction * size.width + sway).coerceIn(0f, size.width)
            val edgeFade = when {
                travel < 0.14f -> travel / 0.14f
                travel > 0.88f -> (1f - travel) / 0.12f
                else -> 1f
            }
            val alpha = (p.maxAlpha * edgeFade * intensity).coerceIn(0f, 1f)
            val r = p.radiusDp.dp.toPx()

            // Outer soft spark glow
            drawCircle(
                color = p.color.copy(alpha = alpha * 0.35f),
                radius = r * 2.8f,
                center = Offset(px, py)
            )
            // Bright ember core
            drawCircle(
                color = Color(0xFFFFF0C2).copy(alpha = alpha * 0.92f),
                radius = r,
                center = Offset(px, py)
            )
        }
    }
}

@Composable
internal fun FloatingFire8Logo(
    size: Dp = 148.dp
) {
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Soft fiery radial halo behind the floating emblem (no circular border ring)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SolarGold.copy(alpha = 0.34f),
                        SolarAmber.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    radius = this.size.minDimension * 0.52f
                )
            )
        }

        // Radial feather mask melts the emblem's dark background seamlessly into obsidian
        Image(
            painter = painterResource(id = R.drawable.app_icon_emblem_1797481281645),
            contentDescription = "Fire8 Logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(size * 0.92f)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White,
                                0.56f to Color.White,
                                0.80f to Color.White.copy(alpha = 0.45f),
                                1.0f to Color.Transparent
                            ),
                            center = center,
                            radius = this.size.minDimension * 0.50f
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
        )
    }
}

@Composable
internal fun GoogleGMark(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val strokeW = this.size.minDimension * 0.22f
        val pad = strokeW / 2f
        val arcSize = Size(this.size.width - strokeW, this.size.height - strokeW)
        val topLeft = Offset(pad, pad)

        // Blue
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -15f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        // Green
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 40f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        // Yellow
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 150f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        // Red
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 220f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        // Crossbar
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(this.size.width * 0.50f, this.size.height * 0.50f),
            end = Offset(this.size.width * 0.92f, this.size.height * 0.50f),
            strokeWidth = strokeW * 0.92f,
            cap = StrokeCap.Butt
        )
    }
}
