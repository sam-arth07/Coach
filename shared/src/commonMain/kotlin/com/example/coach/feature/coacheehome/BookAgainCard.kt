package com.example.coach.feature.coacheehome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingStatus
import com.example.coach.core.time.startLabel
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.theme.CoachTheme
import com.example.coach.feature.booking.SecondaryText
import com.example.coach.feature.booking.coachFirstName
import com.example.coach.feature.booking.currentMinute
import com.example.coach.feature.booking.sameTimeNextWeek
import com.example.coach.feature.learner.prepaidLabel
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

/**
 * Where the next session would be, for a learner who hasn't booked one. Most people
 * meet weekly, so the same time as [last] is one tap away. That one may also be
 * a session the coach cancelled, which then needs another time.
 *
 * @param onBook With the time to book, null to pick one.
 * @param prepaid How many sessions with this coach they have paid for already.
 */
@Composable
internal fun BookAgainCard(
    last: Booking,
    onBook: (startsAtEpochMs: Long?) -> Unit,
    modifier: Modifier = Modifier,
    prepaid: Int = 0
) {
    val now by currentMinute()
    val timeZone = TimeZone.currentSystemDefault()
    val wasCancelled = last.status == BookingStatus.CANCELLED
    val sameTime = last.sameTimeNextWeek(Instant.fromEpochMilliseconds(now), timeZone)
    CoachCard(modifier = modifier.fillMaxWidth(), variant = CoachCardVariant.Outlined) {
        Column(
            modifier = Modifier.padding(CoachTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            Text(
                text = if (wasCancelled) {
                    "Find a new time with ${last.coachFirstName}"
                } else {
                    "Book your next session with ${last.coachFirstName}"
                },
                style = CoachTheme.typography.titleMedium,
                color = CoachTheme.colors.textPrimary
            )
            val start = last.startsAtEpochMs.startLabel(timeZone)
            SecondaryText(if (wasCancelled) "They had to cancel $start." else "The last one was $start.")
            if (prepaid > 0) SecondaryText("You have ${prepaidLabel(prepaid)}.")
            if (sameTime != null) {
                CoachButton(
                    text = "Book ${sameTime.startLabel(timeZone)}",
                    onClick = { onBook(sameTime) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            CoachButton(
                text = if (sameTime != null) "Pick another time" else "Pick a time",
                onClick = { onBook(null) },
                variant = if (sameTime != null) CoachButtonVariant.Text else CoachButtonVariant.Filled,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
