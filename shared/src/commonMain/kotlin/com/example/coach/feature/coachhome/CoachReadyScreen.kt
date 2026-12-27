package com.example.coach.feature.coachhome

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCelebrationScreen
import com.example.coach.designsystem.theme.CoachTheme

@Composable
fun CoachReadyScreen(
    state: CoachReadyContract.State,
    onIntent: (CoachReadyContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    CoachCelebrationScreen(
        title = "You're open for bookings!",
        photoRef = state.photoRef,
        name = state.name,
        modifier = modifier,
        actions = {
            CoachButton(
                text = "Share my page",
                onClick = { onIntent(CoachReadyContract.Intent.OnShareClicked) },
                modifier = Modifier.fillMaxWidth(),
                loading = state.isPreparingShare
            )
            CoachButton(
                text = "Done",
                onClick = { onIntent(CoachReadyContract.Intent.OnDoneClicked) },
                modifier = Modifier.fillMaxWidth(),
                variant = CoachButtonVariant.Text
            )
        }
    ) {
        Text(
            text = "Coachees can find you and book a time. " +
                "Do you teach people already? Send them your page, so they can book you here too.",
            style = CoachTheme.typography.bodyLarge,
            color = CoachTheme.colors.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}
