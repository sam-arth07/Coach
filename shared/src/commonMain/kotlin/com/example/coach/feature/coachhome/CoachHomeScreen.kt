package com.example.coach.feature.coachhome

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Circle
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Wrench
import com.example.coach.BuildInfo
import com.example.coach.core.model.ChecklistItem
import com.example.coach.core.model.CoachProfile
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.components.CoachCircularProgress
import com.example.coach.designsystem.components.CoachDivider
import com.example.coach.designsystem.theme.CoachTheme

@Composable
fun CoachHomeScreen(
    state: CoachHomeContract.State,
    onIntent: (CoachHomeContract.Intent) -> Unit
) {
    CoachBaseScreen(
        isLoading = state.isLoading
    ) { padding ->
        val profile = state.profile ?: return@CoachBaseScreen
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
        ) {
            Header(onGalleryClick = { onIntent(CoachHomeContract.Intent.OnGalleryClicked) })

            if (profile.isComplete) {
                ProfileCompleteBadge()
            } else {
                CompletionCard(profile = profile, onIntent = onIntent)
            }

            UpcomingSessionsCard()

            StatsRow()
        }
    }
}

@Composable
private fun Header(onGalleryClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Your coaching hub",
                style = CoachTheme.typography.titleLarge,
                color = CoachTheme.colors.textPrimary
            )
            Text(
                text = "Grow your presence, reach more coachees",
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary
            )
        }
        if (BuildInfo.isDebug) {
            IconButton(onClick = onGalleryClick) {
                Icon(
                    imageVector = Lucide.Wrench,
                    contentDescription = "Component gallery",
                    tint = CoachTheme.colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun CompletionCard(
    profile: CoachProfile,
    onIntent: (CoachHomeContract.Intent) -> Unit
) {
    CoachCard(modifier = Modifier.fillMaxWidth(), variant = CoachCardVariant.Elevated) {
        Column(modifier = Modifier.padding(CoachTheme.spacing.medium)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    CoachCircularProgress(
                        progress = profile.completionPercent / 100f,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = "${profile.completionPercent}%",
                        style = CoachTheme.typography.labelMedium,
                        color = CoachTheme.colors.textPrimary
                    )
                }
                Spacer(Modifier.width(CoachTheme.spacing.medium))
                Column {
                    Text(
                        text = "Complete your profile",
                        style = CoachTheme.typography.titleMedium,
                        color = CoachTheme.colors.textPrimary
                    )
                    Text(
                        text = "Complete profiles reach far more coachees",
                        style = CoachTheme.typography.bodyMedium,
                        color = CoachTheme.colors.textSecondary
                    )
                }
            }

            Spacer(Modifier.height(CoachTheme.spacing.medium))
            CoachDivider()
            Spacer(Modifier.height(CoachTheme.spacing.small))

            profile.checklist().forEach { item ->
                ChecklistRow(
                    item = item,
                    onClick = if (item.section != null && !item.done) {
                        { onIntent(CoachHomeContract.Intent.OnChecklistItemClicked(item.section)) }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun ChecklistRow(
    item: ChecklistItem,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(vertical = CoachTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (item.done) Lucide.CircleCheck else Lucide.Circle,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = if (item.done) CoachTheme.colors.feedbackSuccess else CoachTheme.colors.textSecondary
        )
        Spacer(Modifier.width(CoachTheme.spacing.medium))
        Text(
            text = item.label,
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (onClick != null) {
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = CoachTheme.colors.textSecondary
            )
        }
    }
}

@Composable
private fun ProfileCompleteBadge() {
    CoachCard(modifier = Modifier.fillMaxWidth(), variant = CoachCardVariant.Filled) {
        Row(
            modifier = Modifier.padding(CoachTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Lucide.CircleCheck,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = CoachTheme.colors.feedbackSuccess
            )
            Spacer(Modifier.width(CoachTheme.spacing.medium))
            Text(
                text = "Profile complete — you're visible to coachees",
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textPrimary
            )
        }
    }
}

@Composable
private fun UpcomingSessionsCard() {
    Column {
        Text(
            text = "Upcoming sessions",
            style = CoachTheme.typography.titleMedium,
            color = CoachTheme.colors.textPrimary
        )
        Spacer(Modifier.height(CoachTheme.spacing.small))
        CoachCard(modifier = Modifier.fillMaxWidth(), variant = CoachCardVariant.Filled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(CoachTheme.spacing.large),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Lucide.CalendarClock,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = CoachTheme.colors.textSecondary
                )
                Spacer(Modifier.height(CoachTheme.spacing.small))
                Text(
                    text = "No sessions yet",
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun StatsRow() {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Your stats",
                style = CoachTheme.typography.titleMedium,
                color = CoachTheme.colors.textPrimary
            )
            Spacer(Modifier.width(CoachTheme.spacing.small))
            Text(
                text = "Demo data",
                style = CoachTheme.typography.labelSmall,
                color = CoachTheme.colors.textSecondary
            )
        }
        Spacer(Modifier.height(CoachTheme.spacing.small))
        Row(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
            StatCard(label = "Profile views", value = "0", modifier = Modifier.weight(1f))
            StatCard(label = "Requests", value = "0", modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    CoachCard(modifier = modifier, variant = CoachCardVariant.Filled) {
        Column(modifier = Modifier.padding(CoachTheme.spacing.medium)) {
            Text(
                text = value,
                style = CoachTheme.typography.titleLarge,
                color = CoachTheme.colors.textPrimary
            )
            Text(
                text = label,
                style = CoachTheme.typography.labelSmall,
                color = CoachTheme.colors.textSecondary
            )
        }
    }
}
