package com.example.coach.core.camera

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AutoCaptureTest {
    private val capture = AutoCapture()
    private val good = FaceSighting(centerX = 0.5f, centerY = 0.5f, width = 0.5f)

    /** Shows [face] every 100 ms, the last time at [until]. */
    private fun show(face: FaceSighting?, from: Long, until: Long): AutoCapture.Aim =
        (from..until step 100).map { capture.onFaces(listOfNotNull(face), it) }.last()

    @Test
    fun completesOnceTheFaceHeldStillLongEnough() {
        val almost = show(good, 0, AutoCapture.HOLD_MILLIS - 100)
        assertEquals(FaceHint.HoldStill, almost.hint)
        assertTrue(almost.progress in 0.8f..0.99f)
        assertFalse(almost.isComplete)

        assertTrue(show(good, AutoCapture.HOLD_MILLIS, AutoCapture.HOLD_MILLIS).isComplete)
    }

    @Test
    fun saysWhatToChange() {
        val hints = mapOf(
            good.copy(width = 0.2f) to FaceHint.TooFar,
            good.copy(width = 0.9f) to FaceHint.TooClose,
            good.copy(centerX = 0.8f) to FaceHint.OffCenter,
            good.copy(centerY = 0.2f) to FaceHint.OffCenter,
            good.copy(yaw = -30f) to FaceHint.Turned,
            good.copy(roll = 30f) to FaceHint.Turned,
            good.copy(areEyesOpen = false) to FaceHint.EyesClosed
        )
        hints.forEach { (face, hint) ->
            assertEquals(AutoCapture.Aim(hint), capture.onFaces(listOf(face), 0), "$face")
        }
        assertEquals(FaceHint.NoFace, capture.onFaces(emptyList(), 0).hint)
        assertEquals(FaceHint.TooMany, capture.onFaces(listOf(good, good), 0).hint)
    }

    @Test
    fun aBlinkKeepsTheHoldGoing() {
        show(good, 0, 600)
        val blink = capture.onFaces(listOf(good.copy(areEyesOpen = false)), 700)
        assertEquals(FaceHint.HoldStill, blink.hint)
        assertTrue(show(good, 800, AutoCapture.HOLD_MILLIS).isComplete)
    }

    @Test
    fun neverCompletesOnAPictureWithoutAGoodFace() {
        show(good, 0, AutoCapture.HOLD_MILLIS - 1)
        assertFalse(capture.onFaces(emptyList(), AutoCapture.HOLD_MILLIS).isComplete)
    }

    @Test
    fun lookingAwayStartsOver() {
        show(good, 0, 1_000)
        assertEquals(FaceHint.NoFace, show(null, 1_100, 1_500).hint)
        assertEquals(0f, capture.onFaces(listOf(good), 1_600).progress)
    }

    @Test
    fun timeWithoutAnyPictureDoesNotCount() {
        show(good, 0, 600)
        assertEquals(0f, capture.onFaces(listOf(good), 5_000).progress)
    }

    @Test
    fun movingStartsOverWithoutChangingTheHint() {
        show(good, 0, 1_000)
        val moved = capture.onFaces(listOf(good.copy(centerX = 0.62f)), 1_100)
        assertEquals(AutoCapture.Aim(FaceHint.HoldStill, 0f), moved)
    }
}
