package com.example.coach.feature.booking

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingStatus
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.time.startLabel
import com.example.coach.core.time.timeRangeLabel
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.theme.CoachTheme
import kotlinx.datetime.TimeZone

internal fun DeliveryMode.placeLabel(): String = when (this) {
    DeliveryMode.REMOTE -> "Online"
    DeliveryMode.IN_PERSON -> "In person"
    DeliveryMode.BOTH -> "Online or in person"
}

/** "Online", or "In person, Pune" when the place is known. */
internal fun Booking.placeLabel(): String =
    listOf(deliveryMode.placeLabel(), location).filter { it.isNotBlank() }.joinToString(", ")

@Composable
internal fun BookingStatusLabel(booking: Booking) {
    val isCancelled = booking.status == BookingStatus.CANCELLED
    Text(
        text = when {
            isCancelled -> "Cancelled"
            booking.upcoming -> "Confirmed"
            else -> "Done"
        },
        style = CoachTheme.typography.labelSmall,
        color = when {
            isCancelled -> CoachTheme.colors.feedbackError
            booking.upcoming -> CoachTheme.colors.feedbackSuccess
            else -> CoachTheme.colors.textSecondary
        }
    )
}

/**
 * One session in a list. Times are in this phone's zone.
 *
 * @param isUnderDay A heading names the day, and says that these are coming up.
 */
@Composable
internal fun BookingCard(
    booking: Booking,
    isCoachView: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isUnderDay: Boolean = false
) {
    val timeZone = TimeZone.currentSystemDefault()
    CoachCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(CoachTheme.spacing.medium)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isUnderDay) {
                        timeRangeLabel(booking.startsAtEpochMs, booking.endsAtEpochMs, timeZone)
                    } else {
                        booking.startsAtEpochMs.startLabel(timeZone)
                    },
                    style = CoachTheme.typography.labelMedium,
                    color = CoachTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (!isUnderDay) BookingStatusLabel(booking)
            }
            Spacer(Modifier.height(CoachTheme.spacing.extraSmall))
            Text(
                text = booking.otherName(isCoachView).ifBlank { "Coachee" },
                style = CoachTheme.typography.bodyLarge,
                color = CoachTheme.colors.textPrimary
            )
            Text(
                text = listOfNotNull(
                    "${booking.minutes} minutes",
                    booking.placeLabel(),
                    "Not paid yet".takeIf { isCoachView && booking.isUnpaid }
                ).joinToString(" · "),
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary
            )
            if (booking.summary.isNotBlank()) {
                Text(
                    text = booking.summary,
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = CoachTheme.spacing.small)
                )
            }
        }
    }
}

@Composable
internal fun BookingSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = CoachTheme.typography.titleMedium,
        color = CoachTheme.colors.textPrimary,
        modifier = modifier.padding(top = CoachTheme.spacing.small)
    )
}

/** Above what was saved on the phone, while the newest version can't be loaded. */
@Composable
internal fun OutOfDateText(modifier: Modifier = Modifier) {
    SecondaryText("Couldn't load the latest, so something may have changed. Trying again.", modifier)
}

@Composable
internal fun SecondaryText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = CoachTheme.typography.bodyMedium,
        color = CoachTheme.colors.textSecondary,
        modifier = modifier
    )
}
