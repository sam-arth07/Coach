package com.example.coach.feature.coachhome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachConfetti
import com.example.coach.designsystem.components.CoachProfileAvatar
import com.example.coach.designsystem.components.CoachSuccessTick
import com.example.coach.designsystem.theme.CoachTheme

@Composable
fun CoachReadyScreen(
    state: CoachReadyContract.State,
    onIntent: (CoachReadyContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) { haptics.performHapticFeedback(HapticFeedbackType.Confirm) }

    CoachBaseScreen(modifier = modifier) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
            ) {
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium, Alignment.CenterVertically)
                ) {
                    Box {
                        CoachProfileAvatar(photoRef = state.photoRef, name = state.name, size = 160.dp)
                        CoachSuccessTick(
                            description = "Done",
                            modifier = Modifier.align(Alignment.BottomEnd),
                            size = 48.dp
                        )
                    }
                    Text(
                        text = "You're open for bookings!",
                        modifier = Modifier.semantics { heading() },
                        style = CoachTheme.typography.displayLarge,
                        color = CoachTheme.colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Coachees can find you and book a time. " +
                            "Do you teach people already? Send them your page, so they can book you here too.",
                        style = CoachTheme.typography.bodyLarge,
                        color = CoachTheme.colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
                CoachButton(
                    text = "Share my page",
                    onClick = { onIntent(CoachReadyContract.Intent.OnShareClicked) },
                    modifier = Modifier.fillMaxWidth(),
                    loading = state.isPreparingShare
                )
                CoachButton(
                    text = "Go to my home screen",
                    onClick = { onIntent(CoachReadyContract.Intent.OnDoneClicked) },
                    modifier = Modifier.fillMaxWidth(),
                    variant = CoachButtonVariant.Text
                )
            }
            CoachConfetti(modifier = Modifier.fillMaxSize())
        }
    }
}
