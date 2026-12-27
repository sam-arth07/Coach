package com.example.coach.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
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
import com.example.coach.designsystem.theme.CoachTheme

/**
 * A full screen for something worth celebrating, with the face of the person it is about.
 *
 * @param content Below the title, for example what happens next.
 * @param actions At the bottom, the most useful one first.
 */
@Composable
fun CoachCelebrationScreen(
    title: String,
    photoRef: String?,
    name: String,
    actions: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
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
                        CoachProfileAvatar(photoRef = photoRef, name = name, size = 160.dp)
                        CoachSuccessTick(
                            description = "Done",
                            modifier = Modifier.align(Alignment.BottomEnd),
                            size = 48.dp
                        )
                    }
                    Text(
                        text = title,
                        modifier = Modifier.semantics { heading() },
                        style = CoachTheme.typography.displayLarge,
                        color = CoachTheme.colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    content()
                }
                actions()
            }
            CoachConfetti(modifier = Modifier.fillMaxSize())
        }
    }
}
