package com.example.coach.core.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.PlatformImeOptions

/**
 * Hands the code from the next text message to [onCode], where the platform lets an app ask for it.
 *
 * Android asks the person once per message whether this app may read it. iOS has no such call: its
 * keyboard offers the code instead, see [oneTimeCodeImeOptions].
 *
 * @param request Changes with every code that is asked for, to wait for a new message.
 */
@Composable
expect fun SmsCodeEffect(request: Int, onCode: (String) -> Unit)

/**
 * Makes the iOS keyboard offer the code from a text message. Compose passes a field's autofill
 * content type on to Android only.
 */
expect fun oneTimeCodeImeOptions(): PlatformImeOptions?

/** Makes the iOS keyboard offer the person's own number. */
expect fun phoneNumberImeOptions(): PlatformImeOptions?
