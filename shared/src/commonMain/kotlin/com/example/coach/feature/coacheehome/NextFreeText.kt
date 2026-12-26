package com.example.coach.feature.coacheehome

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.example.coach.core.time.nextFreeLabel
import com.example.coach.designsystem.theme.CoachTheme
import com.example.coach.feature.booking.currentMinute
import kotlinx.datetime.TimeZone

/**
 * When a coach can be booked next, as "Free tomorrow, 5:00 PM". Without a time there is nothing, or an
 * empty line if [isLineKept], for cards that have to be equally tall.
 */
@Composable
internal fun NextFreeText(startsAtEpochMs: Long?, modifier: Modifier = Modifier, isLineKept: Boolean = false) {
    val now by currentMinute()
    val label = nextFreeLabel(startsAtEpochMs, now, TimeZone.currentSystemDefault())
    if (label == null && !isLineKept) return
    Text(
        text = label.orEmpty(),
        style = CoachTheme.typography.labelMedium,
        color = CoachTheme.colors.brandPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}
