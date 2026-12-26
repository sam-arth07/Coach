package com.example.coach.feature.reviews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.example.coach.core.model.Review
import com.example.coach.designsystem.components.CoachRatingStars
import com.example.coach.designsystem.theme.CoachTheme

/** Who rated a coach, how, and what the coach answered. [replyTitle] says whose answer it is. */
@Composable
internal fun ReviewItem(
    review: Review,
    replyTitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = review.coacheeName,
                style = CoachTheme.typography.labelMedium,
                color = CoachTheme.colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            CoachRatingStars(rating = review.rating.toDouble())
        }
        if (review.comment.isNotBlank()) {
            Text(
                text = review.comment,
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary
            )
        }
        review.reply?.let { Reply(title = replyTitle, text = it) }
    }
}

@Composable
private fun Reply(title: String, text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = CoachTheme.spacing.extraSmall)
            .clip(CoachTheme.shapes.medium)
            .background(CoachTheme.colors.surfaceSecondary)
            .padding(CoachTheme.spacing.small)
    ) {
        Text(
            text = title,
            style = CoachTheme.typography.labelMedium,
            color = CoachTheme.colors.textPrimary
        )
        Text(
            text = text,
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textSecondary
        )
    }
}
