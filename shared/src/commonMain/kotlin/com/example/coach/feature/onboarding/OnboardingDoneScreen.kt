package com.example.coach.feature.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachConfetti
import com.example.coach.designsystem.components.CoachSuccessTick
import com.example.coach.designsystem.theme.CoachTheme

/** The end of onboarding: all steps done, and one button to the first useful thing in the app. */
@Composable
internal fun OnboardingDoneScreen(
    photo: ImageBitmap?,
    isCoach: Boolean,
    firstName: String,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) { haptics.performHapticFeedback(HapticFeedbackType.Confirm) }

    CoachBaseScreen(modifier = modifier) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    DonePhoto(photo)
                    Spacer(modifier = Modifier.height(CoachTheme.spacing.extraLarge))
                    Text(
                        text = if (firstName.isBlank()) "You're all set!" else "You're all set, $firstName!",
                        modifier = Modifier.semantics { heading() },
                        style = CoachTheme.typography.displayLarge,
                        color = CoachTheme.colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(CoachTheme.spacing.small))
                    Text(
                        text = if (isCoach) {
                            "Your number is verified and your photo is up. Tell learners what you teach, and they can find you."
                        } else {
                            "Your number is verified and your photo is up. Time to find someone great to learn from."
                        },
                        style = CoachTheme.typography.bodyLarge,
                        color = CoachTheme.colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
                CoachButton(
                    text = if (isCoach) "Set up my profile" else "Find your coach",
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            CoachConfetti(modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun DonePhoto(photo: ImageBitmap?, modifier: Modifier = Modifier) {
    if (photo == null) {
        CoachSuccessTick(description = "Done", modifier = modifier)
        return
    }
    Box(modifier = modifier) {
        Image(
            bitmap = photo,
            contentDescription = "Your photo",
            modifier = Modifier
                .size(176.dp)
                .border(6.dp, CoachTheme.colors.feedbackSuccess, CoachTheme.shapes.pill)
                .padding(12.dp)
                .clip(CoachTheme.shapes.pill),
            contentScale = ContentScale.Crop
        )
        CoachSuccessTick(description = "Done", modifier = Modifier.align(Alignment.BottomEnd), size = 48.dp)
    }
}
