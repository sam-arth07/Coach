package com.example.coach.core.push

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.coach.core.camera.rememberOpenAppSettings
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachInlineButton
import com.example.coach.designsystem.theme.CoachTheme
import kmp.push.Push
import kotlinx.coroutines.launch

/** Whether the person turned notifications off for this app. Up to date when they come back from the settings. */
@Composable
fun rememberNotificationsBlocked(): Boolean {
    var isBlocked by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(Unit) {
        val check = scope.launch { isBlocked = Push.isBlocked() }
        onPauseOrDispose { check.cancel() }
    }
    return isBlocked
}

/** Until the app is started again, so that nobody is asked on every visit. */
private var isDismissed by mutableStateOf(false)

/** Tells someone with notifications turned off what they miss. Shows nothing otherwise. */
@Composable
fun NotificationsOffCard(modifier: Modifier = Modifier) {
    if (!rememberNotificationsBlocked() || isDismissed) return
    val openSettings = rememberOpenAppSettings()
    CoachCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(CoachTheme.spacing.medium)) {
            Text(
                text = "Notifications are off",
                style = CoachTheme.typography.titleMedium,
                color = CoachTheme.colors.textPrimary
            )
            Text(
                text = "You won't hear about new messages, bookings and sessions that are about to start.",
                style = CoachTheme.typography.bodyMedium,
                color = CoachTheme.colors.textSecondary
            )
            Row {
                CoachInlineButton(text = "Turn on in settings", onClick = openSettings)
                CoachButton(text = "Not now", onClick = { isDismissed = true }, variant = CoachButtonVariant.Text)
            }
        }
    }
}
