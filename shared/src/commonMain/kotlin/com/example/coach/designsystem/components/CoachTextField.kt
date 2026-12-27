package com.example.coach.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.theme.CoachTheme

enum class CoachTextFieldVariant {
    Standard,
    Outlined
}

/**
 * A robust, stateless text input for the Coach Design System.
 *
 * @param value Current value.
 * @param onValueChange Callback for changes.
 * @param modifier Modifier for the container.
 * @param label Optional label.
 * @param placeholder Optional placeholder.
 * @param isError Error state.
 * @param errorMessage Message to show on error.
 * @param enabled Enabled state.
 * @param variant Visual variant (Standard or Outlined).
 * @param leadingIcon Icon at the start.
 * @param trailingIcon Icon at the end.
 * @param isPassword Whether this is a password field.
 * @param keyboardOptions Keyboard configuration.
 * @param minLines How many lines it has room for when empty. It grows with longer text unless it is [singleLine].
 */
@Composable
fun CoachTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    isError: Boolean = false,
    errorMessage: String? = null,
    enabled: Boolean = true,
    variant: CoachTextFieldVariant = CoachTextFieldVariant.Outlined,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    isPassword: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    var passwordVisible by remember { mutableStateOf(false) }
    val colors = CoachTheme.colors
    val field = rememberField(value, onValueChange)

    val visualTransformation = if (isPassword && !passwordVisible) {
        PasswordVisualTransformation()
    } else {
        VisualTransformation.None
    }

    val actualTrailingIcon: @Composable (() -> Unit)? = if (isPassword) {
        {
            // Note: Since I don't have standard icons yet due to unresolved reference earlier,
            // I'll leave a slot for the user or implement a simple toggle if icons are available.
            // For now, using a simple Text as a placeholder if icons fail.
            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Text(
                    text = if (passwordVisible) "Hide" else "Show",
                    style = CoachTheme.typography.labelSmall,
                    color = colors.brandPrimary
                )
            }
        }
    } else {
        trailingIcon
    }

    Column(modifier = modifier) {
        when (variant) {
            CoachTextFieldVariant.Standard -> {
                TextField(
                    value = field.value,
                    onValueChange = field.onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = label?.let { { Text(text = it) } },
                    placeholder = placeholder?.let { { Text(text = it) } },
                    isError = isError,
                    enabled = enabled,
                    visualTransformation = visualTransformation,
                    keyboardOptions = keyboardOptions,
                    singleLine = singleLine, minLines = minLines,
                    leadingIcon = leadingIcon,
                    trailingIcon = actualTrailingIcon,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        errorContainerColor = Color.Transparent,
                        focusedIndicatorColor = colors.brandPrimary,
                        unfocusedIndicatorColor = colors.inputBorder,
                        errorIndicatorColor = colors.feedbackError,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        disabledTextColor = colors.textDisabled,
                        errorTextColor = colors.textPrimary,
                        focusedLabelColor = colors.brandPrimary,
                        unfocusedLabelColor = colors.textSecondary,
                        cursorColor = colors.brandPrimary
                    )
                )
            }
            CoachTextFieldVariant.Outlined -> {
                OutlinedTextField(
                    value = field.value,
                    onValueChange = field.onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = label?.let { { Text(text = it) } },
                    placeholder = placeholder?.let { { Text(text = it) } },
                    isError = isError,
                    enabled = enabled,
                    visualTransformation = visualTransformation,
                    keyboardOptions = keyboardOptions, singleLine = singleLine, minLines = minLines,
                    leadingIcon = leadingIcon,
                    trailingIcon = actualTrailingIcon,
                    shape = CoachTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.brandPrimary,
                        unfocusedBorderColor = colors.inputBorder,
                        errorBorderColor = colors.feedbackError,
                        focusedLabelColor = colors.brandPrimary,
                        unfocusedLabelColor = colors.textSecondary,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        disabledTextColor = colors.textDisabled,
                        errorTextColor = colors.textPrimary,
                        cursorColor = colors.brandPrimary
                    )
                )
            }
        }

        if (isError && errorMessage != null) {
            Text(
                text = errorMessage,
                color = colors.feedbackError,
                style = CoachTheme.typography.labelSmall,
                modifier = Modifier.padding(start = CoachTheme.spacing.medium, top = 4.dp)
            )
        }
    }
}

private class Field(val value: TextFieldValue, val onValueChange: (TextFieldValue) -> Unit)

/**
 * Keeps the cursor for a field whose text is a plain string, as Material does. On top
 * of that, text that a button puts into an empty field gets the cursor at its end.
 */
@Composable
private fun rememberField(value: String, onValueChange: (String) -> Unit): Field {
    var last by remember { mutableStateOf(TextFieldValue(value)) }
    val shown = when {
        last.text == value -> last
        last.text.isEmpty() -> TextFieldValue(value, selection = TextRange(value.length))
        else -> last.copy(text = value)
    }
    SideEffect { last = shown }
    return Field(shown) { changed ->
        val isNewText = changed.text != last.text
        last = changed
        if (isNewText) onValueChange(changed.text)
    }
}
