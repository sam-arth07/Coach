package com.example.coach.feature.coachhome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.coach.core.model.ProfileSection
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachConfirmDialog
import com.example.coach.designsystem.components.CoachProfilePhotoPicker
import com.example.coach.designsystem.components.CoachTextField
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme

/**
 * The coach's profile: all of it in one form, or one step of the checklist at a time when the coach is
 * setting it up ([EditCoachProfileContract.State.section]).
 */
@Composable
fun EditCoachProfileScreen(
    state: EditCoachProfileContract.State,
    onIntent: (EditCoachProfileContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    // The system's back button or gesture asks as well, but keeps its animation
    // when there is nothing to lose.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.hasUnsavedChanges || state.isSaving,
        onBackCompleted = { onIntent(EditCoachProfileContract.Intent.OnBackClicked) }
    )

    CoachBaseScreen(
        modifier = modifier,
        // Also covers the form while it is being saved.
        isLoading = state.isLoading || state.isSaving,
        error = state.error,
        onRetry = { onIntent(EditCoachProfileContract.Intent.Retry) },
        topBar = {
            CoachTopBar(
                title = if (state.section == null) "Edit profile" else "Set up your profile",
                onBack = { onIntent(EditCoachProfileContract.Intent.OnBackClicked) },
                isBackEnabled = !state.isSaving
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (state.section == null) {
                WholeForm(state, onIntent, Modifier.weight(1f))
                CoachButton(
                    text = "Save profile",
                    onClick = { onIntent(EditCoachProfileContract.Intent.OnSaveClicked) },
                    enabled = state.canSave,
                    loading = state.isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                SetupStep(state.section, state, onIntent, Modifier.weight(1f))
                SetupButtons(state, onIntent)
            }
        }

        if (state.isConfirmingDiscard) {
            CoachConfirmDialog(
                title = "Discard changes?",
                message = "What you changed here hasn't been saved.",
                confirmText = "Discard",
                dismissText = "Keep editing",
                onConfirm = { onIntent(EditCoachProfileContract.Intent.OnDiscardConfirmed) },
                onDismiss = { onIntent(EditCoachProfileContract.Intent.OnDiscardDismissed) }
            )
        }
    }
}

@Composable
private fun WholeForm(
    state: EditCoachProfileContract.State,
    onIntent: (EditCoachProfileContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        CoachProfilePhotoPicker(
            photoRef = state.photoRef,
            name = state.name,
            isUploading = state.isUploadingProfilePhoto,
            onPick = { onIntent(EditCoachProfileContract.Intent.OnProfilePhotoPicked(it)) },
            modifier = Modifier.fillMaxWidth()
        )
        SectionTitle("Full name")
        CoachTextField(
            value = state.name,
            onValueChange = { onIntent(EditCoachProfileContract.Intent.OnNameChanged(it)) },
            placeholder = "Your name as coachees will see it"
        )
        beforeCertifications.forEach { section ->
            SectionDivider()
            ProfileSectionForm(section, state, onIntent)
        }
        SectionDivider()
        CertificationsSection(state, onIntent)
        SectionDivider()
        ProfileSectionForm(ProfileSection.SESSION_DAYS, state, onIntent)
        SectionDivider()
        AudienceSection(state, onIntent)
        SectionDivider()
        ClassFormatsSection(state, onIntent)
        Spacer(Modifier.height(CoachTheme.spacing.large))
    }
}

/** One thing to fill in, with how far the coach is above it. */
@Composable
private fun SetupStep(
    section: ProfileSection,
    state: EditCoachProfileContract.State,
    onIntent: (EditCoachProfileContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    val done = state.steps.count { it.done }
    // Each step starts at the top.
    key(section) {
        Column(
            modifier = modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
                StepsBar(done = done, total = state.steps.size)
                Text(
                    text = "$done of ${state.steps.size} done",
                    style = CoachTheme.typography.labelMedium,
                    color = CoachTheme.colors.textSecondary
                )
            }
            ProfileSectionForm(section, state, onIntent)
            section.hint()?.let {
                Text(text = it, style = CoachTheme.typography.bodyMedium, color = CoachTheme.colors.textSecondary)
            }
        }
    }
}

@Composable
private fun SetupButtons(
    state: EditCoachProfileContract.State,
    onIntent: (EditCoachProfileContract.Intent) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        CoachButton(
            text = "Save and continue",
            onClick = { onIntent(EditCoachProfileContract.Intent.OnSaveClicked) },
            enabled = state.canSave && state.hasUnsavedChanges,
            loading = state.isSaving,
            modifier = Modifier.fillMaxWidth()
        )
        CoachButton(
            text = "Skip for now",
            onClick = { onIntent(EditCoachProfileContract.Intent.OnSkipClicked) },
            variant = CoachButtonVariant.Text,
            // What was typed would be lost.
            enabled = !state.hasUnsavedChanges,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** The other ones say it in the form already. */
private fun ProfileSection.hint(): String? = when (this) {
    ProfileSection.PRICING -> "Coachees see it before they book. You can change it any time."
    ProfileSection.BIO -> "A few lines are enough. It's what coachees read first."
    ProfileSection.CATEGORIES -> "This is how the right coachees find you."
    ProfileSection.PACKAGES -> "Good for coachees who come every month."
    ProfileSection.AVAILABILITY -> "New coachees can only find you while this is on."
    else -> null
}

private val beforeCertifications = listOf(
    ProfileSection.PHOTOS,
    ProfileSection.BIO,
    ProfileSection.CATEGORIES,
    ProfileSection.EXPERIENCE,
    ProfileSection.PRICING,
    ProfileSection.DELIVERY_MODE,
    ProfileSection.AVAILABILITY,
    ProfileSection.PACKAGES
)
