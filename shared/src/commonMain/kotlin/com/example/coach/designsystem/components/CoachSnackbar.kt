package com.example.coach.designsystem.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.coach.designsystem.theme.CoachTheme

/**
 * A centralized manager for handling Snackbars globally.
 */
object CoachSnackbarManager {
    val hostState = SnackbarHostState()

    suspend fun showMessage(
        message: String,
        actionLabel: String? = null
    ) {
        hostState.showSnackbar(
            message = message,
            actionLabel = actionLabel
        )
    }
}

/**
 * The standard snackbar component for the Coach project.
 */
@Composable
fun CoachSnackbar(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier,
        snackbar = { data ->
            Snackbar(
                containerColor = CoachTheme.colors.brandPrimary,
                contentColor = CoachTheme.colors.textOnPrimary,
                action = data.visuals.actionLabel?.let {
                    {
                        TextButton(onClick = { data.performAction() }) {
                            Text(
                                text = it,
                                color = CoachTheme.colors.brandAccent,
                                style = CoachTheme.typography.labelMedium
                            )
                        }
                    }
                }
            ) {
                Text(
                    text = data.visuals.message,
                    style = CoachTheme.typography.bodyMedium
                )
            }
        }
    )
}
