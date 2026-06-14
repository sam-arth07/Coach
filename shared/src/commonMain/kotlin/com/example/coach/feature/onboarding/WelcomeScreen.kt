package com.example.coach.feature.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.components.*
import com.example.coach.designsystem.theme.CoachTheme

/**
 * Pixel-perfect implementation of the "Welcome to COACH" Onboarding Screen.
 * Analysis based on image_1.png:
 * - Layout: Vertical centered Column.
 * - Components: 
 *   - Logo: Top-centered "COACH" brand mark.
 *   - Text: Bold Title ("Welcome to COACH"), Body Subtitle.
 *   - Actions: Two primary filled buttons (Coach/Coachee), one outlined button (Guest).
 * - Spacing: Consistent large vertical gaps.
 */
@Composable
fun WelcomeScreen(
    state: WelcomeContract.State,
    onIntent: (WelcomeContract.Intent) -> Unit
) {
    CoachBaseScreen(
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(WelcomeContract.Intent.Refresh) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = CoachTheme.spacing.large),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Logo & Header Section
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Logo Section
                CoachShimmerBox(
                    isLoading = state.isLoading,
                    modifier = Modifier.size(160.dp)
                ) {
                    Box(
                        modifier = Modifier.size(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "COACH",
                            style = CoachTheme.typography.displayLarge,
                            color = CoachTheme.colors.textPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(CoachTheme.spacing.extraLarge))

                CoachShimmerBox(
                    isLoading = state.isLoading,
                    modifier = Modifier.fillMaxWidth(0.7f).height(28.dp)
                ) {
                    Text(
                        text = state.title,
                        style = CoachTheme.typography.titleLarge,
                        color = CoachTheme.colors.textPrimary
                    )
                }

                Spacer(modifier = Modifier.height(CoachTheme.spacing.small))

                CoachShimmerBox(
                    isLoading = state.isLoading,
                    modifier = Modifier.fillMaxWidth(0.5f).height(20.dp)
                ) {
                    Text(
                        text = state.subtitle,
                        style = CoachTheme.typography.bodyLarge,
                        color = CoachTheme.colors.textSecondary
                    )
                }
            }

            // Button Action Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = CoachTheme.spacing.large),
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
            ) {
                CoachButton(
                    text = "Register as Coach",
                    onClick = { onIntent(WelcomeContract.Intent.OnCoachClicked) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isLoading,
                    variant = CoachButtonVariant.Filled
                )

                CoachButton(
                    text = "Register as Coachee",
                    onClick = { onIntent(WelcomeContract.Intent.OnCoacheeClicked) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isLoading,
                    variant = CoachButtonVariant.Filled
                )

                CoachButton(
                    text = "Continue as Guest",
                    onClick = { onIntent(WelcomeContract.Intent.OnGuestClicked) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isLoading,
                    variant = CoachButtonVariant.Outlined
                )
            }
        }
    }
}
