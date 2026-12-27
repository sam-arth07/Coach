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
import com.example.coach.core.model.inRupees
import com.example.coach.core.time.dateIn
import com.example.coach.core.time.dateLabel
import com.example.coach.core.time.rangeLabel
import com.example.coach.core.time.startLabel
import com.example.coach.core.time.timeLabel
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachConfirmDialog
import com.example.coach.designsystem.components.CoachCounterTextField
import com.example.coach.designsystem.components.CoachEmptyState
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.components.CoachInlineButton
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

    state.booked?.let {
        SessionBookedScreen(it, state.sessionCount, onIntent, modifier)
        return
    }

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
        if (state.times.freeTimes.isEmpty()) {
            NothingFree(state, coach, onIntent)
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
                    text = when {
                        !state.isReviewing -> "Continue"
                        state.sessionCount > 1 -> "Book ${state.sessionCount} sessions"
                        else -> "Book session"
                    },
                    onClick = {
                        onIntent(
                            if (state.isReviewing) {
                                BookSessionContract.Intent.OnBookClicked
                            } else {
                                BookSessionContract.Intent.OnContinueClicked
                            }
                        )
                    },
                    enabled = if (state.isReviewing) state.canBook else state.times.selectedTime != null,
                    loading = state.isBooking,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (state.isConfirmingDiscard) {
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

@Composable
private fun NothingFree(
    state: BookSessionContract.State,
    coach: Coach,
    onIntent: (BookSessionContract.Intent) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(CoachTheme.spacing.medium),
        verticalArrangement = Arrangement.Center
    ) {
        CoachEmptyState(
            icon = Lucide.CalendarClock,
            title = "No free times",
            message = "${coach.name} has nothing free in the next two weeks.",
            modifier = Modifier.fillMaxWidth(),
            actionLabel = "Ask for a time".takeIf { state.canAskForTime },
            onAction = { onIntent(BookSessionContract.Intent.OnAskForTimeClicked) }
        )
        if (state.canAskForAlert) {
            CoachCard(modifier = Modifier.fillMaxWidth()) {
                FreeTimeAlert(
                    coachName = coach.name,
                    isOn = state.isAlertOn,
                    isSaving = state.isSavingAlert,
                    onClick = { onIntent(BookSessionContract.Intent.OnAlertClicked) },
                    modifier = Modifier.padding(CoachTheme.spacing.medium)
                )
            }
        }
    }
}

@Composable
private fun TimeStep(
    state: BookSessionContract.State,
    coach: Coach,
    onIntent: (BookSessionContract.Intent) -> Unit
) {
    SecondaryText("${state.times.sessionMinutes} minutes with ${coach.name}")
    FreeTimePicker(
        choice = state.times,
        onDayClick = { onIntent(BookSessionContract.Intent.OnDaySelected(it)) },
        onTimeClick = { onIntent(BookSessionContract.Intent.OnTimeSelected(it)) },
        keptHint = if (state.note.isBlank()) "" else "Your note is kept."
    )
    if (state.canAskForTime) {
        Column {
            BookingSectionTitle("None of these suit you?")
            CoachInlineButton(
                text = "Ask ${coach.name.substringBefore(' ')} for another time",
                onClick = { onIntent(BookSessionContract.Intent.OnAskForTimeClicked) }
            )
        }
    }
}

@Composable
private fun ColumnScope.ReviewStep(
    state: BookSessionContract.State,
    coach: Coach,
    onIntent: (BookSessionContract.Intent) -> Unit
) {
    val time = state.times.selectedTime ?: return
    val firstName = coach.name.substringBefore(' ')
    CoachCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(CoachTheme.spacing.medium)) {
            Text(
                text = rangeLabel(time, time + state.times.sessionMinutes * 60_000L, state.times.timeZone),
                style = CoachTheme.typography.titleLarge,
                color = CoachTheme.colors.textPrimary
            )
            SecondaryText("${coach.name} · ${coach.pricePerSession.toLong().inRupees()}")
            if (state.sessionCount > 1) {
                val total = (state.sessionCount * coach.pricePerSession.toLong()).inRupees()
                SecondaryText("${state.sessionCount} sessions in all, $total")
            }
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
    LaterWeeks(state, time, onIntent)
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

/** Most people meet weekly, so the same time in the next weeks is one tap each. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LaterWeeks(
    state: BookSessionContract.State,
    time: Long,
    onIntent: (BookSessionContract.Intent) -> Unit
) {
    if (state.laterWeeks.isEmpty()) return
    val timeZone = state.times.timeZone
    Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        BookingSectionTitle("Same time in later weeks too?")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            state.laterWeeks.forEach { week ->
                // It is the coach's clock that stays the same, so another zone can be an hour off.
                val isSameHour = week.timeLabel(timeZone) == time.timeLabel(timeZone)
                CoachFilterChip(
                    label = if (isSameHour) week.dateIn(timeZone).dateLabel() else week.startLabel(timeZone),
                    selected = week in state.pickedWeeks,
                    onClick = { onIntent(BookSessionContract.Intent.OnWeekToggled(week)) }
                )
            }
        }
        SecondaryText("You can move or cancel each one on its own.")
    }
}
