package com.example.coach.feature.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Image
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.SwitchCamera
import com.example.coach.core.camera.AutoCapture
import com.example.coach.core.camera.CameraStatus
import com.example.coach.core.camera.CoachCamera
import com.example.coach.core.camera.CoachCameraState
import com.example.coach.core.camera.FaceHint
import com.example.coach.core.camera.FaceSighting
import com.example.coach.core.camera.rememberCoachCameraState
import com.example.coach.core.camera.rememberOpenAppSettings
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.firstPart
import com.example.coach.designsystem.theme.CoachTheme
import kotlin.time.TimeSource
import kotlinx.coroutines.delay

/** About the shape of the camera's picture, so nearly all of it is visible. */
private val FRAME_SIZE = DpSize(240.dp, 310.dp)
private val RING_WIDTH = 6.dp
private val RING_GAP = 6.dp

/** Without a look at the picture for this long, there is no face in it. */
private const val SILENCE_MILLIS = 2 * AutoCapture.GRACE_MILLIS

/**
 * The camera with live hints. The ring around the picture fills while the face is well placed, and
 * the photo is taken when it is full. The button takes one at any time, which is also the way on
 * phones that can't find faces.
 *
 * @param isPaused Takes no photo by itself, for while something covers the picture.
 * @param onResume Ends the pause when the person asks for it, in case whatever covered the picture
 * never said that it is gone.
 */
