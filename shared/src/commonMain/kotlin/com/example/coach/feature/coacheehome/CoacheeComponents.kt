package com.example.coach.feature.coacheehome

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Code
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.GraduationCap
import com.composables.icons.lucide.Languages
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MapPin
import com.composables.icons.lucide.Music
import com.composables.icons.lucide.Palette
import com.composables.icons.lucide.PersonStanding
import com.composables.icons.lucide.Puzzle
import com.composables.icons.lucide.Video
import com.example.coach.core.model.Coach
import com.example.coach.core.model.DeliveryMode
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.components.CoachRatingStars
import com.example.coach.designsystem.theme.CoachTheme

fun categoryIcon(categoryId: String): ImageVector = when (categoryId) {
    "music" -> Lucide.Music
    "fitness" -> Lucide.Dumbbell
    "dance" -> Lucide.PersonStanding
    "art" -> Lucide.Palette
    "coding" -> Lucide.Code
    "languages" -> Lucide.Languages
    "chess" -> Lucide.Puzzle
    else -> Lucide.GraduationCap
}

fun deliveryModeLabel(mode: DeliveryMode): String = when (mode) {
    DeliveryMode.REMOTE -> "Online"
    DeliveryMode.IN_PERSON -> "In person"
    DeliveryMode.BOTH -> "Online & in person"
}

fun deliveryModeIcon(mode: DeliveryMode): ImageVector = when (mode) {
    DeliveryMode.REMOTE -> Lucide.Video
    else -> Lucide.MapPin
}

/**
 * Circular avatar showing the coach's initials — no image-loading library in
 * the project yet, so initials stand in for photos.
 */
@Composable
fun InitialsAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    val initials = name.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .map { it.first().uppercaseChar() }
        .joinToString("")

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(CoachTheme.colors.brandPrimary.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = if (size >= 72.dp) CoachTheme.typography.titleLarge else CoachTheme.typography.labelMedium,
            color = CoachTheme.colors.brandPrimary
        )
    }
}

/**
 * One coach in a vertical list: avatar, name, subcategory, delivery mode, price.
 */
@Composable
fun CoachListItem(
    coach: Coach,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CoachCard(
        modifier = modifier.fillMaxWidth(),
        variant = CoachCardVariant.Outlined
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(CoachTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InitialsAvatar(name = coach.name)
            Spacer(Modifier.width(CoachTheme.spacing.medium))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = coach.name,
                    style = CoachTheme.typography.titleMedium,
                    color = CoachTheme.colors.textPrimary
                )
                coach.subcategory?.let {
                    Text(
                        text = it,
                        style = CoachTheme.typography.bodyMedium,
                        color = CoachTheme.colors.textSecondary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = deliveryModeIcon(coach.deliveryMode),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = CoachTheme.colors.textSecondary
                    )
                    Spacer(Modifier.width(CoachTheme.spacing.extraSmall))
                    Text(
                        text = deliveryModeLabel(coach.deliveryMode),
                        style = CoachTheme.typography.labelSmall,
                        color = CoachTheme.colors.textSecondary
                    )
                }
            }
            Spacer(Modifier.width(CoachTheme.spacing.small))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "₹${coach.pricePerSession}/session",
                    style = CoachTheme.typography.labelMedium,
                    color = CoachTheme.colors.brandPrimary
                )
                Spacer(Modifier.height(CoachTheme.spacing.extraSmall))
                CoachRatingStars(
                    rating = coach.rating,
                    ratingCount = coach.ratingCount
                )
            }
        }
    }
}
