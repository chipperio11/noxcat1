package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FelineAmber
import com.example.ui.theme.HuntingEmerald

/**
 * Custom minimalist black cat silhouette emblem with glowing slit-pupil
 * emerald & amber hunting eyes peering out of the dark.
 */
@Composable
fun BlackCatEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    isDarkSurface: Boolean = true,
    animateEyes: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "cat_eye_glow")
    val glowAlpha by if (animateEyes) {
        infiniteTransition.animateFloat(
            initialValue = 0.72f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "eye_pulse"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0.95f) }
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "NoxCat black cat emblem" }
    ) {
        val w = this.size.width
        val h = this.size.height

        // Subtle rim glow on light/dark so silhouette stays razor sharp
        val silhouettePath = Path().apply {
            // Left ear outer
            moveTo(w * 0.16f, h * 0.10f)
            // Left ear inner ridge to crown
            lineTo(w * 0.36f, h * 0.27f)
            quadraticTo(w * 0.50f, h * 0.23f, w * 0.64f, h * 0.27f)
            // Right ear outer
            lineTo(w * 0.84f, h * 0.10f)
            // Right temple & cheek
            lineTo(w * 0.83f, h * 0.44f)
            lineTo(w * 0.90f, h * 0.59f)
            // Chin curve
            quadraticTo(w * 0.68f, h * 0.86f, w * 0.50f, h * 0.88f)
            quadraticTo(w * 0.32f, h * 0.86f, w * 0.10f, h * 0.59f)
            // Left cheek & temple
            lineTo(w * 0.17f, h * 0.44f)
            close()
        }

        // Ambient hunting-eye aura behind silhouette
        if (isDarkSurface) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        HuntingEmerald.copy(alpha = 0.22f * glowAlpha),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.35f, h * 0.53f),
                    radius = w * 0.28f
                ),
                center = Offset(w * 0.35f, h * 0.53f),
                radius = w * 0.28f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FelineAmber.copy(alpha = 0.22f * glowAlpha),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.65f, h * 0.53f),
                    radius = w * 0.28f
                ),
                center = Offset(w * 0.65f, h * 0.53f),
                radius = w * 0.28f
            )
        }

        // Black cat head silhouette
        drawPath(
            path = silhouettePath,
            color = Color(0xFF0A0B0F)
        )

        // Subtle rim highlight so black cat reads cleanly in dark obsidian too
        drawPath(
            path = silhouettePath,
            color = if (isDarkSurface) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.20f),
            style = Stroke(width = w * 0.022f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Left Eye (Glowing Hunting Emerald almond)
        val leftEye = Path().apply {
            moveTo(w * 0.25f, h * 0.48f)
            quadraticTo(w * 0.36f, h * 0.44f, w * 0.43f, h * 0.55f)
            quadraticTo(w * 0.33f, h * 0.61f, w * 0.25f, h * 0.48f)
            close()
        }
        drawPath(
            path = leftEye,
            brush = Brush.linearGradient(
                colors = listOf(
                    HuntingEmerald.copy(alpha = glowAlpha),
                    Color(0xFF6EE7B7).copy(alpha = glowAlpha)
                ),
                start = Offset(w * 0.25f, h * 0.46f),
                end = Offset(w * 0.43f, h * 0.58f)
            )
        )

        // Right Eye (Glowing Feline Amber almond)
        val rightEye = Path().apply {
            moveTo(w * 0.75f, h * 0.48f)
            quadraticTo(w * 0.64f, h * 0.44f, w * 0.57f, h * 0.55f)
            quadraticTo(w * 0.67f, h * 0.61f, w * 0.75f, h * 0.48f)
            close()
        }
        drawPath(
            path = rightEye,
            brush = Brush.linearGradient(
                colors = listOf(
                    FelineAmber.copy(alpha = glowAlpha),
                    Color(0xFFFDE047).copy(alpha = glowAlpha)
                ),
                start = Offset(w * 0.75f, h * 0.46f),
                end = Offset(w * 0.57f, h * 0.58f)
            )
        )

        // Vertical Slit Pupils
        val leftPupil = Path().apply {
            moveTo(w * 0.34f, h * 0.47f)
            quadraticTo(w * 0.365f, h * 0.525f, w * 0.34f, h * 0.575f)
            quadraticTo(w * 0.315f, h * 0.525f, w * 0.34f, h * 0.47f)
            close()
        }
        drawPath(path = leftPupil, color = Color(0xFF050608))

        val rightPupil = Path().apply {
            moveTo(w * 0.66f, h * 0.47f)
            quadraticTo(w * 0.685f, h * 0.525f, w * 0.66f, h * 0.575f)
            quadraticTo(w * 0.635f, h * 0.525f, w * 0.66f, h * 0.47f)
            close()
        }
        drawPath(path = rightPupil, color = Color(0xFF050608))
    }
}
