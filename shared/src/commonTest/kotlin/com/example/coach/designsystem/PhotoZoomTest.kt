package com.example.coach.designsystem

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.example.coach.designsystem.components.panWithin
import kotlin.test.Test
import kotlin.test.assertEquals

class PhotoZoomTest {
    private val phone = Size(1000f, 2000f)
    private val landscape = Size(400f, 300f)
    private val farAway = Offset(9999f, -9999f)

    @Test
    fun aWholePhotoStaysInTheMiddle() {
        assertEquals(Offset.Zero, panWithin(farAway, phone, landscape, zoom = 1f))
    }

    @Test
    fun aPhotoLowerThanTheScreenMovesSidewaysOnly() {
        // Drawn 1000 by 750, so 2000 by 1500 when enlarged.
        assertEquals(Offset(500f, 0f), panWithin(farAway, phone, landscape, zoom = 2f))
    }

    @Test
    fun aPhotoLargerThanTheScreenMovesUpToItsEdges() {
        assertEquals(Offset(1500f, -500f), panWithin(farAway, phone, landscape, zoom = 4f))
    }

    @Test
    fun aPhotoThatHasNotLoadedDoesNotMove() {
        assertEquals(Offset.Zero, panWithin(farAway, phone, Size.Unspecified, zoom = 4f))
    }
}