@Composable
internal fun SelfieCameraStep(
    isPaused: Boolean,
    onIntent: (SelfieCaptureContract.Intent) -> Unit,
    onGalleryClick: () -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier
) {
    val camera = rememberCoachCameraState()
    val autoCapture = remember { AutoCapture() }
    var aim by remember { mutableStateOf<AutoCapture.Aim?>(null) }
    var lastLookAt by remember { mutableStateOf<Long?>(null) }
    val onLook = { faces: List<FaceSighting>, atMillis: Long ->
        lastLookAt = atMillis
        val newAim = autoCapture.onFaces(faces, atMillis)
        aim = newAim
        if (newAim.isComplete) camera.takePhoto()
    }
    val startOver = {
        autoCapture.reset()
        aim = null
    }

    // iPhones say nothing while there is no face, so the last hint would stay.
    LaunchedEffect(lastLookAt) {
        val lookedAt = lastLookAt ?: return@LaunchedEffect
        delay(SILENCE_MILLIS)
        if (!isPaused && !camera.isTakingPhoto) {
            aim = autoCapture.onFaces(emptyList(), lookedAt + SILENCE_MILLIS)
        }
    }

    OnboardingStepScreen(
        step = OnboardingStep.Photo,
        title = "Smile, last step!",
        subtitle = "Look at the camera, we take the photo for you.",
        onBack = { onIntent(SelfieCaptureContract.Intent.OnBackClick) },
        modifier = modifier,
        // Not in the content: these must be in sight on a small phone too.
        actions = {
            CameraControls(
                camera = camera,
                onGalleryClick = {
                    startOver()
                    onGalleryClick()
                },
                onSwitchLens = {
                    startOver()
                    camera.switchLens()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
        ) {
            SelfiePicture(
                camera = camera,
                progress = aim?.progress ?: 0f,
                onFaces = { faces, atMillis -> if (!isPaused) onLook(faces, atMillis) },
                onPhoto = { photo ->
                    startOver()
                    onIntent(
                        photo?.let { SelfieCaptureContract.Intent.OnImageCaptured(it) }
                            ?: SelfieCaptureContract.Intent.OnCaptureError
                    )
                }
            )
            if (isPaused) {
                CoachButton(text = "Tap to go on", onClick = onResume, variant = CoachButtonVariant.Text)
            } else if (camera.status == CameraStatus.Starting || camera.status == CameraStatus.Ready) {
                HintPill(hint = aim?.hint)
            }
        }
    }
}

@Composable
private fun SelfiePicture(
    camera: CoachCameraState,
    progress: Float,
    onFaces: (List<FaceSighting>, atMillis: Long) -> Unit,
    onPhoto: (ByteArray?) -> Unit,
    modifier: Modifier = Modifier
) {
    val openedAt = remember { TimeSource.Monotonic.markNow() }
    val haptics = LocalHapticFeedback.current
    SelfieFrame(progress = progress, modifier = modifier) {
        CoachCamera(
            state = camera,
            onFaces = { if (!camera.isTakingPhoto) onFaces(it, openedAt.elapsedNow().inWholeMilliseconds) },
            onPhoto = {
                if (it != null) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onPhoto(it)
            },
            modifier = Modifier.fillMaxSize()
        )
        CameraProblem(camera.status)
    }
}

/** An upright oval with a ring around it that is green up to [progress]. */
@Composable
internal fun SelfieFrame(
    progress: Float,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = CoachTheme.colors
    val shownProgress by animateFloatAsState(progress, label = "ring")
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val edge = (RING_WIDTH + RING_GAP) * 2
        Canvas(modifier = Modifier.size(FRAME_SIZE.width + edge, FRAME_SIZE.height + edge)) {
            val stroke = Stroke(RING_WIDTH.toPx(), cap = StrokeCap.Round)
            val ring = ovalFromTop(size, inset = RING_WIDTH.toPx() / 2)
            drawPath(ring, colors.divider, style = stroke)
            if (shownProgress > 0f) {
                drawPath(ring.firstPart(shownProgress), colors.feedbackSuccess, style = stroke)
            }
        }
        Box(
            modifier = Modifier
                .size(FRAME_SIZE)
                .clip(CoachTheme.shapes.pill)
                .background(colors.surfaceSecondary),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/** Two half circles joined by straight sides, clockwise from the middle of the top. */
private fun ovalFromTop(size: Size, inset: Float): Path {
    val bounds = Rect(inset, inset, size.width - inset, size.height - inset)
    val top = Rect(bounds.left, bounds.top, bounds.right, bounds.top + bounds.width)
    val bottom = Rect(bounds.left, bounds.bottom - bounds.width, bounds.right, bounds.bottom)
    return Path().apply {
        arcTo(top, startAngleDegrees = -90f, sweepAngleDegrees = 90f, forceMoveTo = true)
        arcTo(bottom, startAngleDegrees = 0f, sweepAngleDegrees = 180f, forceMoveTo = false)
        arcTo(top, startAngleDegrees = 180f, sweepAngleDegrees = 90f, forceMoveTo = false)
    }
}

@Composable
private fun CameraProblem(status: CameraStatus) {
    val openSettings = rememberOpenAppSettings()
    val message = when (status) {
        CameraStatus.Starting, CameraStatus.Ready -> return
        CameraStatus.Denied -> "The camera is turned off for COACH. Allow it, or choose a photo instead."
        CameraStatus.Unavailable -> "The camera isn't available right now. Choose a photo instead."
    }
    Column(
        modifier = Modifier.padding(CoachTheme.spacing.large),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = message,
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textPrimary,
            textAlign = TextAlign.Center
        )
        if (status == CameraStatus.Denied) {
            CoachButton(text = "Open settings", onClick = openSettings, variant = CoachButtonVariant.Text)
        }
    }
}

/** Without a [hint] the camera hasn't found a face yet, or this phone can't look for one. */
@Composable
private fun HintPill(hint: FaceHint?, modifier: Modifier = Modifier) {
    val isGood = hint == FaceHint.HoldStill
    val background by animateColorAsState(
        targetValue = if (isGood) CoachTheme.colors.feedbackSuccess else CoachTheme.colors.surfaceSecondary,
        label = "hint"
    )
    Text(
        text = hint?.message ?: "Face the camera, or tap the button",
        modifier = modifier
            .background(background, CoachTheme.shapes.pill)
            .padding(horizontal = CoachTheme.spacing.large, vertical = CoachTheme.spacing.small)
            .semantics { liveRegion = LiveRegionMode.Polite },
        style = CoachTheme.typography.titleMedium,
        color = if (isGood) CoachTheme.colors.surfacePrimary else CoachTheme.colors.textPrimary
    )
}

@Composable
private fun CameraControls(
    camera: CoachCameraState,
    onGalleryClick: () -> Unit,
    onSwitchLens: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isReady = camera.status == CameraStatus.Ready && !camera.isTakingPhoto
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.huge),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RoundButton(Lucide.Image, "Choose from gallery", onClick = onGalleryClick, enabled = !camera.isTakingPhoto)
        val shutterColor = if (isReady) CoachTheme.colors.brandPrimary else CoachTheme.colors.textDisabled
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CoachTheme.shapes.pill)
                .clickable(enabled = isReady, role = Role.Button, onClick = camera::takePhoto)
                .semantics { contentDescription = "Take photo" }
                .border(4.dp, shutterColor, CoachTheme.shapes.pill)
                .padding(9.dp)
                .background(shutterColor, CoachTheme.shapes.pill)
        )
        // Also when the other camera is the one that doesn't work.
        val canSwitch = isReady || camera.status == CameraStatus.Unavailable
        RoundButton(Lucide.SwitchCamera, "Switch camera", onClick = onSwitchLens, enabled = canSwitch)
    }
}

@Composable
private fun RoundButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(48.dp).background(CoachTheme.colors.surfaceSecondary, CoachTheme.shapes.pill),
        enabled = enabled
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) CoachTheme.colors.iconPrimary else CoachTheme.colors.textDisabled
        )
    }
}
