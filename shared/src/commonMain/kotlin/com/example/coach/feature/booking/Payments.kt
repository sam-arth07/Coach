package com.example.coach.feature.booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.example.coach.core.model.Earnings
import com.example.coach.core.model.inRupees
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.components.CoachSwitch
import com.example.coach.designsystem.theme.CoachTheme

/** The coach's note that they got the money. The learner sees it too. */
@Composable
internal fun PaidSwitch(state: SessionDetailContract.State, onIntent: (SessionDetailContract.Intent) -> Unit) {
    val onChange = { paid: Boolean -> onIntent(SessionDetailContract.Intent.OnPaidChanged(paid)) }
    CoachCard(modifier = Modifier.fillMaxWidth(), variant = CoachCardVariant.Outlined) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(state.isPaid, enabled = state.savingPaid == null, role = Role.Switch, onValueChange = onChange)
                .padding(CoachTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "I got the money",
                    style = CoachTheme.typography.titleMedium,
                    color = CoachTheme.colors.textPrimary
                )
                SecondaryText("A note for the two of you. The app doesn't check payments.")
            }
            // The row says and does the same.
            CoachSwitch(
                checked = state.isPaid,
                onCheckedChange = onChange,
                enabled = state.savingPaid == null,
                modifier = Modifier.clearAndSetSemantics {}
            )
        }
    }
}

/** What the coach's sessions come to, with the unpaid ones a tap away. */
@Composable
internal fun EarningsSummary(earnings: Earnings, modifier: Modifier = Modifier) {
    CoachCard(modifier = modifier.fillMaxWidth(), variant = CoachCardVariant.Filled) {
        Column(
            modifier = Modifier.padding(CoachTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall)
        ) {
            Text(
                text = "This month: ${earnings.monthAmount.inRupees()}",
                style = CoachTheme.typography.titleMedium,
                color = CoachTheme.colors.textPrimary
            )
            SecondaryText("For ${sessionCount(earnings.monthSessions)} that took place")
            if (earnings.unpaidSessions > 0) {
                Text(
                    text = "${earnings.unpaidAmount.inRupees()} not marked as paid, for ${sessionCount(earnings.unpaidSessions)}",
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textPrimary
                )
            }
        }
    }
}

@Composable
internal fun PastFilter(state: SessionsContract.State, onIntent: (SessionsContract.Intent) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        CoachFilterChip(
            label = "All",
            selected = !state.isUnpaidOnly,
            onClick = { onIntent(SessionsContract.Intent.OnUnpaidOnlyChanged(false)) }
        )
        CoachFilterChip(
            label = "Not paid yet · ${state.earnings?.unpaidSessions ?: 0}",
            selected = state.isUnpaidOnly,
            onClick = { onIntent(SessionsContract.Intent.OnUnpaidOnlyChanged(true)) }
        )
    }
}

private fun sessionCount(count: Int) = if (count == 1) "1 session" else "$count sessions"
