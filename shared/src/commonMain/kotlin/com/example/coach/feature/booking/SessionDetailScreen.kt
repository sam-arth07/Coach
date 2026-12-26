package com.example.coach.feature.booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.coach.CalendarEvent
import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingStatus
import com.example.coach.core.model.Learner
import com.example.coach.core.time.rangeLabel
import com.example.coach.core.time.startLabel
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachConfirmDialog
import com.example.coach.designsystem.components.CoachCounterTextField
import com.example.coach.designsystem.components.CoachProfileAvatar
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme
import com.example.coach.feature.learner.sessionsLabel
import com.example.coach.rememberAddToCalendar
import kotlinx.datetime.TimeZone

@Composable
fun SessionDetailScreen(
    state: SessionDetailContract.State,
    onIntent: (SessionDetailContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    CoachBaseScreen(
        modifier = modifier,
        isLoading = state.booking == null && state.error == null,
        error = state.error,
        onRetry = { onIntent(SessionDetailContract.Intent.OnRetryClicked) },
        topBar = { CoachTopBar("Session", onBack = { onIntent(SessionDetailContract.Intent.OnBackClicked) }) }
    ) { padding ->
        val booking = state.booking ?: return@CoachBaseScreen
        val otherName = booking.otherName(state.isCoachView).ifBlank { "Coachee" }
        val otherFirstName = otherName.substringBefore(' ')
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
        ) {
            BookingSummary(booking, state.isCoachView, otherName)
            if (state.canSetPaid) PaidSwitch(state, onIntent)
            JoinSession(state, otherFirstName, onIntent)
            SessionSummary(state, booking, otherFirstName, onIntent)
            if (booking.note.isNotBlank()) {
                BookingSectionTitle(if (state.isCoachView) "Their note" else "Your note")
                Text(
                    text = booking.note,
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
            }
            if (!booking.accountDeleted) state.learner?.let { LearnerSoFar(it) }
            if (state.canRate) {
                CoachButton(
                    text = "Rate $otherFirstName",
                    onClick = { onIntent(SessionDetailContract.Intent.OnRateClicked) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (state.canBookAgain) BookAgainButtons(state, onIntent)
            CoachButton(
                text = if (booking.accountDeleted) "Open chat" else "Message $otherFirstName",
                onClick = { onIntent(SessionDetailContract.Intent.OnMessageClicked) },
                variant = if (state.canBookAgain || state.canWriteSummary || state.joinLink != null) {
                    CoachButtonVariant.Outlined
                } else {
                    CoachButtonVariant.Filled
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (state.isCoachView && !booking.accountDeleted) {
                CoachButton(
                    text = if (state.learner?.note?.isNotBlank() == true) {
                        "Change your notes on $otherFirstName"
                    } else {
                        "Your notes on $otherFirstName"
                    },
                    onClick = { onIntent(SessionDetailContract.Intent.OnNotesClicked) },
                    variant = CoachButtonVariant.Outlined,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (state.canCancel) AddToCalendarButton(booking, state.isCoachView, onIntent)
            if (state.canMove) {
                CoachButton(
                    text = "Change time",
                    onClick = { onIntent(SessionDetailContract.Intent.OnChangeTimeClicked) },
                    variant = CoachButtonVariant.Outlined,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (state.canCancel) {
                CoachButton(
                    text = "Cancel session",
                    onClick = { onIntent(SessionDetailContract.Intent.OnCancelClicked) },
                    variant = CoachButtonVariant.Outlined,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (state.isConfirmingCancel) {
            val start = booking.startsAtEpochMs.startLabel(TimeZone.currentSystemDefault())
            CoachConfirmDialog(
                title = "Cancel this session?",
                message = "$otherFirstName will get a message, and $start will be free again.",
                confirmText = "Cancel session",
                dismissText = "Keep session",
                onConfirm = { onIntent(SessionDetailContract.Intent.OnCancelConfirmed) },
                onDismiss = { onIntent(SessionDetailContract.Intent.OnCancelDismissed) },
                isConfirming = state.isCancelling
            ) {
                CoachCounterTextField(
                    value = state.cancelReason,
                    onValueChange = { onIntent(SessionDetailContract.Intent.OnCancelReasonChanged(it)) },
                    maxLength = MAX_REASON_LENGTH,
                    placeholder = "Reason (optional)",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.SessionSummary(
    state: SessionDetailContract.State,
    booking: Booking,
    otherFirstName: String,
    onIntent: (SessionDetailContract.Intent) -> Unit
) {
    val hasSummary = booking.summary.isNotBlank()
    if (hasSummary) {
        BookingSectionTitle(if (state.isCoachView) "Your summary for $otherFirstName" else "$otherFirstName's summary")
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

/** What helps the coach prepare. Only they see it. */
@Composable
private fun ColumnScope.LearnerSoFar(learner: Learner) {
    BookingSectionTitle(learner.sessionsLabel())
    if (learner.note.isNotBlank()) {
        Text(
            text = "Your notes, which only you can see:\n${learner.note}",
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textSecondary
        )
    }
}

@Composable
private fun ColumnScope.BookAgainButtons(
    state: SessionDetailContract.State,
    onIntent: (SessionDetailContract.Intent) -> Unit
) {
    val nextWeek = state.sameTimeNextWeek
    if (nextWeek != null) {
        CoachButton(
            text = "Book ${nextWeek.startLabel(TimeZone.currentSystemDefault())}",
            onClick = { onIntent(SessionDetailContract.Intent.OnBookAgainClicked(nextWeek)) },
            variant = if (state.canRate) CoachButtonVariant.Outlined else CoachButtonVariant.Filled,
            modifier = Modifier.fillMaxWidth()
        )
    }
    CoachButton(
        text = if (nextWeek != null) "Book another time" else "Book again",
        onClick = { onIntent(SessionDetailContract.Intent.OnBookAgainClicked()) },
        variant = if (state.canRate || nextWeek != null) CoachButtonVariant.Outlined else CoachButtonVariant.Filled,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun AddToCalendarButton(
    booking: Booking,
    isCoachView: Boolean,
    onIntent: (SessionDetailContract.Intent) -> Unit
) {
    val addToCalendar = rememberAddToCalendar()
    CoachButton(
        text = "Add to calendar",
        onClick = {
            val event = CalendarEvent(
                title = "Session with ${booking.otherName(isCoachView).ifBlank { if (isCoachView) "a coachee" else "your coach" }}",
                startsAtEpochMs = booking.startsAtEpochMs,
                endsAtEpochMs = booking.endsAtEpochMs,
                location = booking.meetingLink.ifBlank { booking.placeLabel() },
                notes = "Booked in the Coach app. If the session is moved or cancelled there, change it here too."
            )
            if (!addToCalendar(event)) onIntent(SessionDetailContract.Intent.OnCalendarAppMissing)
        },
        variant = CoachButtonVariant.Outlined,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun BookingSummary(booking: Booking, isCoachView: Boolean, otherName: String) {
    CoachCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(CoachTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            BookingStatusLabel(booking)
            Text(
                text = rangeLabel(booking.startsAtEpochMs, booking.endsAtEpochMs, TimeZone.currentSystemDefault()),
                style = CoachTheme.typography.titleLarge,
                color = CoachTheme.colors.textPrimary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
            ) {
                CoachProfileAvatar(
                    photoRef = if (isCoachView) booking.coacheePhotoUrl else booking.coachPhotoUrl,
                    name = otherName,
                    size = CoachTheme.spacing.extraLarge
                )
                Text(
                    text = otherName,
                    style = CoachTheme.typography.bodyLarge,
                    color = CoachTheme.colors.textPrimary
                )
            }
            Text(
                text = booking.placeLabel(),
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary
            )
            Text(
                text = when {
                    !isCoachView && booking.paid -> "₹${booking.price}, paid"
                    isCoachView -> "₹${booking.price}, paid to you directly"
                    booking.accountDeleted -> "₹${booking.price}, paid to the coach directly"
                    else -> "₹${booking.price}, paid to ${booking.coachName.substringBefore(' ')} directly"
                },
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary
            )
            if (booking.status == BookingStatus.CANCELLED) {
                Text(
                    text = if (booking.cancelledByCoach == isCoachView) "You cancelled it" else "$otherName cancelled it",
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
            }
        }
    }
}
