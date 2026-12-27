package com.example.coach.feature.booking

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.CircleX
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.IndianRupee
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageCircle
import com.composables.icons.lucide.StickyNote
import com.composables.icons.lucide.Timer
import com.example.coach.CalendarEvent
import com.example.coach.core.model.Booking
import com.example.coach.designsystem.components.CoachAction
import com.example.coach.designsystem.components.CoachActionList
import com.example.coach.rememberAddToCalendar

@Composable
internal fun SessionActions(
    state: SessionDetailContract.State,
    booking: Booking,
    otherFirstName: String,
    onIntent: (SessionDetailContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    val now by currentMinute()
    val addToCalendar = rememberAddToCalendar()
    val late = CoachAction("I'm running late", Lucide.Timer) { onIntent(SessionDetailContract.Intent.OnRunningLateClicked) }
    val planning = planningActions(state, onIntent) {
        if (!addToCalendar(booking.calendarEvent(state.isCoachView))) {
            onIntent(SessionDetailContract.Intent.OnCalendarAppMissing)
        }
    }
    CoachActionList(
        listOfNotNull(late.takeIf { booking.canSayLate(now) }) + personActions(state, booking, otherFirstName, onIntent) + planning,
        modifier
    )
}

private fun personActions(
    state: SessionDetailContract.State,
    booking: Booking,
    otherFirstName: String,
    onIntent: (SessionDetailContract.Intent) -> Unit
) = buildList {
    add(
        CoachAction(if (booking.accountDeleted) "Open chat" else "Message $otherFirstName", Lucide.MessageCircle) {
            onIntent(SessionDetailContract.Intent.OnMessageClicked)
        }
    )
    if (booking.accountDeleted) return@buildList
    if (state.canRemindToPay) {
        add(
            CoachAction("Remind $otherFirstName to pay", Lucide.IndianRupee) {
                onIntent(SessionDetailContract.Intent.OnRemindToPayClicked)
            }
        )
    }
    add(
        CoachAction(if (state.isCoachView) "Practice for $otherFirstName" else "Your practice", Lucide.Dumbbell) {
            onIntent(SessionDetailContract.Intent.OnPracticeClicked)
        }
    )
    if (state.isCoachView) {
        add(
            CoachAction("Your notes on $otherFirstName", Lucide.StickyNote) {
                onIntent(SessionDetailContract.Intent.OnNotesClicked)
            }
        )
    }
}

private fun planningActions(
    state: SessionDetailContract.State,
    onIntent: (SessionDetailContract.Intent) -> Unit,
    onAddToCalendar: () -> Unit
) = buildList {
    if (state.canCancel) add(CoachAction("Add to calendar", Lucide.Calendar, onClick = onAddToCalendar))
    if (state.canMove) {
        add(
            CoachAction("Change time", Lucide.CalendarClock) {
                onIntent(SessionDetailContract.Intent.OnChangeTimeClicked)
            }
        )
    }
    if (state.canCancel) {
        add(
            CoachAction("Cancel session", Lucide.CircleX, isDestructive = true) {
                onIntent(SessionDetailContract.Intent.OnCancelClicked)
            }
        )
    }
}

internal fun Booking.calendarEvent(isCoachView: Boolean) = CalendarEvent(
    title = "Session with ${otherName(isCoachView).ifBlank { if (isCoachView) "a coachee" else "your coach" }}",
    startsAtEpochMs = startsAtEpochMs,
    endsAtEpochMs = endsAtEpochMs,
    location = meetingLink.ifBlank { address }.ifBlank { placeLabel() },
    notes = "Booked in the Coach app. If the session is moved or cancelled there, change it here too."
)
