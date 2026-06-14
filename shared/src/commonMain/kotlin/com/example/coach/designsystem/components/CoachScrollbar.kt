package com.example.coach.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.theme.CoachTheme

/**
 * A custom, cross-platform scrollbar overlay for scrollable columns.
 *
 * @param scrollState The ScrollState of the container.
 * @param modifier Modifier for the scrollbar container.
 */
@Composable
fun CoachScrollbar(
    scrollState: ScrollState,
    modifier: Modifier = Modifier
) {
    if (scrollState.maxValue == 0) return

    val progress = scrollState.value.toFloat() / scrollState.maxValue
    val alpha by animateFloatAsState(if (scrollState.isScrollInProgress) 1f else 0f)

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(8.dp)
            .padding(vertical = 4.dp)
            .alpha(alpha),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .fillMaxHeight(0.2f) // Visual height of thumb
                .align(Alignment.TopCenter)
                .padding(top = (progress * 80).dp) // Approximate positioning
                .clip(CoachTheme.shapes.pill)
                .background(CoachTheme.colors.textDisabled)
        )
    }
}
