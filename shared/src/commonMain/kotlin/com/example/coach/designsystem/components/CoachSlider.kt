package com.example.coach.designsystem.components

import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.coach.designsystem.theme.CoachTheme

/**
 * A custom styled slider for numeric range selection.
 *
 * @param value Current value (0f to 1f).
 * @param onValueChange Callback when sliding.
 * @param modifier Modifier for the slider.
 * @param enabled Whether the slider is active.
 * @param valueRange Range of values.
 */
@Composable
fun CoachSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange,
        colors = SliderDefaults.colors(
            thumbColor = CoachTheme.colors.brandPrimary,
            activeTrackColor = CoachTheme.colors.brandPrimary,
            inactiveTrackColor = CoachTheme.colors.surfaceSecondary,
            disabledThumbColor = CoachTheme.colors.textDisabled,
            disabledActiveTrackColor = CoachTheme.colors.textDisabled
        )
    )
}
