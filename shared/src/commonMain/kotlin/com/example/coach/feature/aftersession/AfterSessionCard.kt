package com.example.coach.feature.aftersession

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.example.coach.core.model.Booking
import com.example.coach.core.model.inRupees
import com.example.coach.core.time.startLabel
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.components.CoachRatingStars
import com.example.coach.designsystem.theme.CoachTheme
import com.example.coach.feature.booking.SecondaryText
import com.example.coach.feature.booking.coachFirstName
import kotlinx.datetime.TimeZone

/** Asks about a session that just took place, while it is fresh. Empty without one. */
@Composable
internal fun AfterSessionCard(
    state: AfterSessionContract.State,
    onIntent: (AfterSessionContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    val session = state.session ?: return
    CoachCard(modifier = modifier.fillMaxWidth(), variant = CoachCardVariant.Outlined) {
        Column(
            modifier = Modifier.padding(CoachTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            Question(session, state.isCoachView, onIntent)
            if (state.isCoachView) {
                CoachActions(session, state.isSavingPaid, onIntent)
            } else {
                CoachRatingStars(
                    rating = null,
                    interactive = true,
                    onRatingChanged = { onIntent(AfterSessionContract.Intent.OnRated(it)) }
                )
            }
        }
    }
}

@Composable
private fun Question(session: Booking, isCoachView: Boolean, onIntent: (AfterSessionContract.Intent) -> Unit) {
    val coachee = session.coacheeName.trim().substringBefore(' ').ifEmpty { "your coachee" }
    Row(verticalAlignment = Alignment.Top) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClickLabel = "Open the session") { onIntent(AfterSessionContract.Intent.OnSessionClicked) },
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall)
        ) {
            Text(
                text = if (isCoachView) "How did it go with $coachee?" else "How was it with ${session.coachFirstName}?",
                style = CoachTheme.typography.titleMedium,
                color = CoachTheme.colors.textPrimary
            )
            SecondaryText(session.startsAtEpochMs.startLabel(TimeZone.currentSystemDefault()))
        }
        IconButton(onClick = { onIntent(AfterSessionContract.Intent.OnDismissed) }) {
            Icon(
                imageVector = Lucide.X,
                contentDescription = "Don't ask about this session",
                modifier = Modifier.size(20.dp),
                tint = CoachTheme.colors.textSecondary
            )
        }
    }
}

@Composable
private fun CoachActions(session: Booking, isSavingPaid: Boolean, onIntent: (AfterSessionContract.Intent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        CoachButton(
            text = "Write a summary",
            onClick = { onIntent(AfterSessionContract.Intent.OnSummaryClicked) },
            modifier = Modifier.fillMaxWidth()
        )
        CoachButton(
            text = if (session.paid) "Marked as paid" else "I got the ${session.price.toLong().inRupees()}",
            onClick = { onIntent(AfterSessionContract.Intent.OnPaidClicked) },
            modifier = Modifier.fillMaxWidth(),
            enabled = !session.paid,
            loading = isSavingPaid,
            variant = CoachButtonVariant.Outlined
        )
    }
}
