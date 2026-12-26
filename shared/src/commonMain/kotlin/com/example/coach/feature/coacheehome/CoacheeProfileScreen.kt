package com.example.coach.feature.coacheehome

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Phone
import com.example.coach.core.model.MAX_GOAL_LENGTH
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachConfirmDialog
import com.example.coach.designsystem.components.CoachCounterTextField
import com.example.coach.designsystem.components.CoachProfilePhotoPicker
import com.example.coach.designsystem.components.CoachSignOutAction
import com.example.coach.designsystem.components.CoachTextField
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme

@Composable
fun CoacheeProfileScreen(
    state: CoacheeProfileContract.State,
    onIntent: (CoacheeProfileContract.Intent) -> Unit,
    isTab: Boolean
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.hasUnsavedChanges,
        onBackCompleted = { onIntent(CoacheeProfileContract.Intent.OnBackClicked) }
    )

    val accountActions = @Composable {
        CoachSignOutAction(
            isConfirming = state.isSignOutDialogOpen,
            isSigningOut = state.isSigningOut,
            onClick = { onIntent(CoacheeProfileContract.Intent.OnSignOutClicked) },
            onConfirm = { onIntent(CoacheeProfileContract.Intent.OnSignOutConfirmed) },
            onDismiss = { onIntent(CoacheeProfileContract.Intent.OnSignOutDismissed) }
        )
        CoachButton(
            text = "Delete account",
            onClick = { onIntent(CoacheeProfileContract.Intent.OnDeleteAccountClicked) },
            enabled = !state.isSigningOut,
            variant = CoachButtonVariant.Text,
            modifier = Modifier.fillMaxWidth()
        )
    }

    CoachBaseScreen(
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(CoacheeProfileContract.Intent.Retry) },
        errorActions = { accountActions() },
        topBar = {
            // Changes hide the tabs, so there has to be another way out.
            CoachTopBar(
                title = "My profile",
                onBack = { onIntent(CoacheeProfileContract.Intent.OnBackClicked) }
                    .takeUnless { isTab && !state.hasUnsavedChanges }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CoachProfilePhotoPicker(
                    photoRef = state.photoRef,
                    name = state.nameDraft.ifBlank { "You" },
                    isUploading = state.isUploadingPhoto,
                    onPick = { onIntent(CoacheeProfileContract.Intent.OnPhotoPicked(it)) }
                )

                state.phone?.let { phone ->
                    Spacer(Modifier.height(CoachTheme.spacing.small))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Lucide.Phone,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = CoachTheme.colors.textSecondary
                        )
                        Spacer(Modifier.width(CoachTheme.spacing.extraSmall))
                        Text(
                            // phone is already a full E.164 string (+<country><number>).
                            text = "$phone · verified",
                            style = CoachTheme.typography.bodyMedium,
                            color = CoachTheme.colors.textSecondary
                        )
                    }
                }

                Spacer(Modifier.height(CoachTheme.spacing.large))

                Text(
                    text = "Name",
                    style = CoachTheme.typography.labelMedium,
                    color = CoachTheme.colors.textPrimary,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(CoachTheme.spacing.extraSmall))
                CoachTextField(
                    value = state.nameDraft,
                    onValueChange = { onIntent(CoacheeProfileContract.Intent.OnNameChanged(it)) },
                    placeholder = "Your name"
                )

                Spacer(Modifier.height(CoachTheme.spacing.medium))

                Text(
                    text = "Location",
                    style = CoachTheme.typography.labelMedium,
                    color = CoachTheme.colors.textPrimary,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(CoachTheme.spacing.extraSmall))
                CoachTextField(
                    value = state.locationDraft,
                    onValueChange = { onIntent(CoacheeProfileContract.Intent.OnLocationChanged(it)) },
                    placeholder = "Where should we look for coaches?"
                )

                Spacer(Modifier.height(CoachTheme.spacing.medium))

                Text(
                    text = "My goal",
                    style = CoachTheme.typography.labelMedium,
                    color = CoachTheme.colors.textPrimary,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(CoachTheme.spacing.extraSmall))
                CoachCounterTextField(
                    value = state.goalDraft,
                    onValueChange = { onIntent(CoacheeProfileContract.Intent.OnGoalChanged(it)) },
                    maxLength = MAX_GOAL_LENGTH,
                    placeholder = "For example, play my first song by summer",
                    minLines = 2
                )
                Text(
                    text = "Coaches you chat with can read it, so they can prepare.",
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(CoachTheme.spacing.large))
                CoachButton(
                    text = "Become a coach",
                    onClick = { onIntent(CoacheeProfileContract.Intent.OnBecomeCoachClicked) },
                    // Leaving now would lose them.
                    enabled = !state.hasUnsavedChanges,
                    variant = CoachButtonVariant.Outlined,
                    modifier = Modifier.fillMaxWidth()
                )
                // The error screen has its own, and two would open two dialogs.
                if (state.error == null) accountActions()
            }

            // Takes the place of the tabs once there is something to save.
            if (state.hasUnsavedChanges) {
                CoachButton(
                    text = "Save",
                    onClick = { onIntent(CoacheeProfileContract.Intent.OnSaveClicked) },
                    enabled = state.canSave,
                    loading = state.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(vertical = CoachTheme.spacing.small)
                )
            }
        }

        if (state.isConfirmingDiscard) {
            CoachConfirmDialog(
                title = "Discard changes?",
                message = "What you changed here hasn't been saved.",
                confirmText = "Discard",
                dismissText = "Keep editing",
                onConfirm = { onIntent(CoacheeProfileContract.Intent.OnDiscardConfirmed) },
                onDismiss = { onIntent(CoacheeProfileContract.Intent.OnDiscardDismissed) }
            )
        }
    }
}
