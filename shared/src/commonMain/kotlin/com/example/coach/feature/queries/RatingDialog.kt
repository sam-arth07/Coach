package com.example.coach.feature.queries

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCircularProgress
import com.example.coach.designsystem.components.CoachRatingStars
import com.example.coach.designsystem.components.CoachTextField
import com.example.coach.designsystem.theme.CoachTheme

/** The learner's review of a coach, new or changed. */
@Composable
internal fun RatingDialog(
    coachName: String,
    state: QueriesContract.State,
    onIntent: (QueriesContract.Intent.RatingIntent) -> Unit
) {
    AlertDialog(
        onDismissRequest = { onIntent(QueriesContract.Intent.OnRatingDialogDismissed) },
        containerColor = CoachTheme.colors.surfacePrimary,
        shape = CoachTheme.shapes.large,
        title = {
            Text(
                text = if (state.isEditingReview) "Update your review of $coachName" else "Rate $coachName",
                style = CoachTheme.typography.titleLarge,
                color = CoachTheme.colors.textPrimary
            )
        },
        text = {
            if (state.isRatingLoading) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CoachCircularProgress()
                }
                return@AlertDialog
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
            ) {
                CoachRatingStars(
                    rating = state.ratingValue.toDouble().takeIf { it > 0 },
                    interactive = true,
                    onRatingChanged = { onIntent(QueriesContract.Intent.OnRatingChanged(it)) }
                )
                CoachTextField(
                    value = state.ratingComment,
                    onValueChange = { onIntent(QueriesContract.Intent.OnRatingCommentChanged(it)) },
                    placeholder = "Leave a comment (optional)",
                    singleLine = false
                )
            }
        },
        confirmButton = {
            CoachButton(
                text = if (state.isEditingReview) "Update" else "Submit",
                onClick = { onIntent(QueriesContract.Intent.OnRatingSubmitted) },
                enabled = state.ratingValue >= 1 && !state.isSubmittingRating && !state.isRatingLoading,
                loading = state.isSubmittingRating
            )
        },
        dismissButton = {
            CoachButton(
                text = "Cancel",
                onClick = { onIntent(QueriesContract.Intent.OnRatingDialogDismissed) },
                enabled = !state.isSubmittingRating,
                variant = CoachButtonVariant.Text
            )
        }
    )
}
