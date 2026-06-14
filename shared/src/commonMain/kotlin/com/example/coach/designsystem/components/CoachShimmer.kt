package com.example.coach.designsystem.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import com.example.coach.designsystem.theme.CoachTheme

/**
 * Step 1: Core Infrastructure
 * Custom shimmer effect for loading placeholders.
 */
fun Modifier.coachShimmer(): Modifier = composed {
    val shimmerColors = listOf(
        CoachTheme.colors.surfaceSecondary,
        CoachTheme.colors.surfaceSecondary.copy(alpha = 0.5f),
        CoachTheme.colors.surfaceSecondary,
    )

    val transition = rememberInfiniteTransition()
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = buildTween(1000, 0, LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    val brush = Brush.linearGradient(
        colors = shimmerColors,
        start = Offset.Zero,
        end = Offset(x = translateAnim, y = translateAnim)
    )

    this.background(brush)
}

// Helper to avoid material dependency in shimmer
private fun buildTween(duration: Int, delay: Int, easing: Easing) = 
    tween<Float>(durationMillis = duration, delayMillis = delay, easing = easing)
