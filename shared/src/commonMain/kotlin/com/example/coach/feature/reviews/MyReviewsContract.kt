package com.example.coach.feature.reviews

import com.example.coach.core.model.Review

/** The reviews the signed-in coach received, and their answers. */
interface MyReviewsContract {
    data class State(
        val reviews: List<Review> = emptyList(),
        val isLoading: Boolean = true,
        val error: String? = null,
        /** The review being answered. Null while no answer is being written. */
        val answering: Review? = null,
        val reply: String = "",
        val replyError: String? = null,
        val isSaving: Boolean = false
    ) {
        val hasUnsavedReply: Boolean get() = answering != null && reply.trim() != answering.reply.orEmpty()

        val canSave: Boolean get() = hasUnsavedReply && !isSaving
    }

    sealed interface Intent {
        data object Load : Intent
        data class OnAnswerClicked(val review: Review) : Intent
        data class OnReplyChanged(val text: String) : Intent
        data object OnReplySaved : Intent
        data object OnReplyCancelled : Intent

        /** A tap beside the dialog, or back. */
        data object OnReplyDismissed : Intent
        data object OnBackClicked : Intent
    }

    sealed interface Effect {
        data object NavigateBack : Effect
    }
}
