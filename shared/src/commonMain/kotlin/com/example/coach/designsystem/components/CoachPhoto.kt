package com.example.coach.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter

/**
 * A photo from the backend, cropped to fill [modifier]'s size.
 *
 * [placeholder] shows while [photoRef] loads, when it can't be loaded and when it
 * is null, so callers never handle a missing or broken photo themselves.
 */
@Composable
fun CoachPhoto(
    photoRef: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    placeholder: @Composable () -> Unit = {}
) {
    var isLoaded by remember(photoRef) { mutableStateOf(false) }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (!isLoaded) placeholder()
        if (photoRef != null) {
            AsyncImage(
                model = photoRef,
                contentDescription = contentDescription.takeIf { isLoaded },
                modifier = Modifier.matchParentSize(),
                onState = { isLoaded = it is AsyncImagePainter.State.Success },
                contentScale = ContentScale.Crop
            )
        }
    }
}
