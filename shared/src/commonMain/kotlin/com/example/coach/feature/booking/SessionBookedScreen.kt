package com.example.coach.feature.booking

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.coach.core.model.Booking
import com.example.coach.core.model.inRupees
import com.example.coach.core.push.rememberNotificationsBlocked
import com.example.coach.core.time.rangeLabel
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCelebrationScreen
import com.example.coach.designsystem.theme.CoachTheme
import com.example.coach.rememberAddToCalendar
import kotlinx.datetime.TimeZone

/** The last step of booking, once the learner has the session. */
@Composable
internal fun SessionBookedScreen(
    booking: Booking,
    sessionCount: Int,
    onIntent: (BookSessionContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    val addToCalendar = rememberAddToCalendar()
    val willRemind = !rememberNotificationsBlocked()
    CoachCelebrationScreen(
        title = if (sessionCount > 1) "$sessionCount sessions booked!" else "You're booked!",
        photoRef = booking.coachPhotoUrl,
        name = booking.coachName,
        modifier = modifier,
        actions = {
            CoachButton(
                text = if (sessionCount > 1) "Add the first to my calendar" else "Add to my calendar",
                onClick = {
                    if (!addToCalendar(booking.calendarEvent(isCoachView = false))) {
                        onIntent(BookSessionContract.Intent.OnCalendarAppMissing)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            CoachButton(
                text = "See my sessions",
                onClick = { onIntent(BookSessionContract.Intent.OnBackClicked) },
                modifier = Modifier.fillMaxWidth(),
                variant = CoachButtonVariant.Text
            )
        }
    ) {
        Text(
            text = (if (sessionCount > 1) "First: " else "") +
                rangeLabel(booking.startsAtEpochMs, booking.endsAtEpochMs, TimeZone.currentSystemDefault()),
            style = CoachTheme.typography.titleLarge,
            color = CoachTheme.colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = booking.whatIsNext(sessionCount, willRemind),
            style = CoachTheme.typography.bodyLarge,
            color = CoachTheme.colors.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}

private fun Booking.whatIsNext(sessionCount: Int, willRemind: Boolean): String {
    val price = price.toLong().inRupees()
    return listOfNotNull(
        "${placeLabel()}, with ${coachName.ifBlank { "your coach" }}.",
        "The other sessions are on My sessions.".takeIf { sessionCount > 1 },
        "You pay $coachFirstName $price ${if (sessionCount > 1) "per session, " else ""}directly.",
        "We'll remind you before it starts.".takeIf { willRemind }
    ).joinToString(" ")
}
