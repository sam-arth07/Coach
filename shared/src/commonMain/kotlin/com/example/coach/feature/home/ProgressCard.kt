package com.example.coach.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Flame
import com.composables.icons.lucide.Lucide
import com.example.coach.core.model.Progress
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.theme.CoachTheme

/** What someone achieved so far, and what comes next. Only for those who had a session. */
@Composable
internal fun ProgressCard(
    progress: Progress,
    isCoachView: Boolean,
    modifier: Modifier = Modifier,
    nudge: String? = null
) {
    CoachCard(modifier = modifier.fillMaxWidth(), variant = CoachCardVariant.Outlined) {
        Column(
            modifier = Modifier.padding(CoachTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = progress.sessionsLabel,
                    style = CoachTheme.typography.titleMedium,
                    color = CoachTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                progress.weeksLabel()?.let { WeeksInARow(it) }
            }
            progress.milestone?.let { MilestoneBar(progress.sessions.toFloat() / it) }
            progress.milestoneLabel()?.let {
                Text(text = it, style = CoachTheme.typography.bodyMedium, color = CoachTheme.colors.textPrimary)
            }
            Text(
                text = progress.detailsLabel(isCoachView),
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary
            )
            nudge?.let {
                Text(text = it, style = CoachTheme.typography.bodyMedium, color = CoachTheme.colors.textPrimary)
            }
        }
    }
}

@Composable
private fun WeeksInARow(label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall)
    ) {
        Icon(
            imageVector = Lucide.Flame,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = CoachTheme.colors.feedbackWarning
        )
        Text(text = label, style = CoachTheme.typography.labelMedium, color = CoachTheme.colors.textPrimary)
    }
}

@Composable
private fun MilestoneBar(done: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CoachTheme.shapes.pill)
            .background(CoachTheme.colors.divider)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(done)
                .fillMaxHeight()
                .clip(CoachTheme.shapes.pill)
                .background(CoachTheme.colors.feedbackSuccess)
        )
    }
}
