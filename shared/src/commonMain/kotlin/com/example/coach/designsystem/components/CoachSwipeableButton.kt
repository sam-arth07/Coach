package com.example.coach.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.composables.icons.fontawesome.FontAwesome
import com.composables.icons.fontawesome.regular.Hospital
import com.example.coach.designsystem.theme.CoachTheme
import kotlin.math.roundToInt

/**
 * A specialized button where the user must swipe a thumb from left to right to confirm.
 * Uses Step 3A requirements for high-stakes actions.
 *
 * @param text The text to display in the background.
 * @param onSwipeComplete Callback when the thumb reaches the end.
 * @param modifier Modifier for the button.
 * @param enabled Whether the component is active.
 */
@Composable
fun CoachSwipeableButton(
    text: String,
    onSwipeComplete: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val density = LocalDensity.current
    val buttonHeight = 56.dp
    val thumbSize = 48.dp
    val padding = 4.dp
    
    // Total width minus thumb and padding
    var maxWidthPx by remember { mutableStateOf(0f) }
    var offsetX by remember { mutableStateOf(0f) }
    
    val dragState = rememberDraggableState { delta ->
        if (enabled) {
            offsetX = (offsetX + delta).coerceIn(0f, maxWidthPx)
        }
    }

    LaunchedEffect(offsetX) {
        if (maxWidthPx > 0 && offsetX >= maxWidthPx * 0.95f) {
            onSwipeComplete()
            offsetX = 0f // Reset after completion or handle animation
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(buttonHeight)
            .clip(CoachTheme.shapes.pill)
            .background(if (enabled) CoachTheme.colors.brandPrimary else CoachTheme.colors.surfaceSecondary)
            .padding(padding)
            .onGloballyPositioned { coordinates ->
                maxWidthPx = (coordinates.size.width - with(density) { thumbSize.toPx() }).toFloat()
            },
        contentAlignment = Alignment.CenterStart
    ) {
        // Background Text
        Text(
            text = text,
            color = if (enabled) CoachTheme.colors.textOnPrimary.copy(alpha = 0.5f) else CoachTheme.colors.textDisabled,
            style = CoachTheme.typography.labelMedium,
            modifier = Modifier.align(Alignment.Center)
        )

        // Thumb
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), 0) }
                .size(thumbSize)
                .clip(CircleShape)
                .background(if (enabled) CoachTheme.colors.surfacePrimary else CoachTheme.colors.surfaceSecondary)
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStopped = {
                        if (offsetX < maxWidthPx * 0.95f) {
                            offsetX = 0f
                        }
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = rememberVectorPainter(FontAwesome.Regular.Hospital),
                contentDescription = null,
                tint = if (enabled) CoachTheme.colors.brandPrimary else CoachTheme.colors.textDisabled,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
