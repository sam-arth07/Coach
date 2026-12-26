package com.example.coach.feature.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Circle
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.Lucide
import com.example.coach.designsystem.theme.CoachTheme

/**
 * One task. A tap anywhere on it ticks it off.
 *
 * @param onDoneChange null for the coach, who can only look.
 */
@Composable
internal fun PracticeRow(
    text: String,
    isDone: Boolean,
    onDoneChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    detail: String? = null
) {
    val haptics = LocalHapticFeedback.current
    val toggle = if (onDoneChange == null) {
        Modifier
    } else {
        Modifier.toggleable(value = isDone, role = Role.Checkbox) {
            if (it) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            onDoneChange(it)
        }
    }
    Row(
        modifier = modifier.then(toggle).heightIn(min = 48.dp).padding(vertical = CoachTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
    ) {
        Icon(
            imageVector = if (isDone) Lucide.CircleCheck else Lucide.Circle,
            // The learner's row says whether it is checked by itself.
            contentDescription = if (onDoneChange != null) {
                null
            } else if (isDone) {
                "Done"
            } else {
                "To do"
            },
            modifier = Modifier.size(24.dp),
            tint = if (isDone) CoachTheme.colors.feedbackSuccess else CoachTheme.colors.textSecondary
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = text,
                style = CoachTheme.typography.bodyLarge,
                color = if (isDone) CoachTheme.colors.textSecondary else CoachTheme.colors.textPrimary,
                textDecoration = if (isDone) TextDecoration.LineThrough else null
            )
            detail?.let {
                Text(text = it, style = CoachTheme.typography.bodyMedium, color = CoachTheme.colors.textSecondary)
            }
        }
    }
}
