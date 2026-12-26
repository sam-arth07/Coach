package com.example.coach.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.coach.designsystem.theme.CoachTheme

/**
 * A text input with an inline character counter below the field.
 *
 * Wraps [CoachTextField] and appends a right-aligned `"current / max"` counter.
 * Input is silently truncated to [maxLength] characters before the caller's
 * [onValueChange] is invoked, so the field value never exceeds the limit.
 * The counter text switches to [CoachColors.feedbackError] when the value reaches
 * [maxLength] to signal that no further characters are accepted.
 *
 * @param value Current field value.
 * @param onValueChange Callback invoked with the (potentially truncated) new value.
 * @param maxLength Maximum number of characters allowed.
 * @param modifier Modifier for the outer column.
 * @param placeholder Optional placeholder hint shown when the field is empty.
 * @param label Optional floating label above the field.
 * @param minLines Minimum visible row count. Values > 1 switch the field to multi-line.
 */
@Composable
fun CoachCounterTextField(
    value: String,
    onValueChange: (String) -> Unit,
    maxLength: Int,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    label: String? = null,
    minLines: Int = 1,
    enabled: Boolean = true
) {
    val colors = CoachTheme.colors
    val atLimit = value.length >= maxLength

    Column(modifier = modifier) {
        CoachTextField(
            value = value,
            onValueChange = { onValueChange(it.take(maxLength)) },
            modifier = Modifier.fillMaxWidth(),
            label = label,
            enabled = enabled,
            placeholder = placeholder,
            // minLines > 1 maps to singleLine = false; explicit minLines is not
            // forwarded because CoachTextField does not expose that parameter.
            singleLine = minLines == 1
        )
        Text(
            text = "${value.length}/$maxLength",
            style = CoachTheme.typography.labelSmall,
            color = if (atLimit) colors.feedbackError else colors.textSecondary,
            textAlign = TextAlign.End,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = CoachTheme.spacing.extraSmall,
                    end = CoachTheme.spacing.small
                )
        )
    }
}
