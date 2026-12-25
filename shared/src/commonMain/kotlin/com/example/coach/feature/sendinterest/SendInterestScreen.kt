package com.example.coach.feature.sendinterest

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Lucide
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachCheckbox
import com.example.coach.designsystem.components.CoachCounterTextField
import com.example.coach.designsystem.components.CoachFilterChip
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
    CoachBaseScreen(
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(SendInterestContract.Intent.OnRetryClicked) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = CoachTheme.spacing.small,
                        vertical = CoachTheme.spacing.extraSmall
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onIntent(SendInterestContract.Intent.OnBackClicked) }) {
                    Icon(
                        imageVector = Lucide.ArrowLeft,
                        contentDescription = "Back",
                        tint = CoachTheme.colors.textPrimary
                    )
                }
            }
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
                // Big friendly header (Playo style)
                Text(
                    text = "Hi! What's your query?",
                    style = CoachTheme.typography.headlineMedium,
                    color = CoachTheme.colors.textPrimary
                )

                Spacer(Modifier.height(CoachTheme.spacing.large))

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
                        // "Interested in *" label
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Interested in ",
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
                            maxLength = 200,
                            placeholder = "Send a message",
                            minLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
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
                    text = "SEND INTEREST",
                    onClick = { onIntent(SendInterestContract.Intent.OnSubmitClicked) },
                    enabled = state.canSubmit,
                    loading = state.isSubmitting,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
