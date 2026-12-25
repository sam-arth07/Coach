package com.example.coach.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.coach.designsystem.theme.CoachTheme

object CoachBaseScreen {
    @Composable
    operator fun invoke(
        isLoading: Boolean = false,
        showShimmer: Boolean = false,
        error: String? = null,
        onRetry: () -> Unit = {},
        /** Shown under "Retry", for what must stay possible while [error] covers [content]. */
        errorActions: @Composable ColumnScope.() -> Unit = {},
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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        // The app draws edge to edge, so nothing else moves
                        // buttons at the bottom out from under the keyboard.
                        .imePadding()
                ) {
                    topBar()
                    Box(modifier = Modifier.fillMaxSize()) {
                        content(PaddingValues(CoachTheme.spacing.medium))

                        // Only show global loading if we are NOT showing skeleton shimmers
                        if (isLoading && !showShimmer) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(CoachTheme.colors.backgroundMain.copy(alpha = 0.5f))
                                    // Consume all touches so the content underneath is
                                    // not interactable while the loader is showing.
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {}
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                CoachCircularProgress()
                            }
                        }

                        if (error != null) {
                            CoachErrorScreen(
                                message = error,
                                onRetry = onRetry,
                                actions = errorActions
                            )
                        }
                    }
                }

                // Centralized Snackbar Hosting (top of the screen)
                CoachSnackbar(
                    hostState = CoachSnackbarManager.hostState,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = CoachTheme.spacing.medium)
                )
            }
        }
    }
}

@Composable
fun CoachErrorScreen(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable ColumnScope.() -> Unit = {}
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
        actions()
    }
}
