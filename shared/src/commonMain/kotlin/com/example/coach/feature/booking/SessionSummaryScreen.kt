package com.example.coach.feature.booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.coach.core.time.startLabel
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachConfirmDialog
import com.example.coach.designsystem.components.CoachCounterTextField
import com.example.coach.designsystem.components.CoachStickyBottomBar
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme
import kotlinx.datetime.TimeZone

@Composable
fun SessionSummaryScreen(
    state: SessionSummaryContract.State,
    onIntent: (SessionSummaryContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.hasUnsavedChanges || state.isSaving,
        onBackCompleted = { onIntent(SessionSummaryContract.Intent.OnBackClicked) }
    )

    CoachBaseScreen(
        modifier = modifier,
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(SessionSummaryContract.Intent.OnRetryClicked) },
        topBar = {
            CoachTopBar(
                title = "Session summary",
                onBack = { onIntent(SessionSummaryContract.Intent.OnBackClicked) }.takeUnless { state.isSaving }
            )
        }
    ) { padding ->
        val booking = state.booking ?: return@CoachBaseScreen
        val firstName = booking.coacheeName.substringBefore(' ').ifBlank { "Your coachee" }
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(padding),
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
            ) {
                SecondaryText(
                    "${booking.coacheeName.ifBlank {
                        "Coachee"
                    }}, ${booking.startsAtEpochMs.startLabel(TimeZone.currentSystemDefault())}"
                )
                CoachCounterTextField(
                    value = state.summary,
                    onValueChange = { onIntent(SessionSummaryContract.Intent.OnSummaryChanged(it)) },
                    maxLength = MAX_SUMMARY_LENGTH,
                    label = "What you did, and what to practise",
                    placeholder = "For example: worked on the serve. Until next time, 20 serves a day.",
                    minLines = 8,
                    enabled = !state.isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                SecondaryText("$firstName can read this on the session, and gets a notification the first time.")
                if (state.canPractise) {
                    CoachButton(
                        text = "Save and add practice tasks",
                        onClick = { onIntent(SessionSummaryContract.Intent.OnSaveAndPractiseClicked) },
                        enabled = state.canSave,
                        variant = CoachButtonVariant.Outlined,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            CoachStickyBottomBar {
                CoachButton(
                    text = "Save",
                    onClick = { onIntent(SessionSummaryContract.Intent.OnSaveClicked) },
                    enabled = state.canSave,
                    loading = state.isSaving,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (state.isConfirmingDiscard) {
        CoachConfirmDialog(
            title = "Discard changes?",
            message = "What you wrote here hasn't been saved.",
            confirmText = "Discard",
            dismissText = "Keep editing",
            onConfirm = { onIntent(SessionSummaryContract.Intent.OnDiscardConfirmed) },
            onDismiss = { onIntent(SessionSummaryContract.Intent.OnDiscardDismissed) }
        )
    }
}
