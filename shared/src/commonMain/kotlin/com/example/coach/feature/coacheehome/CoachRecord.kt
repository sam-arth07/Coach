package com.example.coach.feature.coacheehome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.example.coach.core.model.Coach
import com.example.coach.designsystem.components.CoachRatingStars
import com.example.coach.designsystem.theme.CoachTheme

/**
 * The rating and the sessions so far, for a coach in a list.
 *
 * @param isNarrow There is only room for one of them. The rating goes first, and sessions stand in for a missing one.
 */
@Composable
internal fun CoachRecord(coach: Coach, modifier: Modifier = Modifier, isNarrow: Boolean = false) {
    val sessions = coach.sessionsLabel()
    val isRated = coach.rating != null
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
    ) {
        if (isRated || sessions == null) CoachRatingStars(rating = coach.rating, ratingCount = coach.ratingCount)
        if (sessions != null && !(isNarrow && isRated)) {
            Text(
                text = if (isRated) sessions else "$sessions so far",
                style = CoachTheme.typography.labelMedium,
                color = CoachTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
