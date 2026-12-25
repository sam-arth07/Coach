package com.example.coach.core.camera

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.readValue
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.AVFoundation.AVCaptureConnection
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureDeviceDiscoverySession.Companion.discoverySessionWithDeviceTypes
import platform.AVFoundation.AVCaptureDeviceInput
import platform.AVFoundation.AVCaptureDeviceInput.Companion.deviceInputWithDevice
import platform.AVFoundation.AVCaptureDevicePositionBack
import platform.AVFoundation.AVCaptureDevicePositionFront
import platform.AVFoundation.AVCaptureDeviceTypeBuiltInWideAngleCamera
import platform.AVFoundation.AVCaptureInput
import platform.AVFoundation.AVCaptureMetadataOutput
import platform.AVFoundation.AVCaptureMetadataOutputObjectsDelegateProtocol
import platform.AVFoundation.AVCaptureOutput
import platform.AVFoundation.AVCapturePhoto
import platform.AVFoundation.AVCapturePhotoCaptureDelegateProtocol
import platform.AVFoundation.AVCapturePhotoOutput
import platform.AVFoundation.AVCapturePhotoSettings
import platform.AVFoundation.AVCaptureSession
import platform.AVFoundation.AVCaptureSessionPresetPhoto
import platform.AVFoundation.AVCaptureVideoOrientation
import platform.AVFoundation.AVCaptureVideoOrientationLandscapeLeft
import platform.AVFoundation.AVCaptureVideoOrientationLandscapeRight
import platform.AVFoundation.AVCaptureVideoOrientationPortrait
import platform.AVFoundation.AVCaptureVideoOrientationPortraitUpsideDown
import platform.AVFoundation.AVCaptureVideoPreviewLayer
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.AVMetadataFaceObject
import platform.AVFoundation.AVMetadataObject
import platform.AVFoundation.AVMetadataObjectTypeFace
import platform.AVFoundation.AVVideoCodecKey
import platform.AVFoundation.AVVideoCodecTypeJPEG
import platform.AVFoundation.fileDataRepresentation
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGRectZero
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.QuartzCore.CATransaction
import platform.UIKit.UIApplication
import platform.UIKit.UIGraphicsBeginImageContextWithOptions
import platform.UIKit.UIGraphicsEndImageContext
import platform.UIKit.UIGraphicsGetImageFromCurrentImageContext
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIInterfaceOrientationLandscapeLeft
import platform.UIKit.UIInterfaceOrientationLandscapeRight
import platform.UIKit.UIInterfaceOrientationPortraitUpsideDown
import platform.UIKit.UIView
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_queue_create
import platform.posix.memcpy

/**
 * The iPhone's camera, which finds faces by itself. Call it on the main thread; it answers there
 * too, while the slow work happens on its own queue.
 */
@OptIn(ExperimentalForeignApi::class)
internal class FaceCamera(
    private val onFaces: (List<FaceSighting>) -> Unit,
    private val onPhoto: (ByteArray?) -> Unit
) {
    private val queue = dispatch_queue_create("com.example.coach.camera", null)
    private val session = AVCaptureSession()
    private val photoOutput = AVCapturePhotoOutput()
    private val faceOutput = AVCaptureMetadataOutput()
    val previewLayer = AVCaptureVideoPreviewLayer(session = session).apply {
        videoGravity = AVLayerVideoGravityResizeAspectFill
    }
    private var isClosed = false

    // AVFoundation keeps only weak references to these.
    private val faceDelegate = FaceDelegate { objects ->
        if (!isClosed) onFaces(objects.mapNotNull { it.toSighting() })
    }
    private val photoDelegate = PhotoDelegate { bytes -> answer(bytes) }

    /** Switches to [lens] and shows its picture. [onStart] gets false if there is no such camera. */
    fun start(lens: CameraLens, onStart: (Boolean) -> Unit) = dispatch_async(queue) {
        val isConfigured = configure(lens)
        if (isConfigured && !session.running) session.startRunning()
        val isRunning = isConfigured && session.running
        dispatch_async(dispatch_get_main_queue()) {
            if (!isClosed) {
                // Every lens gets a new connection, which starts out upright.
                turnPreview()
                onStart(isRunning)
            }
        }
    }

    /** Turns the picture the way the app is. */
    fun turnPreview() {
        previewLayer.connection?.let {
            if (it.supportsVideoOrientation) it.videoOrientation = interfaceOrientation()
        }
    }

    fun close() {
        isClosed = true
        dispatch_async(queue) { if (session.running) session.stopRunning() }
    }

    fun takePhoto() {
        val connection = photoOutput.connectionWithMediaType(AVMediaTypeVideo)
        // Taking a photo without a working connection crashes the app.
        if (connection == null || !connection.active) {
            answer(null)
            return
        }
        if (connection.supportsVideoOrientation) connection.videoOrientation = interfaceOrientation()
        photoOutput.capturePhotoWithSettings(
            AVCapturePhotoSettings.photoSettingsWithFormat(mapOf(AVVideoCodecKey to AVVideoCodecTypeJPEG)),
            photoDelegate
        )
    }

    private fun answer(bytes: ByteArray?) =
        dispatch_async(dispatch_get_main_queue()) { if (!isClosed) onPhoto(bytes) }

    private fun configure(lens: CameraLens): Boolean {
        val input = inputFor(lens) ?: return false
        session.beginConfiguration()
        if (session.canSetSessionPreset(AVCaptureSessionPresetPhoto)) {
            session.sessionPreset = AVCaptureSessionPresetPhoto
        }
        session.inputs.forEach { session.removeInput(it as AVCaptureInput) }
        val canUseInput = session.canAddInput(input)
        if (canUseInput) session.addInput(input)
        addOutputs()
        session.commitConfiguration()
        return canUseInput
    }

    private fun inputFor(lens: CameraLens): AVCaptureDeviceInput? {
        val device = discoverySessionWithDeviceTypes(
            deviceTypes = listOf(AVCaptureDeviceTypeBuiltInWideAngleCamera),
            mediaType = AVMediaTypeVideo,
            position = when (lens) {
                CameraLens.Front -> AVCaptureDevicePositionFront
                CameraLens.Back -> AVCaptureDevicePositionBack
            }
        ).devices.firstOrNull() as? AVCaptureDevice
        return device?.let { deviceInputWithDevice(device = it, error = null) }
    }

    private fun addOutputs() {
        if (session.canAddOutput(photoOutput)) session.addOutput(photoOutput)
        if (session.canAddOutput(faceOutput)) {
            session.addOutput(faceOutput)
            faceOutput.setMetadataObjectsDelegate(faceDelegate, dispatch_get_main_queue())
        }
        // Asking for a type that isn't available crashes the app.
        if (AVMetadataObjectTypeFace in faceOutput.availableMetadataObjectTypes) {
            faceOutput.metadataObjectTypes = listOf(AVMetadataObjectTypeFace)
        }
    }

    private fun AVMetadataObject.toSighting(): FaceSighting? {
        // In the coordinates of what is on screen: turned, mirrored and cropped like it.
        val face = previewLayer.transformedMetadataObjectForMetadataObject(this) as? AVMetadataFaceObject
        val (pictureWidth, pictureHeight) = previewLayer.bounds.useContents { size.width to size.height }
        if (face == null || pictureWidth <= 0.0 || pictureHeight <= 0.0) return null
        return face.bounds.useContents {
            FaceSighting(
                centerX = ((origin.x + size.width / 2) / pictureWidth).toFloat(),
                centerY = ((origin.y + size.height / 2) / pictureHeight).toFloat(),
                width = (size.width / pictureWidth).toFloat(),
                yaw = if (face.hasYawAngle) face.yawAngle.toSignedAngle() else 0f,
                roll = if (face.hasRollAngle) face.rollAngle.toSignedAngle() else 0f
            )
        }
    }
}

