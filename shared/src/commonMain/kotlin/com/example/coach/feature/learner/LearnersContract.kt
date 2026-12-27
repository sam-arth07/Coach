package com.example.coach.feature.learner

import com.example.coach.core.model.ListedLearner
import com.example.coach.designsystem.components.CoachSnackbarType

/** Everyone the signed-in coach teaches or has taught. */
interface LearnersContract {
    data class State(
        /** Null until they have loaded. */
        val learners: List<ListedLearner>? = null,
        val total: Int = 0,
        val query: String = "",
        /** Whether there are enough of them for a search to help. */
        val canSearch: Boolean = false,
        val isLoadingMore: Boolean = false,
        val error: String? = null
    ) {
        val isLoading: Boolean get() = learners == null && error == null
        val hasMore: Boolean get() = learners.orEmpty().size < total
    }

    sealed interface Intent {
        /** Also when the coach comes back to it, because a note or a session may have changed. */
        data object OnShown : Intent
        data object OnRetryClicked : Intent
        data class OnQueryChanged(val query: String) : Intent
        data object OnShowMoreClicked : Intent
        data class OnLearnerClicked(val learner: ListedLearner) : Intent
        data class OnChatClicked(val learner: ListedLearner) : Intent

        /** Of someone who is away. */
        data class OnAskBackClicked(val learner: ListedLearner) : Intent
        data object OnBackClicked : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
        data class NavigateToLearner(val threadId: String, val name: String, val accountDeleted: Boolean) : Effect
        data class NavigateToChat(val threadId: String, val draft: String = "") : Effect
        data class ShowSnackbar(
            val message: String,
            val type: CoachSnackbarType = CoachSnackbarType.Info
        ) : Effect
    }
}
