package com.example.coach.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.theme.CoachTheme

/**
 * A customizable pop-up menu container.
 *
 * @param expanded Whether the menu is shown.
 * @param onDismissRequest Callback to close the menu.
 * @param modifier Modifier for the menu.
 * @param content Menu items slot.
 */
@Composable
fun CoachDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        containerColor = CoachTheme.colors.surfacePrimary,
        content = content
    )
}

/**
 * An overlay bottom sheet that dims the background and hoists its state.
 *
 * @param onDismissRequest Callback to close the sheet.
 * @param modifier Modifier for the sheet content.
 * @param sheetState State of the bottom sheet.
 * @param content Content slot.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    content: @Composable ColumnScope.() -> Unit
) {
    // Wrapped in CoachTheme so sheets opened outside a themed subtree (e.g. after
    // CoachBaseScreen's closing brace) still resolve dark-mode tokens instead of
    // falling back to LocalCoachColors' light default.
    CoachTheme {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
            containerColor = CoachTheme.colors.surfacePrimary,
            dragHandle = {
                BottomSheetDefaults.DragHandle(color = CoachTheme.colors.inputBorder)
            },
            shape = CoachTheme.shapes.large, // Top corners rounded
            content = content
        )
    }
}

/**
 * A confirmation dialog styled with Coach design tokens.
 *
 * @param title Dialog headline.
 * @param message Supporting explanation text.
 * @param confirmText Label for the confirming (primary) action.
 * @param dismissText Label for the dismissing (secondary) action.
 * @param onConfirm Called when the user confirms.
 * @param onDismiss Called on dismiss action, back press, or outside tap.
 * @param isConfirming Whether the confirmed action is running. Both buttons are off meanwhile.
 * @param content Shown under [message], such as a text field.
 */
@Composable
fun CoachConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isConfirming: Boolean = false,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CoachTheme.colors.surfacePrimary,
        shape = CoachTheme.shapes.large,
        title = {
            Text(
                text = title,
                style = CoachTheme.typography.titleLarge,
                color = CoachTheme.colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)) {
                Text(
                    text = message,
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
                content()
            }
        },
        confirmButton = {
            CoachButton(
                text = confirmText,
                onClick = onConfirm,
                loading = isConfirming,
                variant = CoachButtonVariant.Filled
            )
        },
        dismissButton = {
            CoachButton(
                text = dismissText,
                onClick = onDismiss,
                enabled = !isConfirming,
                variant = CoachButtonVariant.Text
            )
        }
    )
}

/**
 * A simple slot-based persistent bottom sheet styled with surface colors.
 * This is usually placed inside a Box or Scaffold.
 *
 * @param content Content slot.
 * @param modifier Modifier for the surface.
 */
@Composable
fun CoachBottomSheet(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CoachTheme.colors.surfacePrimary,
        shape = CoachTheme.shapes.large,
        shadowElevation = 8.dp
    ) {
        Box(modifier = Modifier.padding(CoachTheme.spacing.medium)) {
            content()
        }
    }
}

/** "Sign out" with its confirmation, shared by the coach and coachee profile screens. */
@Composable
fun CoachSignOutAction(
    isConfirming: Boolean,
    isSigningOut: Boolean,
    onClick: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    CoachButton(
        text = "Sign out",
        onClick = onClick,
        loading = isSigningOut,
        variant = CoachButtonVariant.Text,
        modifier = modifier.fillMaxWidth()
    )
    if (isConfirming) {
        CoachConfirmDialog(
            title = "Sign out?",
            message = "You'll need a new code sent to your phone to sign in again.",
            confirmText = "Sign out",
            dismissText = "Cancel",
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }
}
