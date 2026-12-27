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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.Lucide
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachEmptyState
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme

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
        val upcoming = state.upcoming ?: return@CoachBaseScreen
        val past = state.past.orEmpty()
        if (state.past == null && upcoming.isEmpty()) return@CoachBaseScreen
        if (upcoming.isEmpty() && past.isEmpty() && !state.isUnpaidOnly) {
            NoSessions(state.isCoachView, onIntent)
            return@CoachBaseScreen
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            if (state.isOutOfDate) item { OutOfDateText() }
            item { BookingSectionTitle("Upcoming") }
            if (upcoming.isEmpty()) {
                item {
                    Text(
                        text = "Nothing booked right now",
                        style = CoachTheme.typography.bodyMedium,
                        color = CoachTheme.colors.textSecondary
                    )
                }
            }
            if (state.isCoachView) {
                item { CoachShortcuts(onIntent) }
            }
            items(upcoming, key = { "upcoming-${it.id}" }) { booking ->
                BookingCard(
                    booking = booking,
                    isCoachView = state.isCoachView,
                    onClick = { onIntent(SessionsContract.Intent.OnSessionClicked(booking.id)) }
                )
            }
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
            text = "Close a time",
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
