package com.example.coach.core.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.InitializationException
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors

/**
 * CameraX with ML Kit looking for faces in the picture, all on the phone. Call it on the main
 * thread; it answers there too.
 *
 * Play services downloads the face model once. Until then, and on phones without Play services,
 * [onFaces] isn't called.
 */
internal class FaceCamera(
    private val context: Context,
    private val onFaces: (List<FaceSighting>) -> Unit,
    private val onPhoto: (ByteArray?) -> Unit
) {
    private val mainExecutor = ContextCompat.getMainExecutor(context)
    private val cameraExecutor = Executors.newSingleThreadExecutor()
    private val detector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(MIN_FACE_SIZE)
            .build()
    )
    private val photo = ImageCapture.Builder()
        .setResolutionSelector(
            ResolutionSelector.Builder()
                .setResolutionStrategy(
                    ResolutionStrategy(PHOTO_SIZE, ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)
                )
                .build()
        )
        .build()
    private var provider: ProcessCameraProvider? = null
    private var isClosed = false

    /** Shows the camera until [owner] stops. False if this phone can't. */
    suspend fun bind(owner: LifecycleOwner, lens: CameraLens, surface: Preview.SurfaceProvider): Boolean {
        val preview = Preview.Builder().build().apply { setSurfaceProvider(surface) }
        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .apply { setAnalyzer(cameraExecutor, ::findFaces) }
        return try {
            val provider = ProcessCameraProvider.awaitInstance(context).also { provider = it }
            // Without the face search a photo can still be taken by hand.
            provider.tryBind(owner, lens, preview, photo, analysis) || provider.tryBind(owner, lens, preview, photo)
        } catch (e: InitializationException) {
            Log.w(TAG, "No camera", e)
            false
        }
    }

    private fun ProcessCameraProvider.tryBind(
        owner: LifecycleOwner,
        lens: CameraLens,
        vararg useCases: UseCase
    ): Boolean {
        val selector = when (lens) {
            CameraLens.Front -> CameraSelector.DEFAULT_FRONT_CAMERA
            CameraLens.Back -> CameraSelector.DEFAULT_BACK_CAMERA
        }
        return try {
            unbindAll()
            bindToLifecycle(owner, selector, *useCases)
            true
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Can't use the $lens camera with ${useCases.size} use cases", e)
            false
        }
    }

    fun takePhoto() {
        photo.takePicture(
            cameraExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val bytes = image.use { it.toUprightJpeg() }
                    answer(bytes)
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.w(TAG, "Couldn't take the photo", exception)
                    answer(null)
                }
            }
        )
    }

    private fun answer(bytes: ByteArray?) = mainExecutor.execute { if (!isClosed) onPhoto(bytes) }

    fun close() {
        isClosed = true
        provider?.unbindAll()
        // After the picture that is being looked at.
        cameraExecutor.execute { detector.close() }
        cameraExecutor.shutdown()
    }

    @OptIn(ExperimentalGetImage::class)
    private fun findFaces(frame: ImageProxy) {
        val image = frame.image
        if (image == null) {
            frame.close()
            return
        }
        val rotation = frame.imageInfo.rotationDegrees
        val isSideways = rotation % HALF_TURN != 0
        val width = if (isSideways) frame.height else frame.width
        val height = if (isSideways) frame.width else frame.height
        detector.process(InputImage.fromMediaImage(image, rotation))
            .addOnSuccessListener { faces -> if (!isClosed) onFaces(faces.map { it.toSighting(width, height) }) }
            // Frees the picture, after a failure too; without this no other one comes.
            .addOnCompleteListener { frame.close() }
    }

    private companion object {
        const val TAG = "FaceCamera"
        const val HALF_TURN = 180
        const val MIN_FACE_SIZE = 0.2f

        /** Plenty for a profile photo, and quick to upload. */
        val PHOTO_SIZE = Size(1600, 1200)
    }
}

private const val JPEG_QUALITY = 90
private const val OPEN_EYE = 0.35f

private fun Face.toSighting(pictureWidth: Int, pictureHeight: Int) = FaceSighting(
    centerX = boundingBox.exactCenterX() / pictureWidth,
    centerY = boundingBox.exactCenterY() / pictureHeight,
    width = boundingBox.width().toFloat() / pictureWidth,
    yaw = headEulerAngleY,
    roll = headEulerAngleZ,
    areEyesOpen = listOfNotNull(leftEyeOpenProbability, rightEyeOpenProbability)
        .takeIf { it.isNotEmpty() }
        ?.all { it > OPEN_EYE }
)

private fun ImageProxy.toUprightJpeg(): ByteArray {
    val picture = toBitmap()
    val turn = Matrix().apply { postRotate(imageInfo.rotationDegrees.toFloat()) }
    val upright = Bitmap.createBitmap(picture, 0, 0, picture.width, picture.height, turn, true)
    return ByteArrayOutputStream().use { output ->
        upright.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
        output.toByteArray()
    }
}
