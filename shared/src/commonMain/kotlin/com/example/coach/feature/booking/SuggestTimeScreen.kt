package com.example.coach.feature.booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.Lucide
import com.example.coach.core.time.startLabel
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachEmptyState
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
            if (!state.isLoading) {
                CoachEmptyState(
                    modifier = Modifier.fillMaxSize(),
                    icon = Lucide.CalendarClock,
                    title = "No free times",
                    message = "Your session hours have nothing free in the next two weeks.",
                    actionLabel = "Change session hours",
                    onAction = { onIntent(SuggestTimeContract.Intent.OnHoursClicked) }
                )
            }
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
                FreeTimePicker(
                    choice = times,
                    onDayClick = { onIntent(SuggestTimeContract.Intent.OnDaySelected(it)) },
                    onTimeClick = { onIntent(SuggestTimeContract.Intent.OnTimeSelected(it)) }
                )
                SecondaryText(
                    "${name.substringBefore(' ').ifBlank { "They" }} can book it with one tap in the chat. " +
                        "Until then others can book it too."
                )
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
