package com.example.coach.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.size.Size as CoilSize
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X

private const val MAX_ZOOM = 5f

/** One whole photo over everything else. Two fingers zoom in. */
@Composable
fun CoachPhotoViewer(
    photoRef: String,
    contentDescription: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var photoSize by remember { mutableStateOf(Size.Unspecified) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
            AsyncImage(
                // Not scaled down to the screen, so that zooming in shows more of it.
                model = ImageRequest.Builder(LocalPlatformContext.current).data(photoRef).size(CoilSize.ORIGINAL).build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                onSuccess = { photoSize = it.painter.intrinsicSize },
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoomChange, _ ->
                            zoom = (zoom * zoomChange).coerceIn(1f, MAX_ZOOM)
                            offset = panWithin(offset + pan, size.toSize(), photoSize, zoom)
                        }
                    }
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).safeDrawingPadding()
            ) {
                Icon(imageVector = Lucide.X, contentDescription = "Close", tint = Color.White)
            }
        }
    }
}
