package com.example.coach.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import com.example.coach.designsystem.theme.CoachTheme

data class CoachAction(
    val label: String,
    val icon: ImageVector,
    val isDestructive: Boolean = false,
    val onClick: () -> Unit
)

/** Everything else that can be done on a page, below its one or two main buttons. */
@Composable
fun CoachActionList(
    actions: List<CoachAction>,
    modifier: Modifier = Modifier
) {
    if (actions.isEmpty()) return
    CoachCard(modifier = modifier.fillMaxWidth(), variant = CoachCardVariant.Outlined) {
        Column {
            actions.forEachIndexed { index, action ->
                if (index > 0) CoachSeparator(modifier = Modifier.padding(horizontal = CoachTheme.spacing.medium))
                ActionRow(action)
            }
        }
    }
}

@Composable
private fun ActionRow(action: CoachAction) {
    val color = if (action.isDestructive) CoachTheme.colors.feedbackError else CoachTheme.colors.textPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = action.onClick)
            .padding(CoachTheme.spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
    ) {
        Icon(imageVector = action.icon, contentDescription = null, tint = color)
        Text(text = action.label, style = CoachTheme.typography.bodyLarge, color = color)
    }
}
