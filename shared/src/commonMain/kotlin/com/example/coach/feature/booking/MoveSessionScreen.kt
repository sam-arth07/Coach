package com.example.coach.feature.booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.Lucide
import com.example.coach.core.time.rangeLabel
import com.example.coach.core.time.startLabel
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachEmptyState
import com.example.coach.designsystem.components.CoachStickyBottomBar
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme

@Composable
fun MoveSessionScreen(
    state: MoveSessionContract.State,
    onIntent: (MoveSessionContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.isMoving,
        onBackCompleted = { onIntent(MoveSessionContract.Intent.OnBackClicked) }
    )

    CoachBaseScreen(
        modifier = modifier,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(MoveSessionContract.Intent.OnRetryClicked) },
        topBar = {
            CoachTopBar(
                title = "Change time",
                onBack = { onIntent(MoveSessionContract.Intent.OnBackClicked) }.takeUnless { state.isMoving }
            )
        }
    ) { padding ->
        val booking = state.booking ?: return@CoachBaseScreen
        val times = state.times
        val firstName = booking.coachName.substringBefore(' ')
        if (times.freeTimes.isEmpty()) {
            CoachEmptyState(
                modifier = Modifier.fillMaxSize(),
                icon = Lucide.CalendarClock,
                title = "No other free times",
                message = "$firstName has nothing else free in the next two weeks. Your session stays as it is."
            )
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
                CoachCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(CoachTheme.spacing.medium)) {
                        SecondaryText("Now")
                        Text(
                            text = rangeLabel(booking.startsAtEpochMs, booking.endsAtEpochMs, times.timeZone),
                            style = CoachTheme.typography.titleMedium,
                            color = CoachTheme.colors.textPrimary
                        )
                        SecondaryText("${times.sessionMinutes} minutes with ${booking.coachName}")
                    }
                }
                FreeTimePicker(
                    choice = times,
                    onDayClick = { onIntent(MoveSessionContract.Intent.OnDaySelected(it)) },
                    onTimeClick = { onIntent(MoveSessionContract.Intent.OnTimeSelected(it)) },
                    keptHint = "You still have your session."
                )
                SecondaryText("$firstName gets a message about the new time. The price stays the same.")
            }
            CoachStickyBottomBar {
                CoachButton(
                    text = times.selectedTime?.let { "Move to ${it.startLabel(times.timeZone)}" } ?: "Pick a new time",
                    onClick = { onIntent(MoveSessionContract.Intent.OnMoveClicked) },
                    enabled = state.canMove,
                    loading = state.isMoving,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
