package com.example.coach.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachConfirmDialog
import com.example.coach.designsystem.components.CoachTopBar
import com.example.coach.designsystem.theme.CoachTheme

@Composable
fun DeleteAccountScreen(
    state: DeleteAccountContract.State,
    onIntent: (DeleteAccountContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.isDeleting,
        onBackCompleted = { onIntent(DeleteAccountContract.Intent.OnBackClicked) }
    )

    CoachBaseScreen(
        modifier = modifier,
        topBar = {
            CoachTopBar("Delete account", onBack = { onIntent(DeleteAccountContract.Intent.OnBackClicked) })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.large)
        ) {
            CoachCard(modifier = Modifier.fillMaxWidth()) {
                Explanation(
                    title = "This can't be undone",
                    text = "You can sign up again with the same number, but you start from zero.",
                    modifier = Modifier.padding(CoachTheme.spacing.medium)
                )
            }
            Explanation(
                title = "What is deleted",
                text = "Your profile, photos and phone number, as a learner and as a coach. " +
                    "Upcoming sessions are cancelled, and the other person gets a message."
            )
            Explanation(
                title = "What stays",
                text = "The people you talked to keep the chat, past sessions and your ratings. " +
                    "They see \"Deleted account\" instead of your name."
            )
            Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
                CoachButton(
                    text = "Delete my account",
                    onClick = { onIntent(DeleteAccountContract.Intent.OnDeleteClicked) },
                    modifier = Modifier.fillMaxWidth()
                )
                CoachButton(
                    text = "Keep my account",
                    onClick = { onIntent(DeleteAccountContract.Intent.OnBackClicked) },
                    variant = CoachButtonVariant.Outlined,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (state.isConfirming) {
            CoachConfirmDialog(
                title = "Delete your account?",
                message = "Your profile, photos and upcoming sessions are gone for good.",
                confirmText = "Delete account",
                dismissText = "Keep it",
                onConfirm = { onIntent(DeleteAccountContract.Intent.OnDeleteConfirmed) },
                onDismiss = { onIntent(DeleteAccountContract.Intent.OnDeleteDismissed) },
                isConfirming = state.isDeleting
            )
        }
    }
}

@Composable
private fun Explanation(title: String, text: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall)) {
        Text(text = title, style = CoachTheme.typography.titleMedium, color = CoachTheme.colors.textPrimary)
        Text(text = text, style = CoachTheme.typography.bodyMedium, color = CoachTheme.colors.textSecondary)
    }
}
