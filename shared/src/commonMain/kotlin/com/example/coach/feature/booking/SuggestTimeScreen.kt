package com.example.coach.feature.booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.Lucide
import com.example.coach.core.time.startLabel
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachEmptyState
import com.example.coach.designsystem.components.CoachInlineButton
import com.example.coach.designsystem.components.CoachStickyBottomBar
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme

/** @param name The learner it is for. */
@Composable
fun SuggestTimeScreen(
    name: String,
    state: SuggestTimeContract.State,
    onIntent: (SuggestTimeContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.isSending,
        onBackCompleted = { onIntent(SuggestTimeContract.Intent.OnBackClicked) }
    )

    CoachBaseScreen(
        modifier = modifier,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(SuggestTimeContract.Intent.OnRetryClicked) },
        topBar = {
            CoachTopBar(
                title = "Suggest a time",
                onBack = { onIntent(SuggestTimeContract.Intent.OnBackClicked) }.takeUnless { state.isSending }
            )
        }
    ) { padding ->
        val times = state.times
        if (times.freeTimes.isEmpty()) {
            // While loading, the indicator says enough.
            if (!state.isLoading) NothingToSuggest(state, onIntent)
            return@CoachBaseScreen
        }
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(padding),
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
            ) {
                // Above the long list of times, where it is seen.
                if (state.isOutsideHours) WhoCanBook(name, state, onIntent)
                FreeTimePicker(
                    choice = times,
                    onDayClick = { onIntent(SuggestTimeContract.Intent.OnDaySelected(it)) },
                    onTimeClick = { onIntent(SuggestTimeContract.Intent.OnTimeSelected(it)) }
                )
                if (!state.isOutsideHours) WhoCanBook(name, state, onIntent)
            }
            CoachStickyBottomBar {
                CoachButton(
                    text = times.selectedTime?.let { "Suggest ${it.startLabel(times.timeZone)}" } ?: "Pick a time",
                    onClick = { onIntent(SuggestTimeContract.Intent.OnSendClicked) },
                    enabled = state.canSend,
                    loading = state.isSending,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun NothingToSuggest(state: SuggestTimeContract.State, onIntent: (SuggestTimeContract.Intent) -> Unit) {
    val canGoOutside = state.hasHours && !state.isOutsideHours
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CoachEmptyState(
            icon = Lucide.CalendarClock,
            title = "No free times",
            message = "Your session hours have nothing free in the next two weeks.",
            actionLabel = if (canGoOutside) "Pick another time" else "Change session hours",
            onAction = {
                onIntent(
                    if (canGoOutside) SuggestTimeContract.Intent.OnOtherTimesClicked else SuggestTimeContract.Intent.OnHoursClicked
                )
            }
        )
        if (canGoOutside) {
            CoachButton(
                text = "Change session hours",
                onClick = { onIntent(SuggestTimeContract.Intent.OnHoursClicked) },
                variant = CoachButtonVariant.Text
            )
        }
    }
}

@Composable
private fun WhoCanBook(name: String, state: SuggestTimeContract.State, onIntent: (SuggestTimeContract.Intent) -> Unit) {
    val firstName = name.substringBefore(' ')
    val others = if (state.isOutsideHours) {
        "Nobody else can, and your session hours stay the same."
    } else {
        "Until then others can book it too."
    }
    Column {
        SecondaryText("${firstName.ifBlank { "They" }} can book it with one tap in the chat. $others")
        CoachInlineButton(
            text = if (state.isOutsideHours) "Back to your free times" else "Pick a time outside your hours",
            onClick = { onIntent(SuggestTimeContract.Intent.OnOtherTimesClicked) }
        )
    }
}
