package com.example.coach.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.theme.CoachTheme
import com.preat.peekaboo.image.picker.toImageBitmap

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

/**
 * Circular profile-photo avatar with initials fallback.
 *
 * Takes raw image bytes resolved by the caller's ViewModel via
 * [com.example.coach.core.data.ProfileImageRepository] — this composable never
 * touches storage, so swapping the mock image store for a remote one leaves
 * every call site untouched. While loading or when no photo exists,
 * [photoBytes] is null and [InitialsAvatar] renders instead.
 */
@Composable
fun CoachProfileAvatar(
    photoBytes: ByteArray?,
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 80.dp
) {
    val bitmap = remember(photoBytes) {
        photoBytes?.let { runCatching { it.toImageBitmap() }.getOrNull() }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "Profile photo",
            modifier = modifier.size(size).clip(CircleShape),
            contentScale = ContentScale.Crop
        )
    } else {
        InitialsAvatar(name = name, modifier = modifier, size = size)
    }
}
