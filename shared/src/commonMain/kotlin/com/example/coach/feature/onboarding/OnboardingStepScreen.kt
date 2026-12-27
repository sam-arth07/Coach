package com.example.coach.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachConfetti
import com.example.coach.designsystem.components.CoachStepHeader
import com.example.coach.designsystem.theme.CoachTheme

/** The steps someone goes through to sign up, in order. */
enum class OnboardingStep(val title: String) {
    Role("Your role"),
    Phone("Your number"),
    Code("Your code"),
    Name("Your name"),
    Photo("Your photo")
}

/**
 * What every onboarding step shares: the progress on top, a heading, the step itself and its
 * buttons at the bottom.
 *
 * @param isDone Marks the step as finished and celebrates it.
 * @param onBack Leaves out the back arrow when null. Neither the arrow nor the system's back works
 * while [isLoading] or once [isDone].
 * @param actions The buttons, which stay in place while [content] scrolls.
 */
@Composable
internal fun OnboardingStepScreen(
    step: OnboardingStep,
    title: String,
    subtitle: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    isDone: Boolean = false,
    actions: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    // Leaving halfway would cancel what is running, and a finished step can't be undone.
    val canGoBack = !isLoading && !isDone
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = !canGoBack,
        onBackCompleted = {}
    )
    CoachBaseScreen(
        isLoading = isLoading,
        modifier = modifier,
        topBar = {
            CoachStepHeader(
                title = step.title,
                step = step.ordinal + 1,
                stepCount = OnboardingStep.entries.size,
                isDone = isDone,
                // The code screen shows its own bar fill up before it is left.
                isPreviousStepSeen = step == OnboardingStep.Name,
                onBack = onBack,
                isBackEnabled = canGoBack
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(padding)) {
                // Scrolls when the keyboard leaves too little room; the buttons stay put.
                Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Text(
                        text = title,
                        // Read out when it changes, for example to "Number verified".
                        modifier = Modifier.semantics {
                            heading()
                            liveRegion = LiveRegionMode.Polite
                        },
                        style = CoachTheme.typography.headlineMedium,
                        color = CoachTheme.colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(CoachTheme.spacing.small))
                    Text(
                        text = subtitle,
                        style = CoachTheme.typography.bodyLarge,
                        color = CoachTheme.colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(CoachTheme.spacing.extraLarge))
                    content()
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = CoachTheme.spacing.medium),
                    verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
                    content = actions
                )
            }
            if (isDone) CoachConfetti(modifier = Modifier.fillMaxSize())
        }
    }
}
