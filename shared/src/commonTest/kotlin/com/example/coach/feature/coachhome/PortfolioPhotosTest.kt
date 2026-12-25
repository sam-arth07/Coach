package com.example.coach.feature.coachhome

import com.example.coach.core.data.MockCoachProfileRepository
import com.example.coach.core.data.MockCoachRepository
import com.example.coach.core.data.ProfileImageRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class PortfolioPhotosTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    /** Editing used to download every photo first, and saving deleted any that failed. */
    @Test
    fun editingKeepsSavedPhotosAndThoseUploadedBeforeAFailure() = runTest {
        val profiles = MockCoachProfileRepository()
        profiles.update(profiles.profile.value.copy(galleryRefs = listOf("saved")))
        val uploadsThenFails = object : ProfileImageRepository {
            override suspend fun upload(bytes: ByteArray): String =
                if (bytes.isEmpty()) error("offline") else "uploaded-${bytes.size}"
        }
        val viewModel = EditCoachProfileViewModel(profiles, MockCoachRepository(profiles), uploadsThenFails)
        viewModel.handleIntent(EditCoachProfileContract.Intent.Load(null))
        advanceUntilIdle()

        val picked = listOf(ByteArray(1), ByteArray(0), ByteArray(2))
        viewModel.handleIntent(EditCoachProfileContract.Intent.OnPhotosPicked(picked))
        advanceUntilIdle()
        assertFalse(viewModel.state.value.isUploadingPhotos)

        viewModel.handleIntent(EditCoachProfileContract.Intent.OnSaveClicked)
        advanceUntilIdle()
        assertEquals(listOf("saved", "uploaded-1"), profiles.profile.value.galleryRefs)
    }
}
