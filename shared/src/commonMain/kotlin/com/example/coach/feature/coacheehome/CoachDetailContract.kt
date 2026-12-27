package com.example.coach.feature.coacheehome

import com.example.coach.core.model.Coach
import com.example.coach.core.model.Review
import com.example.coach.core.model.SessionPackage
import com.example.coach.designsystem.components.CoachSnackbarType

private const val FIRST_REVIEWS = 3

/**
 * MVI Contract for the Coach Detail Screen (Playo-style revamp).
 */
interface CoachDetailContract {
    data class State(
        val coach: Coach? = null,
        val categoryNames: List<String> = emptyList(),
        /** The first times at which the coach can be booked. Empty if they can't be, or it couldn't be loaded. */
        val freeTimes: List<Long> = emptyList(),
        /** They have session hours, so a time can become free. */
        val hasHours: Boolean = false,
        /** The learner gets a notification once there is a free time. */
        val isAlertOn: Boolean = false,
        val isSavingAlert: Boolean = false,
        /** The learner's conversation with this coach, if they have one. */
        val threadId: String? = null,
        val viewer: Viewer = Viewer.LEARNER,
        val savedIds: Set<String> = emptySet(),
        val isLoading: Boolean = false,
        val error: String? = null,
        val reviews: List<Review> = emptyList(),
        /** What the learner wrote about this coach, if anything. */
        val myReview: Review? = null,
        val areAllReviewsShown: Boolean = false,
        val heroPage: Int = 0,
        val isShareSheetOpen: Boolean = false
    ) {
        val isSaved: Boolean get() = coach?.id in savedIds

        /** The learner's own goes first, since a notification brings them here for the answer to it. Then the ones that say something. */
        private val sortedReviews: List<Review>
            get() = listOfNotNull(myReview) +
                reviews.filter { it.id != myReview?.id }.sortedByDescending { it.comment.isNotBlank() }

        /** The learner's own may be in the [newest] ones as well, for example with the coach's answer. */
        fun withReviews(newest: List<Review>): State =
            copy(reviews = newest, myReview = newest.find { it.id == myReview?.id } ?: myReview)

        /** A few at first, so that the rest of the page stays within reach. */
        val shownReviews: List<Review>
            get() = if (areAllReviewsShown) sortedReviews else sortedReviews.take(FIRST_REVIEWS)
        val hasMoreReviews: Boolean get() = shownReviews.size < sortedReviews.size

        val canBook: Boolean get() = coach?.acceptingRequests == true && freeTimes.isNotEmpty()

        /** A conversation that exists stays open, also when the coach takes nobody new. */
        val canWrite: Boolean get() = viewer == Viewer.LEARNER && (coach?.acceptingRequests == true || threadId != null)

        /** Fully booked or paused, and both can change. */
        val canAskForAlert: Boolean get() = viewer == Viewer.LEARNER && coach != null && hasHours && !canBook
    }

    /** Only a learner or a guest can book and write. */
    enum class Viewer { LEARNER, OTHER_COACH, OWNER }

    sealed interface Intent {
        /** Sent every time the page is shown, also when coming back to it. */
        data class Load(val coachId: String) : Intent

        /** @param startsAtEpochMs The free time that was tapped, if any. */
        data class OnBookClicked(val startsAtEpochMs: Long? = null) : Intent

        /** @param wanted The package they would like, if any. */
        data class OnMessageClicked(val wanted: SessionPackage? = null) : Intent
        data object OnAlertClicked : Intent
        data object OnSaveClicked : Intent
        data object OnAllReviewsClicked : Intent
        data class OnHeroPageChanged(val page: Int) : Intent

        sealed interface ShareIntent : Intent
        data object OnShareClicked : ShareIntent
        data object OnShareSheetDismissed : ShareIntent

        /** Clipboard is set by the Screen; VM shows "Link copied" snackbar. */
        data object OnCopyLinkClicked : ShareIntent

        /** Platform share is triggered by the Screen; VM closes sheet. */
        data object OnShareExternalClicked : ShareIntent

        data object OnBackClicked : Intent
        data object Refresh : Intent
    }

    sealed interface Effect {
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
        data object NavigateBack : Effect
        data class NavigateToSendInterest(val coachId: String, val draft: String = "") : Effect
        data class NavigateToBookSession(val coachId: String, val startsAtEpochMs: Long?) : Effect
        data class NavigateToChat(val threadId: String, val draft: String = "") : Effect

        /** Where a guest signs in. */
        data object NavigateToWelcome : Effect
    }
}
