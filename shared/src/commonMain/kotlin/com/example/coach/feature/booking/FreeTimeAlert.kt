package com.example.coach.feature.booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.coach.core.camera.rememberOpenAppSettings
import com.example.coach.core.push.rememberNotificationsBlocked
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.theme.CoachTheme

/** For a coach who can't be booked right now, so that the learner doesn't have to keep looking. */
@Composable
internal fun FreeTimeAlert(
    coachName: String,
    isOn: Boolean,
    isSaving: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val firstName = coachName.substringBefore(' ')
    val isBlocked = rememberNotificationsBlocked()
    val openSettings = rememberOpenAppSettings()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        SecondaryText(
            when {
                isOn && isBlocked -> "Notifications are off on this phone. Turn them on to hear when you can book $firstName."
                isOn -> "You'll get a notification once you can book $firstName."
                else -> "Times become free when others cancel or $firstName adds new ones."
            }
        )
        if (isOn && isBlocked) {
            CoachButton(text = "Open settings", onClick = openSettings, modifier = Modifier.fillMaxWidth())
        }
        CoachButton(
            text = if (isOn) "Don't tell me any more" else "Tell me when a time is free",
            onClick = onClick,
            loading = isSaving,
            variant = CoachButtonVariant.Outlined,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
