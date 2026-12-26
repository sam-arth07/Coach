package com.example.coach.feature.booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
        val past = state.past ?: return@CoachBaseScreen
        if (upcoming.isEmpty() && past.isEmpty()) {
            CoachEmptyState(
                modifier = Modifier.fillMaxSize(),
                icon = Lucide.CalendarClock,
                title = "No sessions yet",
                message = if (state.isCoachView) {
                    "Set your session hours, and coachees can book you."
                } else {
                    "Open a coach's page to book your first one."
                },
                actionLabel = if (state.isCoachView) "Set my hours" else "Find a coach",
                onAction = { onIntent(SessionsContract.Intent.OnGetStartedClicked) }
            )
            return@CoachBaseScreen
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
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
                item {
                    CoachButton(
                        text = "Busy at some point? Close a time",
                        onClick = { onIntent(SessionsContract.Intent.OnCloseTimeClicked) },
                        variant = CoachButtonVariant.Text
                    )
                }
            }
            items(upcoming, key = { "upcoming-${it.id}" }) { booking ->
                BookingCard(
                    booking = booking,
                    isCoachView = state.isCoachView,
                    onClick = { onIntent(SessionsContract.Intent.OnSessionClicked(booking.id)) }
                )
            }
            if (past.isNotEmpty()) {
                item { BookingSectionTitle("Past") }
            }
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
