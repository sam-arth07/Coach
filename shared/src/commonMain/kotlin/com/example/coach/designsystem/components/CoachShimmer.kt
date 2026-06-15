package com.example.coach.designsystem.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import com.example.coach.designsystem.theme.CoachTheme

/**
 * Step 1: Core Infrastructure
 * A component that wraps content and hides it behind a shimmer block when [isLoading] is true.
 * This ensures the user doesn't see the actual content while the skeleton is active.
 * 
 * @param isLoading Whether to show the shimmer or the content.
 * @param modifier Modifier for the shimmer box.
 * @param shape Shape of the shimmer block (e.g., CircleShape for avatars).
 * @param content The actual content to show when NOT loading.
 */
object CoachShimmerBox {
    @Composable
    operator fun invoke(
        isLoading: Boolean,
        modifier: Modifier = Modifier,
        shape: androidx.compose.ui.graphics.Shape = CoachTheme.shapes.medium,
        content: @Composable () -> Unit
    ) {
        if (isLoading) {
            Box(
                modifier = modifier
                    .clip(shape)
                    .coachShimmer()
            )
        } else {
            content()
        }
    }
}

/**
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
