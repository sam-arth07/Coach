package com.example.coach.feature.queries

import com.example.coach.core.model.QueryMessage
import com.example.coach.core.model.QueryThread
import com.example.coach.core.model.isWith
import com.example.coach.designsystem.components.CoachSnackbarType

private const val MIN_TO_SEARCH = 6

/**
 * MVI contract for the Queries inbox screen, which serves both coach and coachee roles.
 * The same screen adapts based on [State.isCoachView]: coaches see inbound threads,
 * coachees see threads they initiated, and can rate and book from the chat.
 */
interface QueriesContract {

    /** A photo that was picked but not sent yet. Two are only equal if they are the same one. */
    class PhotoDraft(val jpeg: ByteArray)

    /** The suggested time that the coach is about to take back. */
    data class TakingBack(val startsAtEpochMs: Long, val messageId: String, val isSending: Boolean = false)

    data class State(
        val isCoachView: Boolean = false,
        val threads: List<QueryThread> = emptyList(),
        /** What to look for in the names. */
        val query: String = "",
        /** What the backend found last, for conversations that are too old for [threads]. */
        val found: List<QueryThread> = emptyList(),
        val isSearching: Boolean = false,
        /** The backend couldn't be asked, so older conversations may be missing. */
        val isSearchFailed: Boolean = false,
        val isLoading: Boolean = true,
        /** [threads] are the few this phone kept from earlier. */
        val isSaved: Boolean = false,
        /** And the newest couldn't be loaded. */
        val isOutOfDate: Boolean = false,
        val error: String? = null,
        val selectedThread: QueryThread? = null,
        val messages: List<QueryMessage> = emptyList(),
        val isChatLoading: Boolean = false,
        /** When the coming sessions of these two start, to not offer them again. */
        val bookedTimes: Set<Long> = emptySet(),
        /** The messages whose suggested time the backend says is no longer open. */
        val closedSuggestions: Set<String> = emptySet(),
        val takingBack: TakingBack? = null,
        val draftMessage: String = "",
        /** What was typed in each chat and not sent, by its id. */
        val drafts: Map<String, String> = emptyMap(),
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
        /** With fewer than this, everyone is found at a glance. */
        val canSearch: Boolean get() = threads.size >= MIN_TO_SEARCH || query.isNotEmpty()

        /** All of them, or while searching those that match, which the ones on the phone do at once. */
        val shownThreads: List<QueryThread> = query.trim().let { name ->
            if (name.isEmpty()) {
                threads
            } else {
                (threads + found).distinctBy { it.id }.filter { it.isWith(name, isCoachView) }
            }
        }

        val hasDraft: Boolean get() = photoDraft != null || draftMessage.isNotBlank()
        val canSend: Boolean get() = !isSending && hasDraft
    }

    sealed interface Intent {
        /** With a [threadId] its chat opens as soon as it is there, with [rate] the rating too, and [draft] typed in. */
        data class Load(
            val threadId: String? = null,
            val rate: Boolean = false,
            val draft: String = "",
            /** What was picked already, or 0. */
            val rating: Int = 0
        ) : Intent

        /** From a tapped notification, while the inbox is already open. */
        data class OnChatRequested(val threadId: String) : Intent
        data object OnRetryClicked : Intent
        data class OnQueryChanged(val query: String) : Intent
        data class OnThreadClicked(val thread: QueryThread) : Intent
        data object OnChatDismissed : Intent

        /** Another screen covers this one. Following a chat marks it as read, so that has to wait. */
        data object OnHidden : Intent
        data class OnDraftChanged(val text: String) : Intent

        /** Null takes back the one picked before. */
        data class OnPhotoPicked(val jpeg: ByteArray?) : Intent
        data object OnSendClicked : Intent

        /** The coach takes back a time they suggested. */
        sealed interface TakeBackIntent : Intent
        data class OnTakeBackClicked(val startsAtEpochMs: Long, val messageId: String) : TakeBackIntent
        data object OnTakeBackConfirmed : TakeBackIntent
        data object OnTakeBackDismissed : TakeBackIntent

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

        /** The other person's name above the chat. */
        data object OnPersonClicked : LeaveIntent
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
        data class NavigateToCoach(val coachId: String) : Effect
        data class NavigateToLearner(val threadId: String, val name: String, val accountDeleted: Boolean) : Effect
        data object NavigateBack : Effect
    }
}
