package com.example.coach.feature.onboarding

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.theme.CoachTheme

/** First frame of every launch: the logo, then either a real screen or a retry. */
@Composable
fun SplashScreen(
    state: SplashContract.State,
    onIntent: (SplashContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    CoachBaseScreen(
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(SplashContract.Intent.OnRetryClicked) },
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "COACH",
                style = CoachTheme.typography.displayLarge,
                color = CoachTheme.colors.textPrimary
            )
        }
    }
}
