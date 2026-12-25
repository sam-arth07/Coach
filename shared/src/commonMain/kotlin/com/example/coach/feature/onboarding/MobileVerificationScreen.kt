package com.example.coach.feature.onboarding

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withLink
import com.example.coach.core.auth.phoneNumberImeOptions
import com.example.coach.core.model.Country
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachCheckbox
import com.example.coach.designsystem.components.CoachTextField
import com.example.coach.designsystem.theme.CoachTheme

/** The second step: the phone number to send a code to. */
@Composable
fun MobileVerificationScreen(
    state: MobileVerificationContract.State,
    onIntent: (MobileVerificationContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    OnboardingStepScreen(
        step = OnboardingStep.Phone,
        title = "What's your number?",
        subtitle = "We'll text you a 6-digit code. No password to remember.",
        onBack = { onIntent(MobileVerificationContract.Intent.OnBackClick) },
        modifier = modifier,
        isLoading = state.isLoading,
        actions = {
            CoachButton(
                text = "Text me the code",
                onClick = { onIntent(MobileVerificationContract.Intent.OnSendOtpClick) },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.isSendOtpEnabled,
                loading = state.isLoading
            )
        }
    ) {
        PhoneNumberField(
            number = state.mobileNumber,
            country = state.selectedCountry,
            onNumberChange = { onIntent(MobileVerificationContract.Intent.OnMobileNumberChange(it)) },
            onCountryClick = { onIntent(MobileVerificationContract.Intent.OnCountryClicked) }
        )
        Spacer(modifier = Modifier.height(CoachTheme.spacing.medium))
        TermsRow(
            isAccepted = state.isTermsAccepted,
            onAcceptedChange = { onIntent(MobileVerificationContract.Intent.OnTermsAcceptedChange(it)) },
            onTermsClick = { onIntent(MobileVerificationContract.Intent.OnTermsClick) }
        )
        if (state.isCountryPickerOpen) {
            CountryPickerSheet(
                selectedCountry = state.selectedCountry,
                onSelect = { onIntent(MobileVerificationContract.Intent.OnCountrySelected(it)) },
                onDismiss = { onIntent(MobileVerificationContract.Intent.OnCountryPickerDismissed) }
            )
        }
    }
}

@Composable
private fun PhoneNumberField(
    number: String,
    country: Country,
    onNumberChange: (String) -> Unit,
    onCountryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    CoachTextField(
        value = number,
        onValueChange = onNumberChange,
        modifier = modifier.fillMaxWidth().focusRequester(focusRequester),
        placeholder = "Mobile number",
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Phone,
            platformImeOptions = remember { phoneNumberImeOptions() }
        ),
        leadingIcon = {
            Row(
                modifier = Modifier
                    .clickable(onClickLabel = "Change country", onClick = onCountryClick)
                    .padding(horizontal = CoachTheme.spacing.medium),
                horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = country.flagEmoji, style = CoachTheme.typography.bodyLarge)
                Text(
                    text = country.dialCode,
                    style = CoachTheme.typography.bodyLarge,
                    color = CoachTheme.colors.textPrimary
                )
            }
        }
    )
}

@Composable
private fun TermsRow(
    isAccepted: Boolean,
    onAcceptedChange: (Boolean) -> Unit,
    onTermsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val linkStyle = SpanStyle(color = CoachTheme.colors.brandPrimary, fontWeight = FontWeight.SemiBold)
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        CoachCheckbox(checked = isAccepted, onCheckedChange = onAcceptedChange)
        Text(
            text = buildAnnotatedString {
                append("I agree to the ")
                withLink(LinkAnnotation.Clickable("terms", TextLinkStyles(linkStyle)) { onTermsClick() }) {
                    append("Terms & Privacy Policy")
                }
            },
            modifier = Modifier.padding(start = CoachTheme.spacing.small),
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textPrimary
        )
    }
}
