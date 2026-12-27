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
import com.example.coach.feature.learner.practiceLabel
import com.example.coach.feature.learner.sessionsLabel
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
        val otherName = booking.otherName(state.isCoachView).ifBlank { if (state.isCoachView) "Coachee" else "Your coach" }
        val otherFirstName = if (state.isCoachView) otherName.substringBefore(' ') else booking.coachFirstName
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
        ) {
            if (state.isOutOfDate) OutOfDateText()
            BookingSummary(booking, state.isCoachView, otherName)
            JoinSession(state, otherFirstName, onIntent)
            if (state.canSetPaid) PaidSwitch(state, onIntent)
            SummaryOfSession(state, booking, otherFirstName, onIntent)
            LearnersNote(state, booking, otherFirstName, onIntent)
            if (!booking.accountDeleted) state.learner?.let { LearnerSoFar(it, isNew = state.canWelcome) }
            if (state.canWelcome) {
                CoachButton(
                    text = "Say hello to $otherFirstName",
                    onClick = { onIntent(SessionDetailContract.Intent.OnWelcomeClicked) },
                    variant = CoachButtonVariant.Outlined,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            EarlierSummaries(state, onIntent)
            if (state.canRate) {
                CoachButton(
                    text = "Rate $otherFirstName",
                    onClick = { onIntent(SessionDetailContract.Intent.OnRateClicked) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (state.canBookAgain) BookAgainButtons(state, onIntent)
            if (state.canSuggestTime) {
                CoachButton(
                    text = "Suggest another time",
                    onClick = { onIntent(SessionDetailContract.Intent.OnSuggestTimeClicked) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            SessionActions(state, booking, otherFirstName, onIntent)
        }
        if (state.isEditingNote) NoteDialog(state, otherFirstName, onIntent)
        if (state.isConfirmingCancel) CancelDialog(state, booking, otherFirstName, onIntent)
    }
}

@Composable
private fun CancelDialog(
    state: SessionDetailContract.State,
    booking: Booking,
    otherFirstName: String,
    onIntent: (SessionDetailContract.Intent) -> Unit
) {
    val start = booking.startsAtEpochMs.startLabel(TimeZone.currentSystemDefault())
    CoachConfirmDialog(
        title = "Cancel this session?",
        message = "${otherFirstName.capitalized()} will get a message, and $start will be free again.",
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
        if (state.canMove) {
            CoachButton(
                text = "Change the time instead",
                onClick = { onIntent(SessionDetailContract.Intent.OnChangeTimeClicked) },
                enabled = !state.isCancelling,
                variant = CoachButtonVariant.Outlined,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** What the learner wants the coach to know. They can change it until the session starts. */
@Composable
private fun ColumnScope.LearnersNote(
    state: SessionDetailContract.State,
    booking: Booking,
    coachFirstName: String,
    onIntent: (SessionDetailContract.Intent) -> Unit
) {
    if (booking.note.isBlank() && !state.canChangeNote) return
    BookingSectionTitle(if (state.isCoachView) "Their note" else "Your note")
    SecondaryText(booking.note.ifBlank { "Tell $coachFirstName what you want to work on, or anything they should know." })
    if (state.canChangeNote) {
        CoachButton(
            text = if (booking.note.isBlank()) "Add a note" else "Change note",
            onClick = { onIntent(SessionDetailContract.Intent.OnChangeNoteClicked) },
            variant = CoachButtonVariant.Outlined,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun NoteDialog(
    state: SessionDetailContract.State,
    coachFirstName: String,
    onIntent: (SessionDetailContract.Intent) -> Unit
) {
    CoachConfirmDialog(
        title = "Your note",
        message = "${coachFirstName.capitalized()} sees it on the session and gets a notification.",
        confirmText = "Save",
        dismissText = "Not now",
        onConfirm = { onIntent(SessionDetailContract.Intent.OnNoteSaved) },
        onDismiss = { onIntent(SessionDetailContract.Intent.OnNoteDismissed) },
        isConfirming = state.isSavingNote
    ) {
        CoachCounterTextField(
            value = state.noteText,
            enabled = !state.isSavingNote,
            onValueChange = { onIntent(SessionDetailContract.Intent.OnNoteChanged(it)) },
            maxLength = MAX_NOTE_LENGTH,
            placeholder = "For example, your level or a goal",
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** What helps the coach prepare. Only they see it. */
@Composable
private fun ColumnScope.LearnerSoFar(learner: Learner, isNew: Boolean) {
    BookingSectionTitle(if (isNew) "Your first session together" else learner.sessionsLabel())
    listOfNotNull(
        "Their goal: ${learner.goal}".takeIf { learner.goal.isNotBlank() },
        practiceLabel(learner.tasksToDo, learner.tasksDone)
    ).forEach { SecondaryText(it) }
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
                text = listOf(booking.placeLabel(), booking.address).filter { it.isNotBlank() }.joinToString("\n"),
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary
            )
            Text(
                text = when {
                    booking.prepaid -> "₹${booking.price}, prepaid"
                    !isCoachView && booking.paid -> "₹${booking.price}, paid"
                    isCoachView -> "₹${booking.price}, paid to you directly"
                    booking.accountDeleted -> "₹${booking.price}, paid to the coach directly"
                    else -> "₹${booking.price}, paid to ${booking.coachFirstName} directly"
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
