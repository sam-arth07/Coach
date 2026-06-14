package com.example.coach.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.theme.CoachTheme

enum class SeparatorOrientation {
    Horizontal,
    Vertical
}

/**
 * A dividing line strictly using theme spacing and divider colors.
 *
 * @param modifier Modifier for the separator.
 * @param orientation Horizontal or Vertical.
 * @param thickness Width or Height of the line.
 */
@Composable
fun CoachSeparator(
    modifier: Modifier = Modifier,
    orientation: SeparatorOrientation = SeparatorOrientation.Horizontal,
    thickness: Dp = 1.dp
) {
    val layoutModifier = when (orientation) {
        SeparatorOrientation.Horizontal -> Modifier.fillMaxWidth().height(thickness)
        SeparatorOrientation.Vertical -> Modifier.fillMaxHeight().width(thickness)
    }

    Box(
        modifier = modifier
            .then(layoutModifier)
            .background(CoachTheme.colors.divider)
    )
}
