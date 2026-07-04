package com.example.coach.feature.coacheehome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.BadgeCheck
import com.composables.icons.lucide.IndianRupee
import com.composables.icons.lucide.Lucide
import com.example.coach.core.model.Coach
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachDivider
import com.example.coach.designsystem.theme.CoachTheme

@Composable
fun CoachDetailScreen(
    state: CoachDetailContract.State,
    onIntent: (CoachDetailContract.Intent) -> Unit
) {
    CoachBaseScreen(
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(CoachDetailContract.Intent.Refresh) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CoachTheme.spacing.small, vertical = CoachTheme.spacing.small),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onIntent(CoachDetailContract.Intent.OnBackClicked) }) {
                    Icon(
                        imageVector = Lucide.ArrowLeft,
                        contentDescription = "Back",
                        tint = CoachTheme.colors.textPrimary
                    )
                }
            }
        }
    ) { padding ->
        val coach = state.coach ?: return@CoachBaseScreen
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                InitialsAvatar(name = coach.name, size = 88.dp)
                Spacer(Modifier.height(CoachTheme.spacing.medium))
                Text(
                    text = coach.name,
                    style = CoachTheme.typography.titleLarge,
                    color = CoachTheme.colors.textPrimary
                )
                coach.subcategory?.let {
                    Text(
                        text = it,
                        style = CoachTheme.typography.bodyMedium,
                        color = CoachTheme.colors.textSecondary
                    )
                }

                Spacer(Modifier.height(CoachTheme.spacing.medium))

                Row(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
                    state.categoryNames.forEach { name -> CategoryChip(name) }
                }

                Spacer(Modifier.height(CoachTheme.spacing.large))

                InfoRow(
                    icon = Lucide.BadgeCheck,
                    label = "Experience",
                    value = "${coach.experienceYears} years"
                )
                CoachDivider(modifier = Modifier.padding(vertical = CoachTheme.spacing.small))
                InfoRow(
                    icon = Lucide.IndianRupee,
                    label = "Price",
                    value = "₹${coach.pricePerSession} per session"
                )
                CoachDivider(modifier = Modifier.padding(vertical = CoachTheme.spacing.small))
                InfoRow(
                    icon = deliveryModeIcon(coach.deliveryMode),
                    label = "Sessions",
                    value = deliveryModeLabel(coach.deliveryMode)
                )

                Spacer(Modifier.height(CoachTheme.spacing.large))

                AboutSection(coach = coach)

                Spacer(Modifier.height(CoachTheme.spacing.large))
            }

            CoachButton(
                text = "Request session",
                onClick = { onIntent(CoachDetailContract.Intent.OnRequestSessionClicked) },
                loading = state.isRequesting,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CategoryChip(name: String) {
    Text(
        text = name,
        style = CoachTheme.typography.labelSmall,
        color = CoachTheme.colors.brandPrimary,
        modifier = Modifier
            .clip(CoachTheme.shapes.medium)
            .background(CoachTheme.colors.brandPrimary.copy(alpha = 0.12f))
            .padding(horizontal = CoachTheme.spacing.medium, vertical = CoachTheme.spacing.extraSmall)
    )
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = CoachTheme.colors.brandPrimary
        )
        Spacer(Modifier.width(CoachTheme.spacing.medium))
        Text(
            text = label,
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textSecondary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textPrimary
        )
    }
}

@Composable
private fun AboutSection(coach: Coach) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "About",
            style = CoachTheme.typography.titleMedium,
            color = CoachTheme.colors.textPrimary
        )
        Spacer(Modifier.height(CoachTheme.spacing.small))
        Text(
            text = coach.bio,
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textSecondary
        )
    }
}
