package com.example.coach.designlib.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A reusable, stateless bottom sheet component for the Coach project.
 *
 * @param onDismissRequest Callback to be invoked when the bottom sheet is dismissed.
 * @param modifier Modifier for the content column.
 * @param sheetState State of the bottom sheet.
 * @param content The content to display inside the bottom sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        // Adding navigation bars padding to ensure content is not hidden by the system bar
        val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        
        androidx.compose.foundation.layout.Column(
            modifier = modifier
                .padding(bottom = bottomPadding),
            content = content
        )
    }
}
