package com.example.coach.feature.sendinterest

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachCheckbox
import com.example.coach.designsystem.components.CoachConfirmDialog
import com.example.coach.designsystem.components.CoachCounterTextField
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme

/**
 * Stateless "Send Interest" (lead-capture) screen.
 *
 * Receives [state] and routes all UI events through [onIntent] — no local state,
 * no navigation logic.
 *
 * NOTE: [CoachFilterChip] and [CoachCounterTextField] are built in a parallel
 * workstream and imported here by agreed signature; the integrator resolves any
 * drift between declaration and implementation.
 */
@Composable
fun SendInterestScreen(
    state: SendInterestContract.State,
    onIntent: (SendInterestContract.Intent) -> Unit
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.shouldHandleBack,
        onBackCompleted = { onIntent(SendInterestContract.Intent.OnBackClicked) }
    )
    if (state.isConfirmingDiscard) {
        CoachConfirmDialog(
            title = "Leave without sending?",
            message = "Your message will be lost.",
            confirmText = "Leave",
            dismissText = "Stay",
            onConfirm = { onIntent(SendInterestContract.Intent.OnDiscardConfirmed) },
            onDismiss = { onIntent(SendInterestContract.Intent.OnDiscardDismissed) }
        )
    }

    CoachBaseScreen(
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(SendInterestContract.Intent.OnRetryClicked) },
        topBar = {
            CoachTopBar(
                title = if (state.coachName.isBlank()) "Send a message" else "Message ${state.coachName}",
                onBack = { onIntent(SendInterestContract.Intent.OnBackClicked) }.takeUnless { state.isSubmitting }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // ── Scrollable body ──────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // Form card — white on soft background
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = CoachTheme.colors.surfacePrimary,
                    shape = CoachTheme.shapes.large,
                    shadowElevation = 2.dp,
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(CoachTheme.spacing.medium),
                        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
                    ) {
                        // "What is it about? *" label
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "What is it about? ",
                                style = CoachTheme.typography.labelMedium,
                                color = CoachTheme.colors.textPrimary
                            )
                            Text(
                                text = "*",
                                style = CoachTheme.typography.labelMedium,
                                color = CoachTheme.colors.feedbackError
                            )
                        }

                        // Horizontal single-select chip row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
                        ) {
                            state.availableServices.forEach { service ->
                                CoachFilterChip(
                                    label = service,
                                    selected = service == state.selectedService,
                                    onClick = {
                                        onIntent(SendInterestContract.Intent.OnServiceSelected(service))
                                    }
                                )
                            }
                        }

                        // "Message *" label
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Message ",
                                style = CoachTheme.typography.labelMedium,
                                color = CoachTheme.colors.textPrimary
                            )
                            Text(
                                text = "*",
                                style = CoachTheme.typography.labelMedium,
                                color = CoachTheme.colors.feedbackError
                            )
                        }

                        // Counter text field — multi-line with remaining-chars counter
                        CoachCounterTextField(
                            value = state.message,
                            onValueChange = { text ->
                                onIntent(SendInterestContract.Intent.OnMessageChanged(text))
                            },
                            maxLength = MAX_MESSAGE_LENGTH,
                            placeholder = "Your level, your goal, or a question",
                            minLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (state.message.isEmpty()) MessageOpeners(onIntent)
                    }
                }

                Spacer(Modifier.height(CoachTheme.spacing.medium))
            }

            // ── Sticky bottom ────────────────────────────────────────────────
            HorizontalDivider(
                color = CoachTheme.colors.divider,
                thickness = 1.dp
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = CoachTheme.spacing.medium),
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
            ) {
                // Consent row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    CoachCheckbox(
                        checked = state.consentGiven,
                        onCheckedChange = { onIntent(SendInterestContract.Intent.OnConsentToggled) }
                    )
                    Spacer(Modifier.width(CoachTheme.spacing.small))
                    Text(
                        text = "I authorize sharing my contact number and email with the coach for future correspondence",
                        style = CoachTheme.typography.bodyMedium,
                        color = CoachTheme.colors.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Full-width submit button — disabled until canSubmit, spinner when submitting
                CoachButton(
                    text = "Send message",
                    onClick = { onIntent(SendInterestContract.Intent.OnSubmitClicked) },
                    enabled = state.canSubmit,
                    loading = state.isSubmitting,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** First lines for someone who doesn't know what to write. They fill in the text field, to be finished there. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MessageOpeners(onIntent: (SendInterestContract.Intent) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
    ) {
        listOf(
            "Hi! I'm a beginner. Where do we start?",
            "Hi! Do you offer a trial session?",
            "Hi! Which days are you free?"
        ).forEach { opener ->
            CoachFilterChip(
                label = opener,
                selected = false,
                onClick = { onIntent(SendInterestContract.Intent.OnMessageChanged(opener)) }
            )
        }
    }
}
