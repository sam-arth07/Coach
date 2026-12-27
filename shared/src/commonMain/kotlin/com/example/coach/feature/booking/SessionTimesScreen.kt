package com.example.coach.feature.booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.example.coach.core.model.OwnTime
import com.example.coach.core.time.timeLabel
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachEmptyState
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionTimesScreen(
    state: SessionTimesContract.State,
    onIntent: (SessionTimesContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    CoachBaseScreen(
        modifier = modifier,
        isLoading = state.isLoading && state.times.isEmpty(),
        error = state.error,
        onRetry = { onIntent(SessionTimesContract.Intent.Load) },
        topBar = { CoachTopBar("My free times", onBack = { onIntent(SessionTimesContract.Intent.OnBackClicked) }) }
    ) { padding ->
        if (state.times.isEmpty()) {
            // While loading, the indicator says enough.
            if (!state.isLoading) {
                CoachEmptyState(
                    modifier = Modifier.fillMaxSize(),
                    icon = Lucide.CalendarClock,
                    title = "No free times",
                    message = "Your session hours have nothing free in the next weeks.",
                    actionLabel = "Change session hours",
                    onAction = { onIntent(SessionTimesContract.Intent.OnHoursClicked) }
                )
            }
            return@CoachBaseScreen
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
        ) {
            CoachButton(
                text = "Share my free times",
                onClick = { onIntent(SessionTimesContract.Intent.OnShareClicked) },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.openTimes.isNotEmpty(),
                loading = state.isPreparingShare
            )
            SecondaryText("Something else on? Tap a time to close it, and nobody can book it. Tap again to open it.")
            BookingSectionTitle("Day")
            DayPicker(days = state.days, selectedDay = state.selectedDay, onDayClick = {
                onIntent(SessionTimesContract.Intent.OnDaySelected(it))
            })
            BookingSectionTitle("Time")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
            ) {
                state.shownTimes.forEach { time ->
                    TimeToggle(time, state.timeZone, onClick = { onIntent(SessionTimesContract.Intent.OnTimeClicked(time)) })
                }
            }
            SecondaryText("Times that are booked aren't here. Cancel those from the session.")
        }
    }
}

@Composable
private fun TimeToggle(time: OwnTime, timeZone: TimeZone, onClick: () -> Unit) {
    val label = time.startsAtEpochMs.timeLabel(timeZone)
    CoachFilterChip(
        label = if (time.closed) "$label closed" else label,
        selected = time.closed,
        onClick = onClick,
        modifier = Modifier.semantics {
            contentDescription = if (time.closed) "$label, closed. Tap to open" else "$label, open. Tap to close"
        },
        leadingIcon = Lucide.X.takeIf { time.closed }
    )
}
