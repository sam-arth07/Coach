package com.example.coach.feature.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.coach.designsystem.components.*
import com.example.coach.designsystem.theme.CoachTheme
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text

/**
 * Pixel-perfect implementation of the Landing Screen.
 * Analysis:
 * - Layout: Vertical center-aligned content.
 * - Components: App Logo (Text for now), Title (Text), Subtitle (Text), Get Started (Filled Button).
 * - Spacing: Large gaps between sections, standard button height at bottom.
 */
@Composable
fun LandingScreen(
    state: LandingContract.State,
    onIntent: (LandingContract.Intent) -> Unit
) {
    CoachBaseScreen(
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(LandingContract.Intent.Refresh) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = CoachTheme.spacing.large),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Section: Logo and Slogan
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
                    modifier = Modifier.fillMaxWidth(0.7f).height(32.dp)
                ) {
                    Text(
                        text = state.title,
                        style = CoachTheme.typography.headlineMedium,
                        color = CoachTheme.colors.textPrimary
                    )
                }
                
                Spacer(modifier = Modifier.height(CoachTheme.spacing.small))

                CoachShimmerBox(
                    isLoading = state.isLoading,
                    modifier = Modifier.fillMaxWidth(0.5f).height(24.dp)
                ) {
                    Text(
                        text = state.subtitle,
                        style = CoachTheme.typography.bodyLarge,
                        color = CoachTheme.colors.textPrimary
                    )
                }
            }

            // Bottom Section: Action Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = CoachTheme.spacing.large)
            ) {
                CoachButton(
                    text = "Get Started",
                    onClick = { onIntent(LandingContract.Intent.GetStartedClicked) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isLoading,
                    variant = CoachButtonVariant.Filled
                )
            }
        }
    }
}
