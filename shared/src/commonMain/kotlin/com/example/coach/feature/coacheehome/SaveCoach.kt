package com.example.coach.feature.coacheehome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Lucide
import com.example.coach.designsystem.theme.CoachTheme

/** The heart that saves a coach. It lies on photos, so it brings its own background. */
@Composable
internal fun SaveCoachButton(
    coachName: String,
    isSaved: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CoachTheme.colors
    // Larger than it looks, to be easy to hit.
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .toggleable(value = isSaved, role = Role.Checkbox, onValueChange = { onClick() }),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(if (isSaved) colors.brandPrimary else colors.surfacePrimary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Lucide.Heart,
                contentDescription = "Save $coachName",
                modifier = Modifier.size(18.dp),
                tint = if (isSaved) colors.textOnPrimary else colors.textPrimary
            )
        }
    }
}
