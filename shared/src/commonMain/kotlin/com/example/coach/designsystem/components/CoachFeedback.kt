package com.example.coach.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.theme.CoachTheme

@Composable
fun CoachDialog(
    onDismissRequest: () -> Unit,
    title: String,
    text: String,
    confirmButtonText: String,
    onConfirm: () -> Unit,
    dismissButtonText: String? = null,
    onDismiss: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = {
                onConfirm()
                onDismissRequest()
            }) {
                Text(text = confirmButtonText, color = CoachTheme.colors.brandPrimary)
            }
        },
        dismissButton = dismissButtonText?.let {
            {
                TextButton(onClick = {
                    onDismiss?.invoke()
                    onDismissRequest()
                }) {
                    Text(text = it, color = CoachTheme.colors.textSecondary)
                }
            }
        },
        title = { Text(text = title, style = CoachTheme.typography.titleLarge) },
        text = { Text(text = text, style = CoachTheme.typography.bodyMedium) },
        containerColor = CoachTheme.colors.surfacePrimary,
        titleContentColor = CoachTheme.colors.textPrimary,
        textContentColor = CoachTheme.colors.textSecondary
    )
}

@Composable
fun CoachBadge(
    count: Int? = null,
    modifier: Modifier = Modifier,
    backgroundColor: Color = CoachTheme.colors.feedbackError
) {
    Box(
        modifier = modifier
            .size(if (count == null) 12.dp else 20.dp)
            .clip(CircleShape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        if (count != null) {
            Text(
                text = count.toString(),
                style = CoachTheme.typography.labelSmall,
                color = CoachTheme.colors.textOnPrimary
            )
        }
    }
}

@Composable
fun CoachSnackbar(
    text: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Snackbar(
        modifier = modifier,
        action = actionLabel?.let {
            {
                TextButton(onClick = { onActionClick?.invoke() }) {
                    Text(text = it, color = CoachTheme.colors.textOnPrimary)
                }
            }
        },
        containerColor = CoachTheme.colors.brandPrimary,
        contentColor = CoachTheme.colors.textOnPrimary
    ) {
        Text(text = text, style = CoachTheme.typography.bodyMedium)
    }
}
