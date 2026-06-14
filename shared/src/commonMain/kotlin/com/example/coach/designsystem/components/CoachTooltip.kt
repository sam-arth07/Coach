package com.example.coach.designsystem.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.coach.designsystem.theme.CoachTheme

/**
 * A hover or long-press tooltip box for additional context.
 *
 * @param text The tooltip text.
 * @param modifier Modifier for the container.
 * @param content The composable that triggers the tooltip.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachTooltip(
    text: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            PlainTooltip(
                containerColor = CoachTheme.colors.brandPrimary,
                contentColor = CoachTheme.colors.textOnPrimary,
                shape = CoachTheme.shapes.small
            ) {
                Text(text = text, style = CoachTheme.typography.labelSmall)
            }
        },
        state = rememberTooltipState(),
        modifier = modifier
    ) {
        content()
    }
}
