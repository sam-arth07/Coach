package com.example.coach.feature.booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import com.example.coach.core.model.Coach
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.time.dayLabel
import com.example.coach.core.time.rangeLabel
import com.example.coach.core.time.timeLabel
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachConfirmDialog
import com.example.coach.designsystem.components.CoachCounterTextField
import com.example.coach.designsystem.components.CoachEmptyState
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.components.CoachStickyBottomBar
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme

@Composable
fun BookSessionScreen(
    state: BookSessionContract.State,
    onIntent: (BookSessionContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.shouldHandleBack,
        onBackCompleted = { onIntent(BookSessionContract.Intent.OnBackClicked) }
    )

    CoachBaseScreen(
        modifier = modifier,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(BookSessionContract.Intent.OnRetryClicked) },
        topBar = {
            CoachTopBar(
                title = if (state.isReviewing) "Check and book" else "Book a session",
                onBack = { onIntent(BookSessionContract.Intent.OnBackClicked) }
            )
        }
    ) { padding ->
        val coach = state.coach ?: return@CoachBaseScreen
        if (state.freeTimes.isEmpty()) {
            CoachEmptyState(
                modifier = Modifier.fillMaxSize(),
                icon = Lucide.CalendarClock,
                title = "No free times",
                message = "${coach.name} has nothing free in the next two weeks. You can still send them a message."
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
                if (state.isReviewing) ReviewStep(state, coach, onIntent) else TimeStep(state, coach, onIntent)
            }
            CoachStickyBottomBar {
                CoachButton(
                    text = if (state.isReviewing) "Book session" else "Continue",
                    onClick = {
                        onIntent(
                            if (state.isReviewing) {
                                BookSessionContract.Intent.OnBookClicked
                            } else {
                                BookSessionContract.Intent.OnContinueClicked
                            }
                        )
                    },
                    enabled = if (state.isReviewing) state.canBook else state.selectedTime != null,
                    loading = state.isBooking,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (state.isConfirmingDiscard) {
        CoachTheme {
            CoachConfirmDialog(
                title = "Leave without booking?",
                message = "Your note will be lost.",
                confirmText = "Leave",
                dismissText = "Stay",
                onConfirm = { onIntent(BookSessionContract.Intent.OnDiscardConfirmed) },
                onDismiss = { onIntent(BookSessionContract.Intent.OnDiscardDismissed) }
            )
        }
    }
}

@Composable
private fun SecondaryText(text: String) {
    Text(text = text, style = CoachTheme.typography.bodyMedium, color = CoachTheme.colors.textSecondary)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.TimeStep(
    state: BookSessionContract.State,
    coach: Coach,
    onIntent: (BookSessionContract.Intent) -> Unit
) {
    if (state.takenTime != null) {
        CoachCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(CoachTheme.spacing.medium)) {
                Text(
                    text = "${state.takenTime.timeLabel(state.timeZone)} was just taken",
                    style = CoachTheme.typography.titleMedium,
                    color = CoachTheme.colors.textPrimary
                )
                SecondaryText(if (state.note.isBlank()) "Pick another time." else "Pick another time. Your note is kept.")
            }
        }
    }
    SecondaryText("${state.sessionMinutes} minutes with ${coach.name}")
    BookingSectionTitle("Day")
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
    ) {
        state.days.forEach { day ->
            CoachFilterChip(
                label = day.dayLabel(),
                selected = day == state.selectedDay,
                onClick = { onIntent(BookSessionContract.Intent.OnDaySelected(day)) }
            )
        }
    }
    BookingSectionTitle("Time")
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
    ) {
        state.timesOnSelectedDay.forEach { time ->
            CoachFilterChip(
                label = time.timeLabel(state.timeZone),
                selected = time == state.selectedTime,
                onClick = { onIntent(BookSessionContract.Intent.OnTimeSelected(time)) }
            )
        }
    }
    SecondaryText("Times are in your time zone (${state.timeZone.id}).")
}

@Composable
private fun ColumnScope.ReviewStep(
    state: BookSessionContract.State,
    coach: Coach,
    onIntent: (BookSessionContract.Intent) -> Unit
) {
    val time = state.selectedTime ?: return
    val firstName = coach.name.substringBefore(' ')
    CoachCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(CoachTheme.spacing.medium)) {
            Text(
                text = rangeLabel(time, time + state.sessionMinutes * 60_000L, state.timeZone),
                style = CoachTheme.typography.titleLarge,
                color = CoachTheme.colors.textPrimary
            )
            SecondaryText("${coach.name} · ₹${coach.pricePerSession}")
            if (!state.hasToPickMode) SecondaryText(coach.deliveryMode.placeLabel())
        }
    }
    if (state.hasToPickMode) {
        BookingSectionTitle("Where")
        Row(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
            listOf(DeliveryMode.REMOTE, DeliveryMode.IN_PERSON).forEach { mode ->
                CoachFilterChip(
                    label = mode.placeLabel(),
                    selected = mode == state.deliveryMode,
                    onClick = { onIntent(BookSessionContract.Intent.OnModeSelected(mode)) }
                )
            }
        }
    }
    BookingSectionTitle("Anything $firstName should know?")
    CoachCounterTextField(
        value = state.note,
        onValueChange = { onIntent(BookSessionContract.Intent.OnNoteChanged(it)) },
        maxLength = MAX_NOTE_LENGTH,
        placeholder = "For example, your level or a goal",
        minLines = 3,
        modifier = Modifier.fillMaxWidth()
    )
    SecondaryText("You pay $firstName directly. Nothing is charged in the app.")
}
