package com.example.coach.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.components.*
import com.example.coach.designsystem.theme.CoachTheme

/**
 * Pixel-perfect implementation of the OTP Verification Screen.
 * Analysis based on image:
 * - Header: Centered logo and bold title.
 * - Subtitle: Dynamic instruction with phone number highlight.
 * - OTP Input: 6 individual rounded boxes.
 * - Timer: "Resend OTP in 00:XXs" footer text.
 * - Action: Primary action button "Verify OTP".
 */
@Composable
fun VerifyOtpScreen(
    state: VerifyOtpContract.State,
    onIntent: (VerifyOtpContract.Intent) -> Unit
) {
    CoachBaseScreen(
        isLoading = state.isLoading,
        error = state.error,
        onRetry = { onIntent(VerifyOtpContract.Intent.Refresh) }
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
                    // Mock Logo
                    Box(
                        modifier = Modifier
                            .size(160.dp)
                            .padding(bottom = CoachTheme.spacing.large),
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
                        text = "Verify Your Number",
                        style = CoachTheme.typography.headlineMedium,
                        color = CoachTheme.colors.textPrimary
                    )

                    Spacer(modifier = Modifier.height(CoachTheme.spacing.small))

                    Text(
                        text = "Enter your 6-digit OTP sent to\n${state.phoneNumber}",
                        style = CoachTheme.typography.bodyLarge,
                        color = CoachTheme.colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(CoachTheme.spacing.extraLarge))

                // OTP Input Section
                CoachOtpInput(
                    otp = state.otpCode,
                    onOtpChange = { onIntent(VerifyOtpContract.Intent.OnOtpChange(it)) }
                )

                Spacer(modifier = Modifier.height(CoachTheme.spacing.large))

                // Resend Timer Section
                Text(
                    text = state.timerText,
                    style = CoachTheme.typography.bodyLarge,
                    color = if (state.isResendEnabled) CoachTheme.colors.brandPrimary else CoachTheme.colors.textSecondary,
                    modifier = Modifier
                        .clickable(enabled = state.isResendEnabled) {
                            onIntent(VerifyOtpContract.Intent.OnResendClick)
                        }
                        .padding(CoachTheme.spacing.small)
                )
            }

            // Action Button
            CoachButton(
                text = "Verify OTP",
                onClick = { onIntent(VerifyOtpContract.Intent.OnVerifyClick) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = CoachTheme.spacing.large),
                enabled = state.isVerifyEnabled,
                loading = state.isLoading,
                variant = CoachButtonVariant.Filled
            )
        }
    }
}

/**
 * A custom, stateless OTP input component with 6 numeric boxes.
 * Strictly uses Design System tokens for styling.
 */
@Composable
private fun CoachOtpInput(
    otp: String,
    onOtpChange: (String) -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    BasicTextField(
        value = otp,
        // Lets the phone offer the code from the text message.
        modifier = Modifier
            .focusRequester(focusRequester)
            .semantics { contentType = ContentType.SmsOtpCode },
        onValueChange = {
            if (it.length <= 6) onOtpChange(it)
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        decorationBox = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                repeat(6) { index ->
                    val char = otp.getOrNull(index)?.toString() ?: ""

                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 56.dp)
                            .background(
                                color = CoachTheme.colors.surfacePrimary,
                                shape = CoachTheme.shapes.small
                            )
                            .border(
                                width = 1.dp,
                                color = if (index == otp.length) {
                                    CoachTheme.colors.brandPrimary
                                } else {
                                    CoachTheme.colors.inputBorder
                                },
                                shape = CoachTheme.shapes.small
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = char,
                            style = CoachTheme.typography.headlineMedium,
                            color = CoachTheme.colors.textPrimary
                        )
                    }
                }
            }
        }
    )
}
