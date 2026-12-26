package com.example.coach.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.theme.CoachTheme

/** @param news What the dot on the icon means, like "Unread messages". Without it there is no dot. */
data class CoachBottomBarItem(
    val label: String,
    val icon: ImageVector,
    val isSelected: Boolean,
    val onClick: () -> Unit,
    val news: String? = null
)

/** The app's main places, at the bottom of the screen. */
@Composable
fun CoachBottomBar(items: List<CoachBottomBarItem>, modifier: Modifier = Modifier) {
    Column(modifier = modifier.background(CoachTheme.colors.surfacePrimary)) {
        CoachDivider(color = CoachTheme.colors.divider)
        Row(modifier = Modifier.fillMaxWidth().navigationBarsPadding().selectableGroup()) {
            items.forEach { BottomBarItem(it, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun BottomBarItem(item: CoachBottomBarItem, modifier: Modifier = Modifier) {
    val colors = CoachTheme.colors
    val tint by animateColorAsState(if (item.isSelected) colors.textPrimary else colors.textSecondary)
    val pill by animateColorAsState(if (item.isSelected) colors.divider else colors.surfacePrimary)
    Column(
        modifier = modifier
            .selectable(selected = item.isSelected, role = Role.Tab, onClick = item.onClick)
            .semantics { item.news?.let { stateDescription = it } }
            .padding(vertical = CoachTheme.spacing.small),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall)
    ) {
        Box {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .clip(CoachTheme.shapes.pill)
                    .background(pill)
                    .padding(horizontal = CoachTheme.spacing.medium, vertical = CoachTheme.spacing.extraSmall)
                    .size(22.dp)
            )
            if (item.news != null) {
                CoachBadge(modifier = Modifier.align(Alignment.TopEnd).padding(end = CoachTheme.spacing.small))
            }
        }
        Text(text = item.label, style = CoachTheme.typography.labelSmall, color = tint)
    }
}
