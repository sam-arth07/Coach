package com.example.coach.feature.booking

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.coach.core.time.dateLabel
import com.example.coach.designsystem.components.CoachConfirmDialog
import com.example.coach.designsystem.components.CoachCounterTextField

/** Asks before a coach closes a day and cancels everything on it. */
@Composable
internal fun DayOffDialog(dayOff: SessionsContract.DayOff, reason: String, onIntent: (SessionsContract.Intent) -> Unit) {
    val everyone = if (dayOff.sessions == 1) "Your coachee gets" else "Everyone gets"
    CoachConfirmDialog(
        title = "Take ${dayOff.day.dateLabel()} off?",
        message = "This cancels ${sessionCount(dayOff.sessions)}, and nobody can book you that day. $everyone a message.",
        confirmText = "Take it off",
        dismissText = "Not now",
        onConfirm = { onIntent(SessionsContract.Intent.OnDayOffConfirmed) },
        onDismiss = { onIntent(SessionsContract.Intent.OnDayOffDismissed) },
        isConfirming = dayOff.isSaving
    ) {
        CoachCounterTextField(
            value = reason,
            onValueChange = { onIntent(SessionsContract.Intent.OnDayOffReasonChanged(it)) },
            maxLength = MAX_REASON_LENGTH,
            enabled = !dayOff.isSaving,
            placeholder = "Reason (optional)",
            modifier = Modifier.fillMaxWidth()
        )
    }
}
