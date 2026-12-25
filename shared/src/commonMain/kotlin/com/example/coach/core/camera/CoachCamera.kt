package com.example.coach.core.camera

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

enum class CameraLens { Front, Back }

enum class CameraStatus {
    Starting,
    Ready,

    /** The person didn't allow the camera. */
    Denied,

    /** There is no such camera, or it can't be used right now. */
    Unavailable
}

/** Controls a [CoachCamera] and says what it is doing. */
@Stable
class CoachCameraState {
    var lens by mutableStateOf(CameraLens.Front)
        private set

    var status by mutableStateOf(CameraStatus.Starting)
        internal set

    /** From [takePhoto] until the photo or the failure arrives. */
    var isTakingPhoto by mutableStateOf(false)
        internal set

    /** Set by the platform's camera. It must always be answered with a photo or null. */
    internal var shutter: (() -> Unit)? = null

    fun switchLens() {
        if (!isTakingPhoto) lens = if (lens == CameraLens.Front) CameraLens.Back else CameraLens.Front
    }

    /** Does nothing while the camera isn't ready or a photo is already being taken. */
    fun takePhoto() {
        val shutter = shutter ?: return
        if (status != CameraStatus.Ready || isTakingPhoto) return
        isTakingPhoto = true
        shutter()
    }
}

@Composable
fun rememberCoachCameraState(): CoachCameraState = remember { CoachCameraState() }

/**
 * The camera's live picture. Asks for the camera permission when it is first shown.
 *
 * This is our own camera rather than Peekaboo's, because that one never hands out the pictures
 * needed to see where the face is.
 *
 * @param onFaces Called several times a second with the faces in the picture. Never called where
 * faces can't be recognised, so taking a photo by hand must stay possible.
 * @param onPhoto Called after every [CoachCameraState.takePhoto] with an upright JPEG, or null if
 * it failed. It isn't mirrored, so it shows the person the way others see them.
 */
@Composable
expect fun CoachCamera(
    state: CoachCameraState,
    onFaces: (List<FaceSighting>) -> Unit,
    onPhoto: (ByteArray?) -> Unit,
    modifier: Modifier = Modifier
)

/** Opens this app's page in the phone's settings, where a denied permission can be changed. */
@Composable
expect fun rememberOpenAppSettings(): () -> Unit