private const val HALF_TURN = 180.0
private const val FULL_TURN = 360.0

/** 350 degrees one way is 10 the other. */
private fun Double.toSignedAngle(): Float = (if (abs(this) > HALF_TURN) this - FULL_TURN else this).toFloat()

/** Shows the camera's picture, turned the way the app is. */
@OptIn(ExperimentalForeignApi::class)
internal class CameraPreviewView(private val camera: FaceCamera) : UIView(frame = CGRectZero.readValue()) {
    init {
        layer.addSublayer(camera.previewLayer)
    }

    override fun layoutSubviews() {
        super.layoutSubviews()
        CATransaction.begin()
        CATransaction.setDisableActions(true)
        camera.previewLayer.setFrame(bounds)
        camera.turnPreview()
        CATransaction.commit()
    }
}

private fun interfaceOrientation(): AVCaptureVideoOrientation =
    when (UIApplication.sharedApplication.statusBarOrientation) {
        UIInterfaceOrientationLandscapeLeft -> AVCaptureVideoOrientationLandscapeLeft
        UIInterfaceOrientationLandscapeRight -> AVCaptureVideoOrientationLandscapeRight
        UIInterfaceOrientationPortraitUpsideDown -> AVCaptureVideoOrientationPortraitUpsideDown
        else -> AVCaptureVideoOrientationPortrait
    }

private class FaceDelegate(
    private val onObjects: (List<AVMetadataObject>) -> Unit
) : NSObject(), AVCaptureMetadataOutputObjectsDelegateProtocol {
    override fun captureOutput(
        output: AVCaptureOutput,
        didOutputMetadataObjects: List<*>,
        fromConnection: AVCaptureConnection
    ) = onObjects(didOutputMetadataObjects.filterIsInstance<AVMetadataObject>())
}

private class PhotoDelegate(
    private val onPhoto: (ByteArray?) -> Unit
) : NSObject(), AVCapturePhotoCaptureDelegateProtocol {
    override fun captureOutput(
        output: AVCapturePhotoOutput,
        didFinishProcessingPhoto: AVCapturePhoto,
        error: NSError?
    ) {
        val photo = if (error == null) didFinishProcessingPhoto.fileDataRepresentation() else null
        onPhoto(photo?.toUprightJpeg())
    }
}

private const val JPEG_QUALITY = 0.9

/** Plenty for a profile photo, and quick to upload. */
private const val MAX_PHOTO_SIDE = 1600.0

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toUprightJpeg(): ByteArray? {
    val photo = UIImage(data = this)
    val (width, height) = photo.size.useContents { width to height }
    if (width <= 0.0 || height <= 0.0) return null
    val scale = min(1.0, MAX_PHOTO_SIDE / max(width, height))
    // Drawing it applies the rotation that the camera only notes in the file.
    UIGraphicsBeginImageContextWithOptions(CGSizeMake(width * scale, height * scale), true, 1.0)
    photo.drawInRect(CGRectMake(0.0, 0.0, width * scale, height * scale))
    val upright = UIGraphicsGetImageFromCurrentImageContext()
    UIGraphicsEndImageContext()
    return upright?.let { UIImageJPEGRepresentation(it, JPEG_QUALITY) }?.toByteArray()
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val copy = ByteArray(length.toInt())
    if (copy.isNotEmpty()) copy.usePinned { memcpy(it.addressOf(0), bytes, length) }
    return copy
}
