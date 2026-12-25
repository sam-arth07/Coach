package com.example.coach.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.preat.peekaboo.image.picker.SelectionMode
import com.preat.peekaboo.image.picker.rememberImagePickerLauncher

/** The person's own profile photo with a button that picks another one from the gallery. */
@Composable
fun CoachProfilePhotoPicker(
    photoRef: String?,
    name: String,
    isUploading: Boolean,
    onPick: (ByteArray) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val launcher = rememberImagePickerLauncher(
        selectionMode = SelectionMode.Single,
        scope = scope,
        onResult = { images -> images.firstOrNull()?.let(onPick) }
    )
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        CoachProfileAvatar(photoRef = photoRef, name = name, size = 96.dp)
        CoachButton(
            text = if (photoRef == null) "Add a photo" else "Change photo",
            onClick = { launcher.launch() },
            variant = CoachButtonVariant.Text,
            enabled = !isUploading,
            loading = isUploading
        )
    }
}
