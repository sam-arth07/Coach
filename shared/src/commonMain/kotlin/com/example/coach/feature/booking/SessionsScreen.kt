package com.example.coach.feature.booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.Lucide
import com.example.coach.core.model.Booking
import com.example.coach.core.time.byDay
import com.example.coach.core.time.dateIn
import com.example.coach.core.time.nearDateLabel
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachEmptyState
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

@Composable
fun SessionsScreen(
    state: SessionsContract.State,
    onIntent: (SessionsContract.Intent) -> Unit,
    isTab: Boolean,
    modifier: Modifier = Modifier
) {
    CoachBaseScreen(
        modifier = modifier,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(SessionsContract.Intent.OnRetryClicked) },
        topBar = {
            CoachTopBar(
                title = "My sessions",
                onBack = { onIntent(SessionsContract.Intent.OnBackClicked) }.takeUnless { isTab }
            ) {
                if (state.isCoachView) {
                    CoachButton(
                        text = "My hours",
                        onClick = { onIntent(SessionsContract.Intent.OnHoursClicked) },
                        variant = CoachButtonVariant.Text
                    )
                }
            }
        }
    ) { padding ->
        state.dayOff?.let { DayOffDialog(it, state.dayOffReason, onIntent) }
        val upcoming = state.upcoming ?: return@CoachBaseScreen
        val past = state.past.orEmpty()
        if (state.past == null && upcoming.isEmpty()) return@CoachBaseScreen
        if (upcoming.isEmpty() && past.isEmpty() && !state.isUnpaidOnly) {
            NoSessions(state.isCoachView, onIntent)
            return@CoachBaseScreen
        }
        val now by currentMinute()
        val timeZone = TimeZone.currentSystemDefault()
        val today = now.dateIn(timeZone)
        val days = remember(upcoming, timeZone) { upcoming.byDay(timeZone) }
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            if (state.isOutOfDate) item { OutOfDateText() }
            if (state.isCoachView) {
                item { CoachShortcuts(onIntent) }
            }
            if (upcoming.isEmpty()) {
                item { BookingSectionTitle("Upcoming") }
                item { SecondaryText("Nothing booked right now") }
            }
            upcomingDays(days, today, state, now, onIntent)
            if (state.past == null && !state.isOutOfDate) item { SecondaryText("Loading your past sessions") }
            pastHeader(state, onIntent)
            items(past, key = { "past-${it.id}" }) { booking ->
                BookingCard(
                    booking = booking,
                    isCoachView = state.isCoachView,
                    onClick = { onIntent(SessionsContract.Intent.OnSessionClicked(booking.id)) }
                )
            }
            if (state.hasMorePast) {
                item {
                    CoachButton(
                        text = "Show more",
                        onClick = { onIntent(SessionsContract.Intent.OnShowMoreClicked) },
                        variant = CoachButtonVariant.Text,
                        loading = state.isLoadingMore,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

private fun LazyListScope.upcomingDays(
    days: Map<LocalDate, List<Booking>>,
    today: LocalDate,
    state: SessionsContract.State,
    now: Long,
    onIntent: (SessionsContract.Intent) -> Unit
) {
    days.forEach { (day, sessions) ->
        val toCancel = sessions.firstOrNull { state.hoursTimeZone != null && it.isStillAhead(now) }
        item {
            DayTitle(
                day = day.nearDateLabel(today),
                sessions = sessions.size,
                onDayOff = toCancel?.let { { onIntent(SessionsContract.Intent.OnTakeDayOffClicked(it.startsAtEpochMs)) } }
            )
        }
        items(sessions, key = { "upcoming-${it.id}" }) { booking ->
            BookingCard(
                booking = booking,
                isCoachView = state.isCoachView,
                onClick = { onIntent(SessionsContract.Intent.OnSessionClicked(booking.id)) },
                isUnderDay = true
            )
        }
    }
}

/** How full the day is matters once there is more than one. */
@Composable
private fun DayTitle(day: String, sessions: Int, onDayOff: (() -> Unit)?, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            BookingSectionTitle(day)
            if (sessions > 1) SecondaryText(sessionCount(sessions))
        }
        if (onDayOff != null) {
            CoachButton(text = "Take day off", onClick = onDayOff, variant = CoachButtonVariant.Text)
        }
    }
}

private fun LazyListScope.pastHeader(state: SessionsContract.State, onIntent: (SessionsContract.Intent) -> Unit) {
    if (state.past.orEmpty().isNotEmpty() || state.isUnpaidOnly) item { BookingSectionTitle("Past") }
    state.shownEarnings?.let { earnings -> item { EarningsSummary(earnings) } }
    if (state.canFilterPast) item { PastFilter(state, onIntent) }
    if (state.isUnpaidOnly && state.pastTotal == 0) item { SecondaryText("Everyone has paid") }
}

@Composable
private fun NoSessions(isCoachView: Boolean, onIntent: (SessionsContract.Intent) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CoachEmptyState(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            icon = Lucide.CalendarClock,
            title = "No sessions yet",
            message = if (isCoachView) {
                "Coachees can book you in your session hours."
            } else {
                "Open a coach's page to book your first one."
            },
            actionLabel = if (isCoachView) "My session hours" else "Find a coach",
            onAction = { onIntent(SessionsContract.Intent.OnGetStartedClicked) }
        )
        if (isCoachView) CloseTimeButton(onIntent)
    }
}

@Composable
private fun CoachShortcuts(onIntent: (SessionsContract.Intent) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        CoachButton(
            text = "My coachees",
            onClick = { onIntent(SessionsContract.Intent.OnLearnersClicked) },
            variant = CoachButtonVariant.Outlined,
            modifier = Modifier.weight(1f)
        )
        CoachButton(
            text = "My free times",
            onClick = { onIntent(SessionsContract.Intent.OnCloseTimeClicked) },
            variant = CoachButtonVariant.Outlined,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CloseTimeButton(onIntent: (SessionsContract.Intent) -> Unit) {
    CoachButton(
        text = "Busy at some point? Close a time",
        onClick = { onIntent(SessionsContract.Intent.OnCloseTimeClicked) },
        variant = CoachButtonVariant.Text
    )
}
