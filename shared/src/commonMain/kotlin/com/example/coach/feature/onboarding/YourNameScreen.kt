package com.example.coach.feature.onboarding

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachTextField

/** The fourth step: what to call the person. */
@Composable
fun YourNameScreen(
    state: YourNameContract.State,
    onIntent: (YourNameContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    OnboardingStepScreen(
        step = OnboardingStep.Name,
        title = "What's your name?",
        subtitle = if (state.isCoach) {
            "Coachees see it on your page and when you write to them."
        } else {
            "Your coach sees it when you write to them or book a session."
        },
        onBack = { onIntent(YourNameContract.Intent.OnBackClicked) },
        modifier = modifier,
        isLoading = state.isSaving,
        actions = {
            CoachButton(
                text = "Continue",
                onClick = { onIntent(YourNameContract.Intent.OnContinueClicked) },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.canContinue,
                loading = state.isSaving
            )
        }
    ) {
        CoachTextField(
            value = state.name,
            onValueChange = { onIntent(YourNameContract.Intent.OnNameChanged(it)) },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .semantics { contentType = ContentType.PersonFullName },
            placeholder = "First and last name",
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done
            )
        )
    }
}
