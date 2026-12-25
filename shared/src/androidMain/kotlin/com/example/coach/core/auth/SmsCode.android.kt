package com.example.coach.core.auth

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PlatformImeOptions
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.google.android.gms.auth.api.phone.SmsRetriever
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status

private const val TAG = "SmsCode"

/**
 * Uses Google's SMS User Consent API, which needs no permission and works with any text that has a
 * code in it. It listens for five minutes. Without Play services the code is typed as before.
 */
@Composable
actual fun SmsCodeEffect(request: Int, onCode: (String) -> Unit) {
    val context = LocalContext.current
    val latestOnCode by rememberUpdatedState(onCode)
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val message = result.data?.getStringExtra(SmsRetriever.EXTRA_SMS_MESSAGE)
        if (result.resultCode == Activity.RESULT_OK && message != null) {
            findOtpCode(message)?.let(latestOnCode)
        }
    }

    DisposableEffect(context, request) {
        val receiver = SmsConsentReceiver { intent ->
            try {
                consent.launch(intent)
            } catch (e: ActivityNotFoundException) {
                Log.w(TAG, "Can't ask to read the text message", e)
            }
        }
        // Only Play services holds the permission to send this broadcast.
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(SmsRetriever.SMS_RETRIEVED_ACTION),
            SmsRetriever.SEND_PERMISSION,
            null,
            ContextCompat.RECEIVER_EXPORTED
        )
        SmsRetriever.getClient(context).startSmsUserConsent(null)
        onDispose { context.unregisterReceiver(receiver) }
    }
}

private class SmsConsentReceiver(private val onConsentNeeded: (Intent) -> Unit) : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != SmsRetriever.SMS_RETRIEVED_ACTION) return
        val status = IntentCompat.getParcelableExtra(intent, SmsRetriever.EXTRA_STATUS, Status::class.java)
        if (status?.statusCode == CommonStatusCodes.SUCCESS) {
            IntentCompat.getParcelableExtra(intent, SmsRetriever.EXTRA_CONSENT_INTENT, Intent::class.java)
                ?.let(onConsentNeeded)
        }
    }
}

actual fun oneTimeCodeImeOptions(): PlatformImeOptions? = null

actual fun phoneNumberImeOptions(): PlatformImeOptions? = null
