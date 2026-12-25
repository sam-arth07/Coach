package com.example.coach.feature.booking

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Lucide
import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingStatus
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.time.startLabel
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

/** One session in a list. Times are in this phone's zone. */
@Composable
internal fun BookingCard(
    booking: Booking,
    isCoachView: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CoachCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(CoachTheme.spacing.medium)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = booking.startsAtEpochMs.startLabel(TimeZone.currentSystemDefault()),
                    style = CoachTheme.typography.labelMedium,
                    color = CoachTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                BookingStatusLabel(booking)
            }
            Spacer(Modifier.height(CoachTheme.spacing.extraSmall))
            Text(
                text = booking.otherName(isCoachView).ifBlank { "Coachee" },
                style = CoachTheme.typography.bodyLarge,
                color = CoachTheme.colors.textPrimary
            )
            Text(
                text = "${booking.minutes} minutes · ${booking.placeLabel()}",
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary
            )
        }
    }
}

@Composable
internal fun BookingTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(CoachTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Lucide.ArrowLeft,
                contentDescription = "Back",
                tint = CoachTheme.colors.textPrimary
            )
        }
        Text(
            text = title,
            style = CoachTheme.typography.titleLarge,
            color = CoachTheme.colors.textPrimary
        )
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
