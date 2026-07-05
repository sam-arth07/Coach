package com.example.coach.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Star
import com.example.coach.designsystem.theme.CoachTheme

/**
 * A star-rating widget with display and interactive modes.
 *
 * ## Display mode (`interactive = false`)
 * Renders a single star icon followed by the rating text — `"4.5"`, `"4.5 (12)"`, or
 * `"--"` when [rating] is null. The row always carries a fixed minimum width so a
 * caller's layout (e.g. a card grid) never collapses for unrated items.
 *
 * ## Interactive mode (`interactive = true`)
 * Renders five individually tappable stars. Stars up to the rounded [rating] value
 * are tinted [CoachColors.brandPrimary]; the rest are [CoachColors.textDisabled].
 * The caller owns the selected state and passes it back through [rating].
 *
 * @param rating Current rating value (0.0–5.0). Null means "not yet rated".
 * @param modifier Modifier for the outer row.
 * @param ratingCount Optional count shown in display mode as `"(n)"`.
 * @param interactive When true, renders five tappable stars instead of the compact display.
 * @param onRatingChanged Callback invoked with a value in 1..5 when a star is tapped.
 */
@Composable
fun CoachRatingStars(
    rating: Double?,
    modifier: Modifier = Modifier,
    ratingCount: Int? = null,
    interactive: Boolean = false,
    onRatingChanged: ((Int) -> Unit)? = null
) {
    val colors = CoachTheme.colors

    if (interactive) {
        val filledCount = rating?.toInt() ?: 0
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(5) { index ->
                val starNumber = index + 1
                val filled = starNumber <= filledCount
                Icon(
                    imageVector = Lucide.Star,
                    contentDescription = "$starNumber star${if (starNumber != 1) "s" else ""}",
                    tint = if (filled) colors.brandPrimary else colors.textDisabled,
                    modifier = Modifier
                        .size(24.dp)
                        .clickable(enabled = onRatingChanged != null) {
                            onRatingChanged?.invoke(starNumber)
                        }
                )
            }
        }
    } else {
        // Display mode: always-composed row with a fixed minimum width so the
        // caller's layout never collapses or shifts when rating is null.
        Row(
            modifier = modifier.widthIn(min = 72.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Lucide.Star,
                contentDescription = "Rating",
                tint = if (rating != null) colors.brandPrimary else colors.textDisabled,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(CoachTheme.spacing.extraSmall))
            Text(
                text = formatRating(rating, ratingCount),
                style = CoachTheme.typography.labelMedium,
                color = if (rating != null) colors.textPrimary else colors.textDisabled
            )
        }
    }
}

/**
 * Formats [rating] to at most one decimal place (drops trailing ".0") and
 * appends an optional parenthesised count. Returns `"--"` when [rating] is null.
 *
 * Uses only integer arithmetic to stay in commonMain without platform-specific
 * String.format APIs.
 */
private fun formatRating(rating: Double?, ratingCount: Int?): String {
    if (rating == null) return "--"
    val intPart = rating.toInt()
    val decPart = ((rating - intPart) * 10).toInt()
    val base = if (decPart == 0) "$intPart" else "$intPart.$decPart"
    return if (ratingCount != null) "$base ($ratingCount)" else base
}
