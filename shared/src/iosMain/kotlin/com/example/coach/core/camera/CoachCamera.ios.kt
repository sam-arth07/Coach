package com.example.coach.core.camera

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@Composable
actual fun CoachCamera(
    state: CoachCameraState,
    onFaces: (List<FaceSighting>) -> Unit,
    onPhoto: (ByteArray?) -> Unit,
    modifier: Modifier
) {
    var isAllowed by remember { mutableStateOf(isCameraAllowed()) }
    LaunchedEffect(Unit) {
        // iOS restarts the app when this is changed in the settings, so asking once is enough.
        if (isAllowed) return@LaunchedEffect
        if (AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo) == AVAuthorizationStatusNotDetermined) {
            AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { isGranted ->
                dispatch_async(dispatch_get_main_queue()) {
                    isAllowed = isGranted
                    if (!isGranted) state.status = CameraStatus.Denied
                }
            }
        } else {
            state.status = CameraStatus.Denied
        }
    }

    if (isAllowed) CameraPreview(state, onFaces, onPhoto, modifier)
}

@OptIn(ExperimentalForeignApi::class)
@Composable
private fun CameraPreview(
    state: CoachCameraState,
    onFaces: (List<FaceSighting>) -> Unit,
    onPhoto: (ByteArray?) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnFaces by rememberUpdatedState(onFaces)
    val latestOnPhoto by rememberUpdatedState(onPhoto)
    val camera = remember {
        FaceCamera(
            onFaces = { latestOnFaces(it) },
            onPhoto = {
                state.isTakingPhoto = false
                latestOnPhoto(it)
            }
        )
    }

    DisposableEffect(camera, state.lens) {
        state.status = CameraStatus.Starting
        camera.start(state.lens) { isRunning ->
            state.status = if (isRunning) CameraStatus.Ready else CameraStatus.Unavailable
        }
        onDispose { }
    }
    DisposableEffect(camera) {
        state.shutter = camera::takePhoto
        onDispose {
            state.shutter = null
            state.isTakingPhoto = false
            camera.close()
        }
    }

    UIKitView(
        factory = { CameraPreviewView(camera) },
        modifier = modifier,
        // Touches go to the buttons around it, not to the picture.
        properties = UIKitInteropProperties(interactionMode = null, isNativeAccessibilityEnabled = false)
    )
}

private fun isCameraAllowed(): Boolean =
    AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo) == AVAuthorizationStatusAuthorized

@Composable
actual fun rememberOpenAppSettings(): () -> Unit = remember {
    {
        NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let { settings ->
            UIApplication.sharedApplication.openURL(settings, emptyMap<Any?, Any>(), null)
        }
    }
}
