package com.example.coach.designsystem.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.example.coach.designsystem.theme.CoachTheme

@Composable
fun CoachCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .selectable(
                selected = checked,
                onClick = { onCheckedChange(!checked) },
                role = Role.Checkbox,
                enabled = enabled
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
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

@Composable
fun CoachRadioButton(
    selected: Boolean,
    onClick: () -> Unit,
    label: String? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
                enabled = enabled
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            enabled = enabled,
            colors = RadioButtonDefaults.colors(
                selectedColor = CoachTheme.colors.brandPrimary,
                unselectedColor = CoachTheme.colors.inputBorder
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

@Composable
fun CoachSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = CoachTheme.colors.surfacePrimary,
            checkedTrackColor = CoachTheme.colors.brandPrimary,
            // White on gray in light mode; a dark thumb would vanish on the dark track.
            uncheckedThumbColor = with(CoachTheme.colors) { if (isLight) surfacePrimary else textSecondary },
            uncheckedTrackColor = CoachTheme.colors.inputBorder
        )
    )
}
