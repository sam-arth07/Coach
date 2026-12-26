package com.example.coach.feature.queries

import com.example.coach.core.model.QueryMessage
import com.example.coach.core.model.QueryThread
import com.example.coach.designsystem.components.CoachSnackbarType

/**
 * MVI contract for the Queries inbox screen, which serves both coach and coachee roles.
 * The same screen adapts based on [State.isCoachView]: coaches see inbound threads,
 * coachees see threads they initiated, and can rate and book from the chat.
 */
interface QueriesContract {

    /** A photo that was picked but not sent yet. Two are only equal if they are the same one. */
    class PhotoDraft(val jpeg: ByteArray)

    data class State(
        val isCoachView: Boolean = false,
        val threads: List<QueryThread> = emptyList(),
        val isLoading: Boolean = true,
        val error: String? = null,
        val selectedThread: QueryThread? = null,
        val messages: List<QueryMessage> = emptyList(),
        val isChatLoading: Boolean = false,
        /** When the learner's coming sessions with this coach start, to not offer them again. */
        val bookedTimes: Set<Long> = emptySet(),
        val draftMessage: String = "",
        val photoDraft: PhotoDraft? = null,
        val isSending: Boolean = false,
        /** The screen was opened for this chat, so leaving the chat leaves the screen. */
        val isOnlyChat: Boolean = false,
        val isRatingDialogOpen: Boolean = false,
        /** Whether there is an earlier review is not known yet. */
        val isRatingLoading: Boolean = false,
        /** Submitting replaces the learner's earlier review of this coach. */
        val isEditingReview: Boolean = false,
        val ratingValue: Int = 0,
        val ratingComment: String = "",
        val isSubmittingRating: Boolean = false
    ) {
        val canSend: Boolean get() = !isSending && (photoDraft != null || draftMessage.isNotBlank())
    }

    sealed interface Intent {
        /** With a [threadId] its chat opens as soon as it is there, and with [rate] the rating too. */
        data class Load(val threadId: String? = null, val rate: Boolean = false) : Intent

        /** From a tapped notification, while the inbox is already open. */
        data class OnChatRequested(val threadId: String) : Intent
        data object OnRetryClicked : Intent
        data class OnThreadClicked(val thread: QueryThread) : Intent
        data object OnChatDismissed : Intent

        /** Another screen covers this one. Following a chat marks it as read, so that has to wait. */
        data object OnHidden : Intent
        data class OnDraftChanged(val text: String) : Intent

        /** Null takes back the one picked before. */
        data class OnPhotoPicked(val jpeg: ByteArray?) : Intent
        data object OnSendClicked : Intent

        sealed interface RatingIntent : Intent
        data object OnRateNowClicked : RatingIntent
        data class OnRatingChanged(val rating: Int) : RatingIntent
        data class OnRatingCommentChanged(val comment: String) : RatingIntent
        data object OnRatingSubmitted : RatingIntent
        data object OnRatingDialogDismissed : RatingIntent

        /** Opens another screen. */
        sealed interface LeaveIntent : Intent
        data object OnFindCoachClicked : LeaveIntent

        /** @param startsAtEpochMs The time the coach suggested, null to pick one. */
        data class OnBookClicked(val startsAtEpochMs: Long? = null) : LeaveIntent
        data object OnSuggestTimeClicked : LeaveIntent
        data object OnNotesClicked : LeaveIntent
        data object OnBackClicked : LeaveIntent
    }

    sealed interface Effect {
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect

        data object NavigateToHome : Effect
        data class NavigateToBookSession(val coachId: String, val startsAtEpochMs: Long? = null) : Effect
        data class NavigateToSuggestTime(val threadId: String, val coachId: String, val name: String) : Effect
        data class NavigateToLearner(val threadId: String, val name: String) : Effect
        data object NavigateBack : Effect
    }
}
