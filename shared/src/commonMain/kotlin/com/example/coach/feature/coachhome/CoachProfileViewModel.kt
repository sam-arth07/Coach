package com.example.coach.feature.coachhome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.ProfileImageRepository
import com.example.coach.core.session.UserSessionRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the coach's own profile screen implementing MVI.
 *
 * Collects the live profile so edits made on EditCoachProfile are reflected
 * immediately when the user navigates back here.
 */
class CoachProfileViewModel(
    private val profileRepository: CoachProfileRepository,
    private val coachRepository: CoachRepository,
    private val profileImageRepository: ProfileImageRepository,
    private val session: UserSessionRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CoachProfileContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<CoachProfileContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var loaded = false
    private var loadedPhotoRef: String? = null
    private var loadedGalleryRefs: List<String> = emptyList()

    fun handleIntent(intent: CoachProfileContract.Intent) {
        when (intent) {
            CoachProfileContract.Intent.Load -> {
                if (!loaded) {
                    loaded = true
                    load()
                }
            }
            CoachProfileContract.Intent.OnEditClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoachProfileContract.Effect.NavigateToEdit)
                }
            }
            CoachProfileContract.Intent.OnBackClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoachProfileContract.Effect.NavigateBack)
                }
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            val categories = runCatching { coachRepository.getCategories() }.getOrDefault(emptyList())
            profileRepository.profile.collect { profile ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        name = profile.name,
                        phone = session.phoneNumber.value,
                        bio = profile.bio,
                        categoryNames = profile.categoryIds.mapNotNull { id ->
                            categories.find { c -> c.id == id }?.name
                        },
                        experienceYears = profile.experienceYears,
                        pricePerSession = profile.pricePerSession,
                        availabilitySet = profile.availabilitySet,
                        packages = profile.packages,
                        sessionDays = profile.sessionDays,
                        audienceTypes = profile.audienceTypes,
                        batchTypes = profile.batchTypes,
                        completionPercent = profile.completionPercent
                    )
                }
                // Resolve refs only when they change — refs are stable.
                val ref = profile.photoRef
                if (ref != null && ref != loadedPhotoRef) {
                    loadedPhotoRef = ref
                    val bytes = profileImageRepository.load(ref)
                    _state.update { it.copy(photoBytes = bytes) }
                }
                if (profile.galleryRefs != loadedGalleryRefs) {
                    loadedGalleryRefs = profile.galleryRefs
                    val gallery = profile.galleryRefs.mapNotNull { profileImageRepository.load(it) }
                    _state.update { it.copy(galleryPhotos = gallery) }
                }
            }
        }
    }
}
