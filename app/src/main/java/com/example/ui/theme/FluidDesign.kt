package com.example.ui.theme

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Tactile spring-physics press effect inspired by Linear & Stripe interfaces.
 * Compresses smoothly to [pressedScale] on touch-down and rebounds with zero lag.
 */
fun Modifier.fluidClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fluidPressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(),
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Draws a subtle top-edge radial ambient glow + crisp 2.5dp top accent bar inside a card,
 * giving both "White Professional" (Architect Slate) and "Obsidian Glass" (Dark) cards
 * crisp visual hierarchy without washing out light surfaces.
 */
fun Modifier.ambientTopGlow(
    color: Color,
    alpha: Float = 0.12f
): Modifier = this.drawBehind {
    val radius = size.width * 0.78f
    if (radius > 0f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = alpha * 0.75f), Color.Transparent),
                center = Offset(size.width * 0.85f, 0f),
                radius = radius
            ),
            radius = radius,
            center = Offset(size.width * 0.85f, 0f)
        )
        // Crisp top-edge gradient accent line (Stripe / Linear style)
        val strokeHeight = 2.5.dp.toPx()
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    color.copy(alpha = 0.65f),
                    color.copy(alpha = 0.20f),
                    Color.Transparent
                )
            ),
            topLeft = Offset(0f, 0f),
            size = Size(size.width, strokeHeight)
        )
    }
}

/**
 * Dual-layer pulsing status indicator dot for active protection shields.
 */
@Composable
fun LivePulseDot(
    color: Color,
    isActive: Boolean,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    if (!isActive) {
        Box(
            modifier = modifier
                .size(size)
                .background(color.copy(alpha = 0.45f), CircleShape)
        )
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "livePulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 2.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size * 2.2f)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .scale(pulseScale)
                .background(color.copy(alpha = pulseAlpha), CircleShape)
        )
        Box(
            modifier = Modifier
                .size(size)
                .background(color, CircleShape)
        )
    }
}
