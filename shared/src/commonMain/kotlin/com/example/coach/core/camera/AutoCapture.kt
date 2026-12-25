package com.example.coach.core.camera

import kotlin.math.abs

/**
 * A face in the camera picture.
 *
 * @param centerX Where its middle is, from 0 (left edge) to 1. [centerY] is the same from the top.
 * @param width How much of the picture's width it takes up, from 0 to 1.
 * @param yaw Degrees turned to the side; 0 looks straight at the camera.
 * @param roll Degrees tilted towards a shoulder.
 * @param areEyesOpen Null where the platform can't tell.
 */
data class FaceSighting(
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val yaw: Float = 0f,
    val roll: Float = 0f,
    val areEyesOpen: Boolean? = null
)

/** What the person should do to get a good photo. */
enum class FaceHint(val message: String) {
    NoFace("Put your face in the frame"),
    TooMany("Just you in the frame, please"),
    TooFar("Move closer"),
    TooClose("Move back a little"),
    OffCenter("Center your face"),
    Turned("Look straight ahead"),
    EyesClosed("Open your eyes"),
    HoldStill("Hold still")
}

/**
 * Decides when to take a selfie: once one face has been well placed for [HOLD_MILLIS].
 *
 * Feed it every look at the picture with [onFaces]. It knows nothing about cameras or the clock.
 */
class AutoCapture {
    /** @param progress How far the hold is, from 0 to 1. At 1 it is time to take the photo. */
    data class Aim(val hint: FaceHint, val progress: Float = 0f) {
        val isComplete: Boolean get() = progress >= 1f
    }

    private var heldSince: Long? = null
    private var lastGoodAt = 0L
    private var anchor: FaceSighting? = null
    private var lastProgress = 0f

    fun onFaces(faces: List<FaceSighting>, atMillis: Long): Aim {
        val hint = hintFor(faces)
        val face = faces.singleOrNull()
        return if (hint == FaceHint.HoldStill && face != null) hold(face, atMillis) else miss(hint, atMillis)
    }

    /** Starts over, for another photo. */
    fun reset() {
        heldSince = null
        anchor = null
        lastProgress = 0f
    }

    private fun hold(face: FaceSighting, atMillis: Long): Aim {
        val isMoving = anchor?.let { it.distanceTo(face) > MAX_MOVEMENT } ?: true
        // Nothing is seen while the app is hidden or a dialog is open, and that isn't holding still.
        val isStale = atMillis - lastGoodAt > GRACE_MILLIS
        if (isMoving || isStale) {
            anchor = face
            heldSince = atMillis
        }
        lastGoodAt = atMillis
        val held = atMillis - (heldSince ?: atMillis)
        lastProgress = (held.toFloat() / HOLD_MILLIS).coerceIn(0f, 1f)
        return Aim(FaceHint.HoldStill, lastProgress)
    }

    // A blink or a single picture without a face shouldn't start the hold over.
    private fun miss(hint: FaceHint, atMillis: Long): Aim {
        if (heldSince != null && atMillis - lastGoodAt <= GRACE_MILLIS) {
            return Aim(FaceHint.HoldStill, lastProgress.coerceAtMost(ALMOST_DONE))
        }
        reset()
        return Aim(hint)
    }

    private fun hintFor(faces: List<FaceSighting>): FaceHint {
        val face = faces.singleOrNull()
            ?: return if (faces.isEmpty()) FaceHint.NoFace else FaceHint.TooMany
        return when {
            face.width < MIN_WIDTH -> FaceHint.TooFar
            face.width > MAX_WIDTH -> FaceHint.TooClose
            face.isOffCenter() -> FaceHint.OffCenter
            abs(face.yaw) > MAX_ANGLE || abs(face.roll) > MAX_ANGLE -> FaceHint.Turned
            face.areEyesOpen == false -> FaceHint.EyesClosed
            else -> FaceHint.HoldStill
        }
    }

    private fun FaceSighting.isOffCenter(): Boolean =
        abs(centerX - 0.5f) > MAX_OFFSET || abs(centerY - 0.5f) > MAX_OFFSET

    private fun FaceSighting.distanceTo(other: FaceSighting): Float =
        maxOf(abs(centerX - other.centerX), abs(centerY - other.centerY), abs(width - other.width))

    companion object {
        const val HOLD_MILLIS = 1_200L
        const val GRACE_MILLIS = 250L
        private const val ALMOST_DONE = 0.99f
        private const val MIN_WIDTH = 0.32f
        private const val MAX_WIDTH = 0.75f
        private const val MAX_OFFSET = 0.15f
        private const val MAX_ANGLE = 18f
        private const val MAX_MOVEMENT = 0.08f
    }
}
