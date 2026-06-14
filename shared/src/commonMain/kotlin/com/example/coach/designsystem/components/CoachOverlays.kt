package com.example.coach.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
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
