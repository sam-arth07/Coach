package com.example.coach.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.theme.CoachTheme

/**
 * A centered empty-state layout with an icon, title, message, and an optional action.
 *
 * Use inside a [Box] or [Column] whenever a list or content area has no data to display.
 * Pass `Modifier.fillMaxSize()` so the content is vertically centered in the viewport —
 * without it the column wraps its content and sits at the top, which looks broken.
 * When [actionLabel] is provided alongside [onAction], a [CoachButton] is rendered below
 * the message.
 *
 * @param icon Icon drawn above the title; conveys the context of the empty state.
 * @param title Primary heading.
 * @param message Supporting body copy explaining the state or the next step.
 * @param modifier Modifier for the outer column.
 * @param actionLabel Optional label for a call-to-action button.
 * @param onAction Callback invoked when the action button is tapped.
 */
@Composable
fun CoachEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = CoachTheme.colors
    val spacing = CoachTheme.spacing

    Column(
        modifier = modifier.padding(spacing.large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textDisabled,
            modifier = Modifier.size(64.dp)
        )
        Spacer(Modifier.height(spacing.medium))
        Text(
            text = title,
            style = CoachTheme.typography.titleMedium,
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(spacing.small))
        Text(
            text = message,
            style = CoachTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(spacing.large))
            CoachButton(
                text = actionLabel,
                onClick = onAction
            )
        }
    }
}
