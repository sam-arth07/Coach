package com.example.coach.feature.reviews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Star
import com.example.coach.core.model.Review
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.components.CoachCounterTextField
import com.example.coach.designsystem.components.CoachEmptyState
import com.example.coach.designsystem.components.CoachInlineButton
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme

@Composable
fun MyReviewsScreen(
    state: MyReviewsContract.State,
    onIntent: (MyReviewsContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    CoachBaseScreen(
        modifier = modifier,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(MyReviewsContract.Intent.Load) },
        topBar = { CoachTopBar("My reviews", onBack = { onIntent(MyReviewsContract.Intent.OnBackClicked) }) }
    ) { padding ->
        val reviews = state.reviews ?: return@CoachBaseScreen
        if (reviews.isEmpty()) {
            CoachEmptyState(
                modifier = Modifier.fillMaxSize(),
                icon = Lucide.Star,
                title = "No reviews yet",
                message = "Coachees can rate you once you have a conversation. We ask them after their first session."
            )
            return@CoachBaseScreen
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
        ) {
            items(reviews, key = { it.id }) { review ->
                ReviewCard(review, onAnswer = { onIntent(MyReviewsContract.Intent.OnAnswerClicked(review)) })
            }
        }
    }

    state.answering?.let { ReplyDialog(it, state, onIntent) }
}

@Composable
private fun ReviewCard(review: Review, onAnswer: () -> Unit) {
    CoachCard(modifier = Modifier.fillMaxWidth(), variant = CoachCardVariant.Outlined) {
        Column(
            modifier = Modifier.padding(CoachTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            ReviewItem(review, replyTitle = "Your answer")
            CoachInlineButton(
                text = if (review.reply == null) "Answer" else "Change answer",
                onClick = onAnswer
            )
        }
    }
}

@Composable
private fun ReplyDialog(
    review: Review,
    state: MyReviewsContract.State,
    onIntent: (MyReviewsContract.Intent) -> Unit
) {
    AlertDialog(
        onDismissRequest = { onIntent(MyReviewsContract.Intent.OnReplyDismissed) },
        containerColor = CoachTheme.colors.surfacePrimary,
        shape = CoachTheme.shapes.large,
        title = {
            Text(
                text = "Answer ${review.coacheeName}",
                style = CoachTheme.typography.titleLarge,
                color = CoachTheme.colors.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
            ) {
                ReviewItem(review.copy(reply = null), replyTitle = "")
                CoachCounterTextField(
                    value = state.reply,
                    onValueChange = { onIntent(MyReviewsContract.Intent.OnReplyChanged(it)) },
                    maxLength = MAX_REVIEW_REPLY_LENGTH,
                    placeholder = "Say thanks, or tell your side",
                    minLines = 3,
                    enabled = !state.isSaving
                )
                Text(
                    text = state.replyError ?: "Everyone who opens your page can read this.",
                    style = CoachTheme.typography.bodyMedium,
                    color = if (state.replyError == null) {
                        CoachTheme.colors.textSecondary
                    } else {
                        CoachTheme.colors.feedbackError
                    }
                )
            }
        },
        confirmButton = {
            CoachButton(
                text = if (review.reply != null && state.reply.isBlank()) "Remove" else "Save",
                onClick = { onIntent(MyReviewsContract.Intent.OnReplySaved) },
                enabled = state.canSave,
                loading = state.isSaving
            )
        },
        dismissButton = {
            CoachButton(
                text = "Cancel",
                onClick = { onIntent(MyReviewsContract.Intent.OnReplyCancelled) },
                enabled = !state.isSaving,
                variant = CoachButtonVariant.Text
            )
        }
    )
}
