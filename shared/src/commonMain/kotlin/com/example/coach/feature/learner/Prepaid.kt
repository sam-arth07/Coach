package com.example.coach.feature.learner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Plus
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachConfirmDialog
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.theme.CoachTheme

/** How many sessions the learner has paid for and not booked yet. */
@Composable
internal fun PrepaidCard(sessions: Int, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    CoachCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .clickable(enabled = enabled, onClickLabel = "Change the number", onClick = onClick)
                .padding(CoachTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (sessions > 0) prepaidLabel(sessions) else "Prepaid sessions",
                    style = CoachTheme.typography.titleMedium,
                    color = CoachTheme.colors.textPrimary
                )
                Text(
                    text = if (sessions > 0) {
                        "Each session they book uses one up"
                    } else {
                        "Count the ones they paid for in advance"
                    },
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
            }
            Icon(imageVector = Lucide.ChevronRight, contentDescription = null, tint = CoachTheme.colors.textSecondary)
        }
    }
}

@Composable
internal fun PrepaidDialog(edit: LearnerContract.PrepaidEdit, name: String, onIntent: (LearnerContract.Intent) -> Unit) {
    val firstName = name.trim().substringBefore(' ').ifEmpty { "Your coachee" }
    CoachConfirmDialog(
        title = "Prepaid sessions left",
        message = "Those they have paid for and not booked yet. The next ones they book are marked as paid. " +
            "$firstName gets a message with the number.",
        confirmText = "Save",
        dismissText = "Cancel",
        onConfirm = { onIntent(LearnerContract.Intent.OnPrepaidConfirmed) },
        onDismiss = { onIntent(LearnerContract.Intent.OnPrepaidDismissed) },
        isConfirming = edit.isSaving
    ) {
        PrepaidStepper(edit.sessions, onChange = { onIntent(LearnerContract.Intent.OnPrepaidChanged(it)) })
        edit.error?.let {
            Text(text = it, style = CoachTheme.typography.bodyMedium, color = CoachTheme.colors.textError)
        }
    }
}

@Composable
internal fun PrepaidStepper(sessions: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton(Lucide.Minus, "One less", enabled = sessions > 0, onClick = { onChange(sessions - 1) })
            Text(
                text = "$sessions",
                style = CoachTheme.typography.headlineMedium,
                color = CoachTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 72.dp).semantics { liveRegion = LiveRegionMode.Polite }
            )
            StepButton(Lucide.Plus, "One more", enabled = true, onClick = { onChange(sessions + 1) })
        }
        // What is usually sold at once.
        Row(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
            listOf(4, 8, 10).forEach { count ->
                CoachFilterChip(label = "+$count", selected = false, onClick = { onChange(sessions + count) })
            }
        }
    }
}

@Composable
private fun StepButton(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) CoachTheme.colors.textPrimary else CoachTheme.colors.textDisabled
        )
    }
}
