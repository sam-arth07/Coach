package com.example.coach.feature.booking

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.coach.core.model.Booking
import com.example.coach.core.time.startLabel
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.theme.CoachTheme
import kotlinx.datetime.TimeZone

@Composable
internal fun ColumnScope.SummaryOfSession(
    state: SessionDetailContract.State,
    booking: Booking,
    otherFirstName: String,
    onIntent: (SessionDetailContract.Intent) -> Unit
) {
    val hasSummary = booking.summary.isNotBlank()
    if (hasSummary) {
        BookingSectionTitle(
            when {
                state.isCoachView && booking.accountDeleted -> "Your summary"
                state.isCoachView -> "Your summary for $otherFirstName"
                booking.accountDeleted || booking.coachName.isBlank() -> "Your coach's summary"
                else -> "${otherFirstName.capitalized()}'s summary"
            }
        )
        Text(text = booking.summary, style = CoachTheme.typography.bodyLarge, color = CoachTheme.colors.textPrimary)
    }
    if (state.canWriteSummary) {
        CoachButton(
            text = if (hasSummary) "Change the summary" else "Write a summary for $otherFirstName",
            onClick = { onIntent(SessionDetailContract.Intent.OnSummaryClicked) },
            variant = if (hasSummary) CoachButtonVariant.Outlined else CoachButtonVariant.Filled,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** What was agreed the last time, for both to look up before they meet. The ones before it are a tap away. */
@Composable
internal fun ColumnScope.EarlierSummaries(
    state: SessionDetailContract.State,
    onIntent: (SessionDetailContract.Intent) -> Unit
) {
    if (state.earlierSummaries.isEmpty()) return
    var showsAll by rememberSaveable { mutableStateOf(false) }
    BookingSectionTitle(if (showsAll) "Earlier sessions" else "Last time")
    state.earlierSummaries.take(if (showsAll) Int.MAX_VALUE else 1).forEach { earlier ->
        Column {
            SecondaryText(earlier.startsAtEpochMs.startLabel(TimeZone.currentSystemDefault()))
            Text(text = earlier.summary, style = CoachTheme.typography.bodyMedium, color = CoachTheme.colors.textPrimary)
        }
    }
    val hidden = state.earlierTotal - if (showsAll) state.earlierSummaries.size else 1
    if (hidden > 0) {
        CoachButton(
            text = "Show earlier summaries ($hidden)",
            onClick = { if (showsAll) onIntent(SessionDetailContract.Intent.OnMoreEarlierClicked) else showsAll = true },
            loading = state.isLoadingEarlier,
            variant = CoachButtonVariant.Outlined,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
