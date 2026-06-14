package com.example.coach.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.coach.designsystem.theme.CoachTheme

/**
 * Step 1: Core Infrastructure
 * Base screen wrapper for the Coach project.
 * Handles Global Theme, backgrounds, safe areas, and generic loading/error states.
 * 
 * @param isLoading Global loading state. If true, shows a centered indicator ONLY if [showShimmer] is false.
 * @param showShimmer If true, the individual screen components will handle their own shimmers.
 */
@Composable
fun CoachBaseScreen(
    isLoading: Boolean = false,
    showShimmer: Boolean = false,
    error: String? = null,
    onRetry: () -> Unit = {},
    topBar: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit
) {
    CoachTheme {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(CoachTheme.colors.backgroundMain)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                topBar()
                Box(modifier = Modifier.fillMaxSize()) {
                    content(PaddingValues(CoachTheme.spacing.medium))

                    // Only show global loading if we are NOT showing skeleton shimmers
                    if (isLoading && !showShimmer) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(CoachTheme.colors.backgroundMain.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CoachCircularProgress()
                        }
                    }

                    if (error != null) {
                        CoachErrorScreen(
                            message = error,
                            onRetry = onRetry
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CoachErrorScreen(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CoachTheme.colors.backgroundMain)
            .padding(CoachTheme.spacing.large),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Something went wrong",
            style = CoachTheme.typography.titleLarge,
            color = CoachTheme.colors.textPrimary
        )
        Spacer(modifier = Modifier.height(CoachTheme.spacing.small))
        Text(
            text = message,
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textSecondary
        )
        Spacer(modifier = Modifier.height(CoachTheme.spacing.large))
        CoachButton(
            text = "Retry",
            onClick = onRetry,
            variant = CoachButtonVariant.Filled
        )
    }
}
