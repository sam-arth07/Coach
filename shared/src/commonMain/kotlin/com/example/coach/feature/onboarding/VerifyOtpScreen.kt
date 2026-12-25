package com.example.coach.feature.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.coach.core.auth.OTP_LENGTH
import com.example.coach.core.auth.SmsCodeEffect
import com.example.coach.core.auth.oneTimeCodeImeOptions
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachSuccessTick
import com.example.coach.designsystem.theme.CoachTheme
import kotlinx.coroutines.delay

/** Long enough to enjoy, short enough not to wait for. */
private const val CELEBRATION_MILLIS = 1_800L

/** The boxes turn green one after the other. */
private const val BOX_DELAY_MILLIS = 70

/**
 * The third step: the code from the text message. The phone fills it in where it can, the last
 * digit submits it, and a right code is celebrated before the app moves on by itself.
 */
@Composable
fun VerifyOtpScreen(
    state: VerifyOtpContract.State,
    onIntent: (VerifyOtpContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.isVerified) {
        CelebrationEffect(onEnd = { onIntent(VerifyOtpContract.Intent.OnCelebrationEnd) })
    } else {
        SmsCodeEffect(state.codeRequest) { onIntent(VerifyOtpContract.Intent.OnOtpChange(it)) }
    }
    // Signed in, or about to be, so back has nothing left to undo.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.isLoading || state.isVerified,
        onBackCompleted = { onIntent(VerifyOtpContract.Intent.OnBackClick) }
    )

    OnboardingStepScreen(
        step = OnboardingStep.Code,
        title = if (state.isVerified) "Number verified" else "Enter your code",
        subtitle = if (state.isVerified) "Nice, that was quick." else "Sent to ${state.phoneNumber}",
        onBack = { onIntent(VerifyOtpContract.Intent.OnBackClick) },
        modifier = modifier,
        isLoading = state.isLoading,
        isDone = state.isVerified,
        actions = {
            if (!state.isVerified) {
                CoachButton(
                    text = "Verify",
                    onClick = { onIntent(VerifyOtpContract.Intent.OnVerifyClick) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.isVerifyEnabled,
                    loading = state.isLoading
                )
            }
        }
    ) {
        OtpInput(
            otp = state.otpCode,
            isVerified = state.isVerified,
            onOtpChange = { onIntent(VerifyOtpContract.Intent.OnOtpChange(it)) }
        )
        if (state.isVerified) {
            Spacer(modifier = Modifier.height(CoachTheme.spacing.huge))
            CoachSuccessTick(
                description = "Done",
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        } else {
            CodeHelp(state = state, onResend = { onIntent(VerifyOtpContract.Intent.OnResendClick) })
        }
    }
}

@Composable
private fun CelebrationEffect(onEnd: () -> Unit) {
    val latestOnEnd by rememberUpdatedState(onEnd)
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        delay(CELEBRATION_MILLIS)
        latestOnEnd()
    }
}

@Composable
private fun ColumnScope.CodeHelp(state: VerifyOtpContract.State, onResend: () -> Unit) {
    Spacer(modifier = Modifier.height(CoachTheme.spacing.medium))
    Text(
        text = "Waiting for the text. It can take a few seconds.",
        style = CoachTheme.typography.bodyMedium,
        color = CoachTheme.colors.textSecondary
    )
    CoachButton(
        text = state.timerText,
        onClick = onResend,
        modifier = Modifier.align(Alignment.CenterHorizontally),
        enabled = state.isResendEnabled,
        variant = CoachButtonVariant.Text
    )
}

@Composable
private fun OtpInput(
    otp: String,
    isVerified: Boolean,
    onOtpChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (!isVerified) focusRequester.requestFocus() }

    BasicTextField(
        value = otp,
        onValueChange = onOtpChange,
        // Lets Android's autofill offer the code; the keyboard options do so on iOS.
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .semantics { contentType = ContentType.SmsOtpCode },
        // Turning it off puts the keyboard away, which makes room to celebrate.
        enabled = !isVerified,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            platformImeOptions = remember { oneTimeCodeImeOptions() }
        ),
        decorationBox = {
            Row(horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
                repeat(OTP_LENGTH) { index ->
                    OtpBox(
                        digit = otp.getOrNull(index),
                        isNext = index == otp.length,
                        isVerified = isVerified,
                        turnDelayMillis = index * BOX_DELAY_MILLIS,
                        modifier = Modifier.weight(1f).widthIn(max = 56.dp)
                    )
                }
            }
        }
    )
}

@Composable
private fun OtpBox(
    digit: Char?,
    isNext: Boolean,
    isVerified: Boolean,
    turnDelayMillis: Int,
    modifier: Modifier = Modifier
) {
    val colors = CoachTheme.colors
    val turn = tween<Color>(
        delayMillis = if (isVerified) turnDelayMillis else 0
    )
    val border by animateColorAsState(
        targetValue = when {
            isVerified -> colors.feedbackSuccess
            isNext -> colors.brandPrimary
            else -> colors.inputBorder
        },
        animationSpec = turn,
        label = "otp_border"
    )
    val text by animateColorAsState(
        targetValue = if (isVerified) colors.feedbackSuccess else colors.textPrimary,
        animationSpec = turn,
        label = "otp_text"
    )
    Box(
        modifier = modifier
            .height(56.dp)
            .background(colors.surfacePrimary, CoachTheme.shapes.medium)
            .border(if (isNext || isVerified) 2.dp else 1.dp, border, CoachTheme.shapes.medium),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = digit?.toString().orEmpty(),
            style = CoachTheme.typography.headlineMedium,
            color = text
        )
    }
}
