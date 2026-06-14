package com.example.coach.designlib.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/**
 * A reusable, stateless dialog component for the Coach project.
 *
 * @param onDismissRequest Called when the user tries to dismiss the Dialog by clicking outside or pressing the back button.
 * @param title The title of the dialog.
 * @param text The body text of the dialog.
 * @param confirmButtonText Text for the confirmation button.
 * @param onConfirm Callback for the confirmation button.
 * @param dismissButtonText Text for the dismiss button (optional).
 * @param onDismiss Callback for the dismiss button (optional).
 * @param icon Optional icon to display at the top of the dialog.
 */
@Composable
fun CoachDialog(
    onDismissRequest: () -> Unit,
    title: String,
    text: String,
    confirmButtonText: String,
    onConfirm: () -> Unit,
    dismissButtonText: String? = null,
    onDismiss: (() -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = {
                onConfirm()
                onDismissRequest()
            }) {
                Text(text = confirmButtonText)
            }
        },
        dismissButton = dismissButtonText?.let {
            {
                TextButton(onClick = {
                    onDismiss?.invoke()
                    onDismissRequest()
                }) {
                    Text(text = it)
                }
            }
        },
        title = { Text(text = title) },
        text = { Text(text = text) },
        icon = icon
    )
}
