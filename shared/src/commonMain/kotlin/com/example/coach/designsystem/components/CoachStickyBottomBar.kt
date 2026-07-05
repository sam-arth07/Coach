package com.example.coach.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.theme.CoachTheme

/**
 * A slot-based persistent CTA bar pinned to the bottom of the screen.
 *
 * Renders an elevated [Surface] over [CoachColors.surfacePrimary] with a visible
 * top divider and a [shadowElevation] that separates it from scrollable content.
 * Standard horizontal padding comes from [CoachSpacing.medium]. [navigationBarsPadding]
 * ensures the content row sits above the system navigation bar on edge-to-edge layouts.
 *
 * Usage in a Scaffold / Box:
 * ```
 * Box(Modifier.fillMaxSize()) {
 *     // screen content
 *     CoachStickyBottomBar(Modifier.align(Alignment.BottomCenter)) {
 *         Text("Total: ₹4,000", Modifier.weight(1f))
 *         CoachButton("Book Now", onClick = { … })
 *     }
 * }
 * ```
 *
 * @param modifier Modifier for the outer surface.
 * @param content Slot filling the inner row — place CTAs, labels, or any actions here.
 */
@Composable
fun CoachStickyBottomBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CoachTheme.colors.surfacePrimary,
        shadowElevation = 8.dp,
        tonalElevation = 0.dp
    ) {
        Column {
            // Explicit top divider reinforces separation on themes that suppress shadows.
            CoachDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(
                        horizontal = CoachTheme.spacing.medium,
                        vertical = CoachTheme.spacing.medium
                    ),
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}
