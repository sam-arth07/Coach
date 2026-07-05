package com.example.coach.designsystem.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.theme.CoachTheme

/**
 * A row of animated page-indicator dots for onboarding flows and carousels.
 *
 * The active dot expands to a wider pill shape and uses [CoachColors.brandPrimary].
 * Inactive dots are compact squares tinted [CoachColors.textDisabled].
 * The component is a pure indicator — it carries no pager dependency.
 *
 * @param pageCount Total number of pages.
 * @param currentPage Zero-based index of the currently visible page.
 * @param modifier Modifier for the outer row.
 */
@Composable
fun CoachPagerDots(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier
) {
    val colors = CoachTheme.colors

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val isActive = index == currentPage
            val dotWidth by animateDpAsState(
                targetValue = if (isActive) 20.dp else 8.dp,
                label = "pager_dot_width_$index"
            )
            Box(
                modifier = Modifier
                    .width(dotWidth)
                    .height(8.dp)
                    .background(
                        color = if (isActive) colors.brandPrimary else colors.textDisabled,
                        shape = CoachTheme.shapes.pill
                    )
            )
        }
    }
}
