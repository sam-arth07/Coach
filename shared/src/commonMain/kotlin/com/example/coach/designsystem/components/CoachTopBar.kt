package com.example.coach.designsystem.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Lucide
import com.example.coach.designsystem.theme.CoachTheme

/**
 * The title of a screen, with a back arrow.
 *
 * @param onBack Null on a tab, which has nothing to go back to.
 * @param actions What else the screen offers, at the other end.
 */
@Composable
fun CoachTopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isBackEnabled: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(CoachTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack == null) {
            Spacer(Modifier.width(CoachTheme.spacing.small))
        } else {
            IconButton(onClick = onBack, enabled = isBackEnabled) {
                Icon(
                    imageVector = Lucide.ArrowLeft,
                    contentDescription = "Back",
                    tint = CoachTheme.colors.run { if (isBackEnabled) textPrimary else textDisabled }
                )
            }
        }
        Text(
            text = title,
            style = CoachTheme.typography.titleLarge,
            color = CoachTheme.colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        actions()
    }
}
