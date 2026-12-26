package com.example.coach.feature.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.example.coach.core.model.PracticeTask
import com.example.coach.core.time.dateIn
import com.example.coach.core.time.dateLabel
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachConfetti
import com.example.coach.designsystem.components.CoachConfirmDialog
import com.example.coach.designsystem.components.CoachCounterTextField
import com.example.coach.designsystem.components.CoachEmptyState
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme
import kotlinx.datetime.TimeZone

@Composable
fun PracticeScreen(
    state: PracticeContract.State,
    onIntent: (PracticeContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.hasUnsavedChanges || state.isAdding,
        onBackCompleted = { onIntent(PracticeContract.Intent.OnBackClicked) }
    )

    CoachBaseScreen(
        modifier = modifier,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(PracticeContract.Intent.OnRetryClicked) },
        topBar = {
            CoachTopBar(
                title = "Practice",
                onBack = { onIntent(PracticeContract.Intent.OnBackClicked) }.takeUnless { state.isAdding }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            if (!state.isCoachView && state.tasks.isEmpty()) {
                CoachEmptyState(
                    modifier = Modifier.fillMaxSize(),
                    icon = Lucide.Dumbbell,
                    title = "Nothing to practise",
                    message = "What your coach gives you to do between sessions will appear here."
                )
            } else {
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)) {
                    if (state.isCoachView) NewTask(state, onIntent)
                    if (state.hasJustFinished) AllDone()
                    Tasks("To do", state.toDo, state.isCoachView, onIntent)
                    Tasks("Done", state.done, state.isCoachView, onIntent)
                }
            }
            if (state.hasJustFinished) CoachConfetti(Modifier.matchParentSize())
        }
    }

    Dialogs(state, onIntent)
}

@Composable
private fun NewTask(state: PracticeContract.State, onIntent: (PracticeContract.Intent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        CoachCounterTextField(
            value = state.draft,
            onValueChange = { onIntent(PracticeContract.Intent.OnDraftChanged(it)) },
            maxLength = MAX_TASK_LENGTH,
            label = "Something to do until next time",
            placeholder = "For example: scales, 10 minutes a day",
            enabled = !state.isAdding,
            modifier = Modifier.fillMaxWidth()
        )
        CoachButton(
            text = "Add",
            onClick = { onIntent(PracticeContract.Intent.OnAddClicked) },
            enabled = state.canAdd,
            loading = state.isAdding,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "Your coachee gets a notification and ticks off what they did. You hear when everything is done.",
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textSecondary
        )
        Spacer(Modifier.height(CoachTheme.spacing.medium))
    }
}

@Composable
private fun AllDone() {
    Column(modifier = Modifier.padding(bottom = CoachTheme.spacing.large)) {
        Text(text = "All done. Well done!", style = CoachTheme.typography.headlineMedium, color = CoachTheme.colors.textPrimary)
        Text(
            text = "Your coach can see it.",
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textSecondary
        )
    }
}

@Composable
private fun Tasks(
    title: String,
    tasks: List<PracticeTask>,
    isCoachView: Boolean,
    onIntent: (PracticeContract.Intent) -> Unit
) {
    if (tasks.isEmpty()) return
    Column(modifier = Modifier.padding(bottom = CoachTheme.spacing.large)) {
        Text(text = title, style = CoachTheme.typography.titleMedium, color = CoachTheme.colors.textPrimary)
        tasks.forEach { task ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                PracticeRow(
                    text = task.text,
                    isDone = task.isDone,
                    onDoneChange = { done: Boolean ->
                        onIntent(PracticeContract.Intent.OnDoneChanged(task.id, done))
                    }.takeUnless { isCoachView },
                    detail = task.doneAtEpochMs?.dateIn(TimeZone.currentSystemDefault())?.dateLabel(),
                    modifier = Modifier.weight(1f)
                )
                if (isCoachView) {
                    IconButton(onClick = { onIntent(PracticeContract.Intent.OnRemoveClicked(task)) }) {
                        Icon(
                            imageVector = Lucide.X,
                            contentDescription = "Remove ${task.text}",
                            tint = CoachTheme.colors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Dialogs(state: PracticeContract.State, onIntent: (PracticeContract.Intent) -> Unit) {
    state.removing?.let { task ->
        CoachConfirmDialog(
            title = "Remove this task?",
            message = task.text,
            confirmText = "Remove",
            dismissText = "Keep",
            onConfirm = { onIntent(PracticeContract.Intent.OnRemoveConfirmed) },
            onDismiss = { onIntent(PracticeContract.Intent.OnRemoveDismissed) },
            isConfirming = state.isRemoving
        )
    }
    if (state.isConfirmingDiscard) {
        CoachConfirmDialog(
            title = "Discard this task?",
            message = "You haven't added it yet.",
            confirmText = "Discard",
            dismissText = "Keep editing",
            onConfirm = { onIntent(PracticeContract.Intent.OnDiscardConfirmed) },
            onDismiss = { onIntent(PracticeContract.Intent.OnDiscardDismissed) }
        )
    }
}
