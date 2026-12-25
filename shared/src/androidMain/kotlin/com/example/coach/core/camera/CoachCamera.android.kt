package com.example.coach.core.camera

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
actual fun CoachCamera(
    state: CoachCameraState,
    onFaces: (List<FaceSighting>) -> Unit,
    onPhoto: (ByteArray?) -> Unit,
    modifier: Modifier
) {
    val context = LocalContext.current
    var isAllowed by remember { mutableStateOf(context.isCameraAllowed()) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        isAllowed = isGranted
        if (!isGranted) state.status = CameraStatus.Denied
    }
    LaunchedEffect(Unit) {
        if (!isAllowed) permission.launch(Manifest.permission.CAMERA)
    }
    // It may have been allowed in the settings meanwhile.
    LifecycleResumeEffect(Unit) {
        if (context.isCameraAllowed()) isAllowed = true
        onPauseOrDispose { }
    }

    if (isAllowed) CameraPreview(state, onFaces, onPhoto, modifier)
}

@Composable
private fun CameraPreview(
    state: CoachCameraState,
    onFaces: (List<FaceSighting>) -> Unit,
    onPhoto: (ByteArray?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnFaces by rememberUpdatedState(onFaces)
    val latestOnPhoto by rememberUpdatedState(onPhoto)
    val previewView = remember(context) {
        PreviewView(context).apply {
            // A TextureView, which can be clipped to a shape; a SurfaceView can't.
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val camera = remember(context) {
        FaceCamera(
            context = context,
            onFaces = { latestOnFaces(it) },
            onPhoto = {
                state.isTakingPhoto = false
                latestOnPhoto(it)
            }
        )
    }

    LaunchedEffect(camera, lifecycleOwner, state.lens) {
        state.status = CameraStatus.Starting
        val isBound = camera.bind(lifecycleOwner, state.lens, previewView.surfaceProvider)
        state.status = if (isBound) CameraStatus.Ready else CameraStatus.Unavailable
    }
    DisposableEffect(camera) {
        state.shutter = camera::takePhoto
        onDispose {
            state.shutter = null
            state.isTakingPhoto = false
            camera.close()
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier.clipToBounds())
}

private fun Context.isCameraAllowed(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

@Composable
actual fun rememberOpenAppSettings(): () -> Unit {
    val context = LocalContext.current
    return remember(context) {
        {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
