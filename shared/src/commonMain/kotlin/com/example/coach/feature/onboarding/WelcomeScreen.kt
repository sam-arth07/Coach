package com.example.coach.feature.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Trophy
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachSignOutAction
import com.example.coach.designsystem.theme.CoachTheme

/**
 * The first step: picking a role. Tapping a card is enough, there is no button to confirm it.
 *
 * @param onBack Null where there is nothing to go back to.
 */
@Composable
fun WelcomeScreen(
    state: WelcomeContract.State,
    onIntent: (WelcomeContract.Intent) -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    OnboardingStepScreen(
        step = OnboardingStep.Role,
        title = state.title,
        subtitle = state.subtitle,
        onBack = onBack,
        modifier = modifier,
        isLoading = state.isLoading,
        actions = {
            if (state.isSignedIn) {
                CoachSignOutAction(
                    isConfirming = state.isSignOutDialogOpen,
                    isSigningOut = state.isSigningOut,
                    onClick = { onIntent(WelcomeContract.Intent.OnSignOutClicked) },
                    onConfirm = { onIntent(WelcomeContract.Intent.OnSignOutConfirmed) },
                    onDismiss = { onIntent(WelcomeContract.Intent.OnSignOutDismissed) }
                )
            } else {
                CoachButton(
                    text = "Just look around first",
                    onClick = { onIntent(WelcomeContract.Intent.OnGuestClicked) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isLoading,
                    variant = CoachButtonVariant.Text
                )
            }
        }
    ) {
        RoleCard(
            icon = Lucide.Search,
            title = "I want to learn",
            description = "Find a coach, chat and book sessions.",
            onClick = { onIntent(WelcomeContract.Intent.OnCoacheeClicked) },
            enabled = !state.isLoading
        )
        Spacer(modifier = Modifier.height(CoachTheme.spacing.medium))
        RoleCard(
            icon = Lucide.Trophy,
            title = "I'm a coach",
            description = "Get found by learners and fill your calendar.",
            onClick = { onIntent(WelcomeContract.Intent.OnCoachClicked) },
            enabled = !state.isLoading
        )
    }
}

@Composable
private fun RoleCard(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        shape = CoachTheme.shapes.extraLarge,
        color = CoachTheme.colors.surfacePrimary,
        border = BorderStroke(1.dp, CoachTheme.colors.inputBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = CoachTheme.spacing.medium, vertical = CoachTheme.spacing.large),
            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(CoachTheme.colors.surfaceSecondary, CoachTheme.shapes.pill),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = CoachTheme.colors.iconPrimary)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall)
            ) {
                Text(
                    text = title,
                    style = CoachTheme.typography.titleMedium,
                    color = CoachTheme.colors.textPrimary
                )
                Text(
                    text = description,
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
            }
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = null,
                tint = CoachTheme.colors.textDisabled
            )
        }
    }
}
