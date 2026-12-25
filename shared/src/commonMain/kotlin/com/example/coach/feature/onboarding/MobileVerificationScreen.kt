package com.example.coach.feature.onboarding

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.components.*
import com.example.coach.designsystem.theme.CoachTheme

/**
 * Pixel-perfect implementation of the Mobile Verification Screen.
 * Analysis based on provided image:
 * - Header: Logo placeholder and center-aligned text.
 * - Input: Outlined field with leading emoji (flag).
 * - Row: Checkbox followed by terms and privacy links.
 * - Action: Primary filled button at the bottom.
 */
@Composable
fun MobileVerificationScreen(
    state: MobileVerificationContract.State,
    onIntent: (MobileVerificationContract.Intent) -> Unit
) {
    CoachBaseScreen(
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(MobileVerificationContract.Intent.Refresh) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = CoachTheme.spacing.large),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Scrolls when the keyboard leaves too little room; the button stays put.
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Logo & Title Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = CoachTheme.spacing.extraLarge),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Logo Section — loading is handled by CoachBaseScreen's overlay.
                    Box(
                        modifier = Modifier.size(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "COACH",
                            style = CoachTheme.typography.displayLarge,
                            color = CoachTheme.colors.textPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(CoachTheme.spacing.huge))

                    Text(
                        text = "Let's Get You Verified",
                        style = CoachTheme.typography.headlineMedium,
                        color = CoachTheme.colors.textPrimary
                    )

                    Spacer(modifier = Modifier.height(CoachTheme.spacing.small))

                    Text(
                        text = "Enter your mobile number\nto continue.",
                        style = CoachTheme.typography.bodyLarge,
                        color = CoachTheme.colors.textSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(CoachTheme.spacing.extraLarge))

                // Input Section
                CoachTextField(
                    value = state.mobileNumber,
                    onValueChange = { onIntent(MobileVerificationContract.Intent.OnMobileNumberChange(it)) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "Mobile Number",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    leadingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(start = 12.dp)
                                .clickable { onIntent(MobileVerificationContract.Intent.OnCountryClicked) }
                        ) {
                            Text(text = state.selectedCountry.flagEmoji, style = CoachTheme.typography.bodyLarge)
                            Spacer(Modifier.width(4.dp))
                            Text(text = state.selectedCountry.dialCode, style = CoachTheme.typography.bodyLarge)
                            Spacer(Modifier.width(8.dp))
                        }
                    }
                )

                if (state.isCountryPickerOpen) {
                    CountryPickerSheet(
                        selectedCountry = state.selectedCountry,
                        onSelect = { onIntent(MobileVerificationContract.Intent.OnCountrySelected(it)) },
                        onDismiss = { onIntent(MobileVerificationContract.Intent.OnCountryPickerDismissed) }
                    )
                }

                Spacer(modifier = Modifier.height(CoachTheme.spacing.large))

                // Checkbox Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoachCheckbox(
                        checked = state.isTermsAccepted,
                        onCheckedChange = { onIntent(MobileVerificationContract.Intent.OnTermsAcceptedChange(it)) }
                    )

                    Spacer(modifier = Modifier.width(CoachTheme.spacing.small))

                    val annotatedString = buildAnnotatedString {
                        append("I agree to the ")

                        pushStringAnnotation(tag = "TERMS", annotation = "terms")
                        withStyle(style = SpanStyle(color = CoachTheme.colors.brandPrimary)) {
                            append("Terms & Privacy Policy")
                        }
                        pop()
                    }

                    ClickableText(
                        text = annotatedString,
                        style = CoachTheme.typography.bodyMedium.copy(color = CoachTheme.colors.textPrimary),
                        onClick = { offset ->
                            annotatedString.getStringAnnotations(tag = "TERMS", start = offset, end = offset)
                                .firstOrNull()?.let {
                                    onIntent(MobileVerificationContract.Intent.OnTermsClick)
                                }
                        }
                    )
                }
            }

            // Action Button
            CoachButton(
                text = "Send OTP",
                onClick = { onIntent(MobileVerificationContract.Intent.OnSendOtpClick) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = CoachTheme.spacing.large),
                enabled = state.isSendOtpEnabled,
                loading = state.isLoading,
                variant = CoachButtonVariant.Filled
            )
        }
    }
}
