package com.example.coach.feature.learner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.example.coach.core.model.Learner
import com.example.coach.core.time.startLabel
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachConfirmDialog
import com.example.coach.designsystem.components.CoachCounterTextField
import com.example.coach.designsystem.components.CoachStickyBottomBar
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme
import kotlinx.datetime.TimeZone

@Composable
fun LearnerScreen(
    name: String,
    state: LearnerContract.State,
    onIntent: (LearnerContract.Intent) -> Unit,
    modifier: Modifier = Modifier,
    isAccountDeleted: Boolean = false
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.hasUnsavedChanges || state.isSaving,
        onBackCompleted = { onIntent(LearnerContract.Intent.OnBackClicked) }
    )

    CoachBaseScreen(
        modifier = modifier,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(LearnerContract.Intent.OnRetryClicked) },
        topBar = {
            CoachTopBar(
                title = name.ifBlank { "Coachee" },
                onBack = { onIntent(LearnerContract.Intent.OnBackClicked) }.takeUnless { state.isSaving }
            )
        }
    ) { padding ->
        val learner = state.learner ?: return@CoachBaseScreen
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(padding),
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
            ) {
                if (learner.goal.isNotEmpty()) Goal(learner.goal)
                SessionsSoFar(learner)
                if (!isAccountDeleted) {
                    PrepaidCard(learner.prepaidSessions, { onIntent(LearnerContract.Intent.OnPrepaidClicked) }, enabled = !state.isSaving)
                    Practice(learner, onClick = { onIntent(LearnerContract.Intent.OnPracticeClicked) }, enabled = !state.isSaving)
                }
                CoachCounterTextField(
                    value = state.note,
                    onValueChange = { onIntent(LearnerContract.Intent.OnNoteChanged(it)) },
                    maxLength = MAX_LEARNER_NOTE_LENGTH,
                    label = "Your notes",
                    placeholder = "For example, their goal, or what to work on next time",
                    minLines = 6,
                    enabled = !state.isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Only you can see your notes.",
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
            }
            CoachStickyBottomBar {
                CoachButton(
                    text = "Save",
                    onClick = { onIntent(LearnerContract.Intent.OnSaveClicked) },
                    enabled = state.canSave,
                    loading = state.isSaving,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    state.prepaidEdit?.let { PrepaidDialog(it, name, onIntent) }
    if (state.isConfirmingDiscard) {
        CoachConfirmDialog(
            title = "Discard changes?",
            message = "What you wrote here hasn't been saved.",
            confirmText = "Discard",
            dismissText = "Keep editing",
            onConfirm = { onIntent(LearnerContract.Intent.OnDiscardConfirmed) },
            onDismiss = { onIntent(LearnerContract.Intent.OnDiscardDismissed) }
        )
    }
}

/** What the learner wrote in their profile. */
@Composable
private fun Goal(goal: String) {
    CoachCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(CoachTheme.spacing.medium)) {
            Text(
                text = "Their goal",
                style = CoachTheme.typography.titleMedium,
                color = CoachTheme.colors.textPrimary
            )
            Text(text = goal, style = CoachTheme.typography.bodyMedium, color = CoachTheme.colors.textPrimary)
        }
    }
}

/** Leads to what they have to do between sessions. */
@Composable
private fun Practice(learner: Learner, onClick: () -> Unit, enabled: Boolean) {
    CoachCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.clickable(enabled = enabled, onClick = onClick).padding(CoachTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = practiceLabel(learner.tasksToDo, learner.tasksDone) ?: "Practice",
                    style = CoachTheme.typography.titleMedium,
                    color = CoachTheme.colors.textPrimary
                )
                Text(
                    text = "Give them something to do until next time",
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
            }
            Icon(imageVector = Lucide.ChevronRight, contentDescription = null, tint = CoachTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun SessionsSoFar(learner: Learner) {
    CoachCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(CoachTheme.spacing.medium)) {
            Text(
                text = learner.sessionsLabel(),
                style = CoachTheme.typography.titleMedium,
                color = CoachTheme.colors.textPrimary
            )
            if (learner.lastSessionAtEpochMs != null) {
                Text(
                    text = "Last one: ${learner.lastSessionAtEpochMs.startLabel(TimeZone.currentSystemDefault())}",
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
            }
        }
    }
}

internal fun Learner.sessionsLabel(): String = when (sessionsDone) {
    0 -> "No sessions together yet"
    1 -> "1 session together"
    else -> "$sessionsDone sessions together"
}
