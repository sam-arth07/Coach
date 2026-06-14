package com.example.coach.designsystem.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import com.example.coach.designsystem.theme.CoachTheme

/**
 * A checkbox supporting Checked, Unchecked, and Indeterminate states.
 * Uses Step 3A requirements for advanced selection.
 *
 * @param state The current ToggleableState.
 * @param onClick Callback when the state changes.
 * @param label Optional label text.
 * @param modifier Modifier for the container.
 * @param enabled Whether the component is active.
 */
@Composable
fun CoachTriStateCheckbox(
    state: ToggleableState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .triStateToggleable(
                state = state,
                onClick = onClick,
                enabled = enabled
            )
            .padding(CoachTheme.spacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TriStateCheckbox(
            state = state,
            onClick = null, // Handled by triStateToggleable on parent
            enabled = enabled,
            colors = CheckboxDefaults.colors(
                checkedColor = CoachTheme.colors.brandPrimary,
                uncheckedColor = CoachTheme.colors.inputBorder,
                checkmarkColor = CoachTheme.colors.textOnPrimary
            )
        )
        if (label != null) {
            Spacer(Modifier.width(CoachTheme.spacing.small))
            Text(
                text = label,
                style = CoachTheme.typography.bodyMedium,
                color = if (enabled) CoachTheme.colors.textPrimary else CoachTheme.colors.textDisabled
            )
        }
    }
}
