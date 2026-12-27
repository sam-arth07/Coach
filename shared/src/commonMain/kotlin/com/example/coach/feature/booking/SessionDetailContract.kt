package com.example.coach.feature.booking

import com.example.coach.core.model.Booking
import com.example.coach.core.model.BookingStatus
import com.example.coach.core.model.Learner
import com.example.coach.core.model.PastSummary
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlin.time.Clock
import kotlinx.datetime.TimeZone

/** One session, seen by the coach or by the learner. */
interface SessionDetailContract {
    data class State(
        val isCoachView: Boolean = false,
        val booking: Booking? = null,
        val error: String? = null,
        /** [booking] is from earlier, and the newest version couldn't be loaded. */
        val isOutOfDate: Boolean = false,
        /** What the coach knows about the learner. Null in the learner's view, and until it has loaded. */
        val learner: Learner? = null,
        /** Nothing took place yet with the learner, and none of their sessions comes before this one. */
        val isFirstTogether: Boolean = false,
        /** What the coach wrote after the sessions before this one, latest first, and how many there are. */
        val earlierSummaries: List<PastSummary> = emptyList(),
        val earlierTotal: Int = 0,
        val isLoadingEarlier: Boolean = false,
        val isConfirmingCancel: Boolean = false,
        val cancelReason: String = "",
        val isCancelling: Boolean = false,
        val isEditingNote: Boolean = false,
        /** What the learner typed and didn't save, also after closing the dialog. Null when there is nothing. */
        val noteDraft: String? = null,
        val isSavingNote: Boolean = false,
        /** What the coach just switched to, until it is saved. */
        val savingPaid: Boolean? = null
    ) {
        /** Only the coach knows whether the money arrived. It can be in advance, and paid back after a cancellation. */
        val canSetPaid: Boolean
            get() = isCoachView && booking != null && !booking.prepaid && (booking.paid || booking.status == BookingStatus.CONFIRMED)

        val isPaid: Boolean get() = savingPaid ?: (booking?.paid == true)
        val canRemindToPay: Boolean get() = isCoachView && !isPaid && booking?.let { it.isUnpaid && it.price > 0 } == true

        val canCancel: Boolean get() = booking?.canCancel(Clock.System.now().toEpochMilliseconds()) == true

        /** Only the learner moves a session, because the coach doesn't know when they are free. */
        val canMove: Boolean get() = !isCoachView && canCancel && booking?.accountDeleted == false

        /** The learner's own words, which the coach reads before the session. */
        val canChangeNote: Boolean get() = canMove
        val noteText: String get() = noteDraft ?: booking?.note.orEmpty()

        val needsLink: Boolean get() = booking?.lacksLink == true
        val needsAddress: Boolean get() = booking?.lacksAddress == true

        /** Someone new, before they meet. */
        val canWelcome: Boolean
            get() = isCoachView && canCancel && booking?.accountDeleted == false && isFirstTogether

        /** Once it has started, since it is about what they did. */
        val canWriteSummary: Boolean
            get() = isCoachView && booking != null && !booking.accountDeleted &&
                booking.status == BookingStatus.CONFIRMED && !canCancel

        /** Learners rate a coach once a session took place. */
        val canRate: Boolean
            get() = !isCoachView && booking != null && !booking.accountDeleted &&
                booking.status == BookingStatus.CONFIRMED && !booking.upcoming

        /** Learners pick another time with the same coach once this one is over or cancelled. */
        val canBookAgain: Boolean
            get() = !isCoachView && booking != null && !booking.accountDeleted && !booking.upcoming

        /** A coach can't book for the learner, so after a cancellation they propose another time in the chat. */
        val canSuggestTime: Boolean
            get() = isCoachView && booking != null && !booking.accountDeleted &&
                booking.status == BookingStatus.CANCELLED

        /** Most people meet weekly. Whether the coach is free then shows on the next screen. */
        val sameTimeNextWeek: Long?
            get() = booking?.takeIf { canBookAgain }?.sameTimeNextWeek(Clock.System.now(), TimeZone.currentSystemDefault())
    }

    sealed interface Intent {
        data class Load(val bookingId: String) : Intent
        data object OnRetryClicked : Intent
        data object OnMoreEarlierClicked : Intent
        data object OnCalendarAppMissing : Intent

        /** What opens another screen about this session or the other person. */
        sealed interface LeaveIntent : Intent
        data object OnMessageClicked : LeaveIntent
        data object OnRunningLateClicked : LeaveIntent
        data object OnRateClicked : LeaveIntent
        data object OnPracticeClicked : LeaveIntent
        data object OnChangeTimeClicked : LeaveIntent

        /** @param startsAtEpochMs The time to book, null to pick one. */
        data class OnBookAgainClicked(val startsAtEpochMs: Long? = null) : LeaveIntent

        /** @param name What the phone couldn't open, like "the map". */
        data class OnLinkNotOpened(val name: String) : Intent

        /** What only the coach can do. */
        sealed interface CoachIntent : Intent
        data object OnNotesClicked : CoachIntent
        data object OnWelcomeClicked : CoachIntent
        data object OnSummaryClicked : CoachIntent
        data object OnAddPlaceClicked : CoachIntent
        data object OnSuggestTimeClicked : CoachIntent
        data object OnRemindToPayClicked : CoachIntent
        data class OnPaidChanged(val paid: Boolean) : CoachIntent

        sealed interface CancelIntent : Intent
        data object OnCancelClicked : CancelIntent
        data class OnCancelReasonChanged(val text: String) : CancelIntent
        data object OnCancelConfirmed : CancelIntent
        data object OnCancelDismissed : CancelIntent

        /** The learner's note for the coach. */
        sealed interface NoteIntent : Intent
        data object OnChangeNoteClicked : NoteIntent
        data class OnNoteChanged(val text: String) : NoteIntent
        data object OnNoteSaved : NoteIntent
        data object OnNoteDismissed : NoteIntent

        data object OnBackClicked : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data class NavigateToChat(val threadId: String, val rate: Boolean = false, val draft: String = "") : Effect
        data class NavigateToBookSession(val coachId: String, val startsAtEpochMs: Long? = null) : Effect
        data class NavigateToLearner(val threadId: String, val name: String) : Effect
        data object NavigateToSessionHours : Effect
        data class NavigateToSummary(val bookingId: String) : Effect
        data class NavigateToPractice(val threadId: String) : Effect
        data class NavigateToSuggestTime(val threadId: String, val coachId: String, val name: String) : Effect
        data class NavigateToMoveSession(val bookingId: String) : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
