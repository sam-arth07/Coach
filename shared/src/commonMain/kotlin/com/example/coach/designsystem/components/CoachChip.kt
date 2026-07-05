package com.example.coach.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.theme.CoachTheme

/**
 * A pill-shaped filter chip for horizontal filter rows and service pickers.
 *
 * Selected state uses the brand-primary container with on-primary text.
 * Unselected state uses a surface background with an [inputBorder] stroke.
 *
 * @param label Text displayed inside the chip.
 * @param selected Whether this chip is active.
 * @param onClick Callback invoked on tap.
 * @param modifier Modifier for the chip container.
 * @param leadingIcon Optional icon drawn before the [label].
 */
@Composable
fun CoachFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val colors = CoachTheme.colors

    Surface(
        modifier = modifier
            .clip(CoachTheme.shapes.pill)
            .clickable(onClick = onClick),
        shape = CoachTheme.shapes.pill,
        color = if (selected) colors.brandPrimary else colors.surfacePrimary,
        contentColor = if (selected) colors.textOnPrimary else colors.textPrimary,
        border = if (selected) null else BorderStroke(1.dp, colors.inputBorder),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = CoachTheme.spacing.medium,
                vertical = CoachTheme.spacing.small
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (selected) colors.textOnPrimary else colors.iconPrimary
                )
                Spacer(Modifier.width(CoachTheme.spacing.extraSmall))
            }
            Text(
                text = label,
                style = CoachTheme.typography.labelMedium
            )
        }
    }
}
