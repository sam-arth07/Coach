package com.example.coach.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.feather.Check
import com.composables.icons.feather.Feather
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.theme.CoachTheme

/**
 * Pixel-perfect implementation of the Verification Success Screen.
 * Analysis:
 * - Header: Brand logo ("COACH") at the top.
 * - Center: Large circular success icon, bold "Verification Complete!" title, and body subtitle.
 * - Bottom: "Continue to Dashboard" button and DigiLocker verification footer.
 * - Spacing: Perfectly centered content group in the vertical space.
 */
@Composable
fun VerificationSuccessScreen(
    state: VerificationSuccessContract.State,
    onIntent: (VerificationSuccessContract.Intent) -> Unit
) {
    CoachBaseScreen(
        isLoading = state.isLoading,
        error = state.error
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = CoachTheme.spacing.large),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Section: Logo
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .padding(top = CoachTheme.spacing.extraLarge),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "COACH",
                    style = CoachTheme.typography.displayLarge,
                    color = CoachTheme.colors.textPrimary
                )
            }

            // Middle Section: Success Message (Vertically Centered in remaining space)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Large Success Icon
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(CoachTheme.colors.brandPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = rememberVectorPainter(Feather.Check),
                        contentDescription = "Success",
                        tint = CoachTheme.colors.surfacePrimary,
                        modifier = Modifier.size(40.dp)
                    )
                }

                Spacer(modifier = Modifier.height(CoachTheme.spacing.large))

                Text(
                    text = "Verification Complete!",
                    style = CoachTheme.typography.headlineMedium,
                    color = CoachTheme.colors.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(CoachTheme.spacing.small))

                Text(
                    text = "Welcome to COACH - you're all set.\nStart Learning or Coaching.",
                    style = CoachTheme.typography.bodyLarge,
                    color = CoachTheme.colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }

            // Bottom Section: Actions & Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = CoachTheme.spacing.large),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
            ) {
                CoachButton(
                    text = "Continue to Dashboard",
                    onClick = { onIntent(VerificationSuccessContract.Intent.OnContinueClick) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isLoading,
                    loading = state.isLoading,
                    variant = CoachButtonVariant.Filled
                )

                Text(
                    text = "Your information has been securely verified via DigiLocker.",
                    style = CoachTheme.typography.labelSmall,
                    color = CoachTheme.colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
