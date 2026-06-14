package com.example.coach.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.example.coach.designsystem.theme.CoachTheme

/**
 * A layout container managing a list of custom RadioButton components.
 * Handles single-selection state across the group.
 *
 * @param options List of data items to select from.
 * @param selectedOption The currently selected item.
 * @param onOptionSelected Callback when an item is selected.
 * @param modifier Modifier for the Column container.
 * @param optionToString Transformation from item to display text.
 */
@Composable
fun <T> CoachRadioGroup(
    options: List<T>,
    selectedOption: T?,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    optionToString: (T) -> String = { it.toString() }
) {
    Column(modifier = modifier.selectableGroup()) {
        options.forEach { option ->
            val isSelected = option == selectedOption
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = isSelected,
                        onClick = { onOptionSelected(option) },
                        role = Role.RadioButton
                    )
                    .padding(CoachTheme.spacing.small),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = null, // Handled by selectable on parent
                    colors = RadioButtonDefaults.colors(
                        selectedColor = CoachTheme.colors.brandPrimary,
                        unselectedColor = CoachTheme.colors.inputBorder
                    )
                )
                Spacer(Modifier.width(CoachTheme.spacing.medium))
                Text(
                    text = optionToString(option),
                    style = CoachTheme.typography.bodyLarge,
                    color = CoachTheme.colors.textPrimary
                )
            }
        }
    }
}
