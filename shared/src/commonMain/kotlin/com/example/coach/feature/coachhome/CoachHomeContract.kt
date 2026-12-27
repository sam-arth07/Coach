package com.example.coach.feature.coachhome

import com.example.coach.core.model.Booking
import com.example.coach.core.model.CoachProfile
import com.example.coach.core.model.ProfileSection
import com.example.coach.core.model.Progress
import com.example.coach.core.model.QueryThread
import com.example.coach.core.model.ThreadStats
import com.example.coach.designsystem.components.CoachSnackbarType

/**
 * MVI Contract for the Coach Home Screen (trainer-side dashboard,
 * centered on profile completion until the profile is 100% done).
 */
interface CoachHomeContract {
    data class State(
        /** Until it has loaded, the one this phone had last. */
        val profile: CoachProfile? = null,
        /** Null until they have loaded. */
        val stats: ThreadStats? = null,
        /** The next sessions. Null until they have loaded. */
        val sessions: List<Booking>? = null,
        val sessionsFailed: Boolean = false,
        /** Null until it has loaded, and before the first session. */
        val progress: Progress? = null,
        /** Conversations with something the coach hasn't read, latest first. */
        val unreadThreads: List<QueryThread> = emptyList(),
        /** Nothing to show yet, not even a [profile] from earlier. */
        val isLoading: Boolean = true,
        /** Why the newest [profile] isn't there. */
        val error: String? = null
    )

    sealed interface Intent {
        /** Only leads to another screen. */
        sealed interface Open : Intent

        data class OnChecklistItemClicked(val section: ProfileSection?) : Open
        data object OnProfileClicked : Open
        data object OnAvailabilityToggled : Intent
        data object OnChatsClicked : Open
        data class OnChatClicked(val threadId: String) : Open
        data object OnSessionHoursClicked : Open
        data object OnFreeTimesClicked : Open
        data object OnAddPlaceClicked : Open
        data class OnSessionClicked(val bookingId: String) : Open
        data object OnLearnersClicked : Open
        data object OnReviewsClicked : Open
        data object OnGalleryClicked : Open
        data object Refresh : Intent
    }

    sealed interface Effect {
        data class NavigateToEditProfile(val section: ProfileSection?) : Effect
        data object NavigateToCoachProfile : Effect
        data object NavigateToChats : Effect
        data class NavigateToChat(val threadId: String) : Effect

        /** @param atPlace To add the meeting link or address. */
        data class NavigateToSessionHours(val atPlace: Boolean = false) : Effect
        data object NavigateToSessionTimes : Effect
        data class NavigateToSession(val bookingId: String) : Effect
        data object NavigateToLearners : Effect
        data object NavigateToReviews : Effect
        data object NavigateToGallery : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
