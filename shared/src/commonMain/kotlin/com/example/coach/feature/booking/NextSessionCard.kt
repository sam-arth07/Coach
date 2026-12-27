package com.example.coach.feature.booking

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.example.coach.core.model.Booking
import com.example.coach.core.time.untilStartLabel
import com.example.coach.designsystem.components.CoachSnackbarManager
import com.example.coach.designsystem.components.CoachSnackbarType
import com.example.coach.designsystem.theme.CoachTheme
import kotlin.time.Clock
import kotlinx.coroutines.delay
import kotlinx.datetime.TimeZone

private const val MINUTE_MS = 60_000L

/** The session to get ready for, first thing on both home screens. */
@Composable
internal fun NextSessionCard(
    booking: Booking,
    isCoachView: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** It is from earlier, and the newest version couldn't be loaded. */
    isOutOfDate: Boolean = false
) {
    val now by currentMinute()
    val onCard = CoachTheme.colors.textOnPrimary
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CoachTheme.shapes.large)
            .background(CoachTheme.colors.brandPrimary)
            .clickable(onClick = onClick)
            .padding(CoachTheme.spacing.medium),
        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall)
            ) {
                Text(
                    text = "Next session",
                    style = CoachTheme.typography.labelSmall,
                    color = onCard.copy(alpha = 0.75f)
                )
                Text(
                    text = booking.untilStartLabel(now, TimeZone.currentSystemDefault()),
                    style = CoachTheme.typography.titleLarge,
                    color = onCard
                )
                Text(
                    text = "With ${booking.otherName(isCoachView).ifBlank { "a coachee" }} · " +
                        "${booking.minutes} minutes · ${booking.placeLabel()}",
                    style = CoachTheme.typography.bodyMedium,
                    color = onCard.copy(alpha = 0.75f)
                )
                if (isOutOfDate) {
                    Text(
                        text = "Couldn't load the latest, so it may have changed",
                        style = CoachTheme.typography.labelSmall,
                        color = onCard
                    )
                }
            }
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = null,
                tint = onCard,
                modifier = Modifier.size(20.dp)
            )
        }
        booking.wayThere(isCoachView, now)?.takeIf { booking.isNear(now) }?.let { WayThereButton(it) }
    }
}

/** In the opposite colors of the card it is on. */
@Composable
private fun WayThereButton(way: WayThere, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(CoachTheme.shapes.medium)
            .background(CoachTheme.colors.textOnPrimary)
            .clickable(role = Role.Button) {
                runCatching { uriHandler.openUri(way.link) }
                    .onFailure { CoachSnackbarManager.show("Couldn't open ${way.name}", CoachSnackbarType.Error) }
            }
            .padding(CoachTheme.spacing.small),
        contentAlignment = Alignment.Center
    ) {
        Text(text = way.action, style = CoachTheme.typography.labelMedium, color = CoachTheme.colors.brandPrimary)
    }
}

/** The time, again every minute. */
@Composable
internal fun currentMinute() = produceState(Clock.System.now().toEpochMilliseconds()) {
    while (true) {
        delay(MINUTE_MS - value % MINUTE_MS)
        value = Clock.System.now().toEpochMilliseconds()
    }
}
