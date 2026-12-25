package com.example.coach.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.theme.CoachTheme

/**
 * Circular avatar showing a person's initials — the universal fallback when
 * no profile photo is available.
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

/** Circular profile photo, or the person's initials while there is none to show. */
@Composable
fun CoachProfileAvatar(
    photoRef: String?,
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 80.dp
) {
    CoachPhoto(
        photoRef = photoRef,
        contentDescription = "Profile photo",
        modifier = modifier.size(size).clip(CircleShape)
    ) {
        InitialsAvatar(name = name, size = size)
    }
}
