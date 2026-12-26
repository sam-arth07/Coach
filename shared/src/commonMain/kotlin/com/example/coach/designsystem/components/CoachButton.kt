package com.example.coach.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.theme.CoachTheme

enum class CoachButtonVariant {
    Filled,
    Outlined,
    Text
}

/**
 * A highly configurable, stateless button component for the Coach Design System.
 *
 * @param text The text to display on the button.
 * @param onClick Callback when clicked.
 * @param modifier Modifier for the button.
 * @param enabled Whether the button is enabled.
 * @param loading Whether to show a loading indicator.
 * @param variant Visual variant of the button.
 * @param shape Shape of the button (defaults to Theme.shapes.medium).
 * @param textStyle Style for the button text.
 * @param contentPadding Padding inside the button.
 * @param interactionSource Interaction source for custom ripple handling.
 */
@Composable
fun CoachButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    variant: CoachButtonVariant = CoachButtonVariant.Filled,
    shape: Shape = CoachTheme.shapes.medium,
    textStyle: TextStyle = CoachTheme.typography.labelMedium,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val colors = CoachTheme.colors

    val content = @Composable {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = when (variant) {
                        CoachButtonVariant.Filled -> colors.textOnPrimary
                        else -> colors.brandPrimary
                    }
                )
                Spacer(Modifier.width(CoachTheme.spacing.small))
            }
            Text(
                text = text,
                style = textStyle,
                color = if (!enabled) colors.textDisabled else Color.Unspecified
            )
        }
    }

    when (variant) {
        CoachButtonVariant.Filled -> {
            Button(
                onClick = onClick,
                modifier = modifier.height(48.dp),
                enabled = enabled && !loading,
                shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.brandPrimary,
                    contentColor = colors.textOnPrimary,
                    disabledContainerColor = colors.surfaceSecondary,
                    disabledContentColor = colors.textDisabled
                ),
                contentPadding = contentPadding,
                interactionSource = interactionSource,
                content = { content() }
            )
        }
        CoachButtonVariant.Outlined -> {
            OutlinedButton(
                onClick = onClick,
                modifier = modifier.height(48.dp),
                enabled = enabled && !loading,
                shape = shape,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = colors.brandPrimary,
                    disabledContentColor = colors.textDisabled
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (enabled) colors.brandPrimary else colors.textDisabled
                ),
                contentPadding = contentPadding,
                interactionSource = interactionSource,
                content = { content() }
            )
        }
        CoachButtonVariant.Text -> {
            TextButton(
                onClick = onClick,
                modifier = modifier.height(48.dp),
                enabled = enabled && !loading,
                shape = shape,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = colors.brandPrimary,
                    disabledContentColor = colors.textDisabled
                ),
                contentPadding = contentPadding,
                interactionSource = interactionSource,
                content = { content() }
            )
        }
    }
}

/** A text button that follows text, with its label starting where the text does. */
@Composable
fun CoachInlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val inset = CoachTheme.spacing.small
    CoachButton(
        text = text,
        onClick = onClick,
        modifier = modifier.offset(x = -inset),
        variant = CoachButtonVariant.Text,
        contentPadding = PaddingValues(horizontal = inset)
    )
}
