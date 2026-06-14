package com.example.coach.designsystem.components

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import com.example.coach.designsystem.theme.CoachTheme

/**
 * Circular progress indicator handling both determinate and indeterminate states.
 *
 * @param progress Current progress (0f to 1f), or null for indeterminate.
 * @param modifier Modifier for the indicator.
 */
@Composable
fun CoachCircularProgress(
    progress: Float? = null,
    modifier: Modifier = Modifier
) {
    if (progress != null) {
        CircularProgressIndicator(
            progress = { progress },
            modifier = modifier,
            color = CoachTheme.colors.brandPrimary,
            trackColor = CoachTheme.colors.surfaceSecondary,
            strokeCap = StrokeCap.Round
        )
    } else {
        CircularProgressIndicator(
            modifier = modifier,
            color = CoachTheme.colors.brandPrimary,
            strokeCap = StrokeCap.Round
        )
    }
}

/**
 * Linear progress indicator handling both determinate and indeterminate states.
 *
 * @param progress Current progress (0f to 1f), or null for indeterminate.
 * @param modifier Modifier for the indicator.
 */
@Composable
fun CoachLinearProgress(
    progress: Float? = null,
    modifier: Modifier = Modifier
) {
    if (progress != null) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = modifier,
            color = CoachTheme.colors.brandPrimary,
            trackColor = CoachTheme.colors.surfaceSecondary,
            strokeCap = StrokeCap.Round
        )
    } else {
        LinearProgressIndicator(
            modifier = modifier,
            color = CoachTheme.colors.brandPrimary,
            trackColor = CoachTheme.colors.surfaceSecondary,
            strokeCap = StrokeCap.Round
        )
    }
}
