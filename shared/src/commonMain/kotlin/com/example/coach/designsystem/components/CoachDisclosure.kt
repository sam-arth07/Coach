package com.example.coach.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import com.composables.icons.fontawesome.FontAwesome
import com.composables.icons.fontawesome.regular.Hospital
import com.example.coach.designsystem.theme.CoachTheme

/**
 * An expandable/collapsible accordion container.
 *
 * @param expanded Whether the body is visible.
 * @param onToggle Callback to flip expansion.
 * @param headerContent Composable for the always-visible top part.
 * @param bodyContent Composable for the expandable content.
 * @param modifier Modifier for the root Column.
 */
@Composable
fun CoachDisclosure(
    expanded: Boolean,
    onToggle: () -> Unit,
    headerContent: @Composable () -> Unit,
    bodyContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(if (expanded) 180f else 0f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onToggle() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CoachTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) {
                headerContent()
            }
            Icon(
                painter = rememberVectorPainter(FontAwesome.Regular.Hospital),
                contentDescription = if (expanded) "Collapse" else "Expand",
                modifier = Modifier.rotate(rotation),
                tint = CoachTheme.colors.iconPrimary
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CoachTheme.spacing.medium)
                    .padding(bottom = CoachTheme.spacing.medium)
            ) {
                bodyContent()
            }
        }
    }
}
