package com.example.coach.core.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.text.input.PlatformImeOptions
import platform.UIKit.UITextContentTypeOneTimeCode
import platform.UIKit.UITextContentTypeTelephoneNumber

@Composable
actual fun SmsCodeEffect(request: Int, onCode: (String) -> Unit) = Unit

@OptIn(ExperimentalComposeUiApi::class)
actual fun oneTimeCodeImeOptions(): PlatformImeOptions? =
    PlatformImeOptions { textContentType(UITextContentTypeOneTimeCode) }

@OptIn(ExperimentalComposeUiApi::class)
actual fun phoneNumberImeOptions(): PlatformImeOptions? =
    PlatformImeOptions { textContentType(UITextContentTypeTelephoneNumber) }
