package com.example.coach.feature.coachhome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.ProfileImageRepository
import com.example.coach.core.model.Certification
import com.example.coach.core.model.ProfileSection
import com.example.coach.core.model.SessionPackage
import com.example.coach.core.session.AccountDataException
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Edit Coach Profile Screen implementing MVI.
 */
class EditCoachProfileViewModel(
    private val profileRepository: CoachProfileRepository,
    private val coachRepository: CoachRepository,
    private val profileImageRepository: ProfileImageRepository
) : ViewModel() {

    private val _state = MutableStateFlow(EditCoachProfileContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<EditCoachProfileContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var loaded = false

    private var wasBookable = true

    /** Steps the coach saved or skipped, which don't come again this time. */
    private val visited = mutableSetOf<ProfileSection>()

    fun handleIntent(intent: EditCoachProfileContract.Intent) {
        // What is typed now wouldn't be saved, and leaving would stop halfway.
        if (_state.value.isSaving) return
        when (intent) {
            is EditCoachProfileContract.Intent.Load -> {
                if (!loaded) {
                    loaded = true
                    _state.update { it.copy(section = intent.section) }
                    load()
                }
            }
            EditCoachProfileContract.Intent.Retry -> load()
            is EditCoachProfileContract.Intent.OnNameChanged -> {
                _state.update { it.copy(name = intent.name) }
            }
            is EditCoachProfileContract.Intent.OnBioChanged -> {
                _state.update { it.copy(bio = intent.bio) }
            }
            is EditCoachProfileContract.Intent.OnProfilePhotoPicked -> uploadProfilePhoto(intent.image)
            is EditCoachProfileContract.Intent.OnPhotosPicked -> {
                uploadPickedPhotos(intent.images)
            }
            is EditCoachProfileContract.Intent.OnRemovePhotoClicked -> {
                _state.update { s ->
                    s.copy(
                        galleryRefs = s.galleryRefs
                            .toMutableList()
                            .also { it.removeAt(intent.index) }
                    )
                }
            }
            is EditCoachProfileContract.Intent.OnCategoryToggled -> {
                _state.update {
                    val selected = it.selectedCategoryIds
                    it.copy(
                        selectedCategoryIds = if (intent.categoryId in selected) {
                            selected - intent.categoryId
                        } else {
                            selected + intent.categoryId
                        }
                    )
                }
            }
            is EditCoachProfileContract.Intent.OnSubcategoryChanged -> {
                _state.update { it.copy(subcategory = intent.subcategory) }
            }
            is EditCoachProfileContract.Intent.OnDeliveryModeChanged -> {
                _state.update { it.copy(deliveryMode = intent.deliveryMode) }
            }
            is EditCoachProfileContract.Intent.OnLocationChanged -> {
                _state.update { it.copy(location = intent.location) }
            }
            is EditCoachProfileContract.Intent.OnExperienceChanged -> {
                _state.update { it.copy(experienceYears = intent.years.coerceIn(0, 30)) }
            }
            is EditCoachProfileContract.Intent.OnPriceChanged -> {
                // Digits only, capped to something sane for a per-session price.
                val digits = intent.text.filter { it.isDigit() }.take(6)
                _state.update { it.copy(priceText = digits) }
            }
            EditCoachProfileContract.Intent.OnAvailabilityToggled -> {
                _state.update { it.copy(availabilityEnabled = !it.availabilityEnabled) }
            }
            EditCoachProfileContract.Intent.OnSessionHoursClicked -> {
                viewModelScope.launch { _effect.emit(EditCoachProfileContract.Effect.NavigateToSessionHours) }
            }
            EditCoachProfileContract.Intent.OnSaveClicked -> {
                save()
            }
            EditCoachProfileContract.Intent.OnSkipClicked -> {
                goToNextStep()
            }
            EditCoachProfileContract.Intent.OnBackClicked -> {
                if (_state.value.hasUnsavedChanges) {
                    _state.update { it.copy(isConfirmingDiscard = true) }
                } else {
                    navigateBack()
                }
            }
            EditCoachProfileContract.Intent.OnDiscardConfirmed -> {
                _state.update { it.copy(isConfirmingDiscard = false) }
                navigateBack()
            }
            EditCoachProfileContract.Intent.OnDiscardDismissed -> {
                _state.update { it.copy(isConfirmingDiscard = false) }
            }
            // Package draft intents
            is EditCoachProfileContract.Intent.OnNewPackageNameChanged -> {
                _state.update { it.copy(newPackageName = intent.name) }
            }
            is EditCoachProfileContract.Intent.OnNewPackageHourlyChanged -> {
                val digits = intent.hourly.filter { c -> c.isDigit() }.take(6)
                _state.update { it.copy(newPackageHourly = digits) }
            }
            is EditCoachProfileContract.Intent.OnNewPackageMonthlyChanged -> {
                val digits = intent.monthly.filter { c -> c.isDigit() }.take(7)
                _state.update { it.copy(newPackageMonthly = digits) }
            }
            is EditCoachProfileContract.Intent.OnNewPackageNoteChanged -> {
                _state.update { it.copy(newPackageNote = intent.note) }
            }
            EditCoachProfileContract.Intent.OnAddPackageClicked -> {
                addPackage()
            }
            is EditCoachProfileContract.Intent.OnRemovePackageClicked -> {
                _state.update { s ->
                    s.copy(packages = s.packages.toMutableList().also { it.removeAt(intent.index) })
                }
            }
            // Toggle intents
            is EditCoachProfileContract.Intent.OnAudienceToggled -> {
                _state.update {
                    val types = it.selectedAudienceTypes
                    it.copy(
                        selectedAudienceTypes = if (intent.audience in types) types - intent.audience else types + intent.audience
                    )
                }
            }
            is EditCoachProfileContract.Intent.OnBatchTypeToggled -> {
                _state.update {
                    val types = it.selectedBatchTypes
                    it.copy(
                        selectedBatchTypes = if (intent.batchType in types) types - intent.batchType else types + intent.batchType
                    )
                }
            }
            // Certification draft intents
            is EditCoachProfileContract.Intent.OnNewCertificationNameChanged -> {
                _state.update { it.copy(newCertificationName = intent.name) }
            }
            is EditCoachProfileContract.Intent.OnNewCertificationIssuerChanged -> {
                _state.update { it.copy(newCertificationIssuer = intent.issuer) }
            }
            EditCoachProfileContract.Intent.OnAddCertificationClicked -> {
                addCertification()
            }
            is EditCoachProfileContract.Intent.OnRemoveCertificationClicked -> {
                _state.update { s ->
                    if (intent.index !in s.certifications.indices) return@update s
                    s.copy(
                        certifications = s.certifications.toMutableList().also { it.removeAt(intent.index) }
                    )
                }
            }
        }
    }

    private fun navigateBack() {
        viewModelScope.launch { _effect.emit(EditCoachProfileContract.Effect.NavigateBack) }
    }

    /** Says what is wrong if it can't be added. */
    private fun addPackage(): Boolean {
        val s = _state.value
        val name = s.newPackageName.trim()
        val hourly = s.newPackageHourly.toIntOrNull() ?: 0
        val monthly = s.newPackageMonthly.toIntOrNull() ?: 0
        val problem = when {
            name.isBlank() -> "Package name cannot be empty"
            hourly <= 0 -> "Enter a valid hourly price"
            monthly <= 0 -> "Enter a valid monthly price"
            else -> null
        }
        if (problem != null) {
            showProblem(problem)
            return false
        }
        val newPackage = SessionPackage(
            name = name,
            hourlyPrice = hourly,
            monthlyPrice = monthly,
            note = s.newPackageNote.trim().ifBlank { null }
        )
        _state.update {
            it.copy(
                packages = it.packages + newPackage,
                newPackageName = "",
                newPackageHourly = "",
                newPackageMonthly = "",
                newPackageNote = ""
            )
        }
        return true
    }

    /** Says what is wrong if it can't be added. */
    private fun addCertification(): Boolean {
        val s = _state.value
        val name = s.newCertificationName.trim()
        val issuer = s.newCertificationIssuer.trim()
        if (name.isBlank() || issuer.isBlank()) {
            showProblem(if (name.isBlank()) "Certification name cannot be empty" else "Issuing body cannot be empty")
            return false
        }
        _state.update {
            it.copy(
                certifications = it.certifications + Certification(name = name, issuer = issuer),
                newCertificationName = "",
                newCertificationIssuer = ""
            )
        }
        return true
    }

    private fun showProblem(message: String) {
        viewModelScope.launch {
            _effect.emit(EditCoachProfileContract.Effect.ShowSnackbar(message, CoachSnackbarType.Error))
        }
    }

    /** Whoever typed one and went on to save meant to keep it. */
    private fun addDrafts(): Boolean =
        (!_state.value.hasPackageDraft || addPackage()) && (!_state.value.hasCertificationDraft || addCertification())

    /** Shows the next open step of the saved profile, or leaves after the last. */
    private fun goToNextStep() {
        val current = _state.value.section ?: return
        visited += current
        val profile = profileRepository.profile.value
        val next = profile.setupSteps.firstOrNull { it !in visited }
        if (next != null && next != ProfileSection.SESSION_DAYS) {
            _state.update {
                it.copy(
                    section = next,
                    steps = profile.checklist(),
                    saved = it.saved?.copy(section = next, steps = profile.checklist())
                )
            }
            return
        }
        viewModelScope.launch {
            if (next == null && !wasBookable && profile.isBookable) {
                _effect.emit(EditCoachProfileContract.Effect.NavigateToReady)
                return@launch
            }
            if (profile.isComplete) {
                _effect.emit(
                    EditCoachProfileContract.Effect.ShowSnackbar("Your profile is complete", CoachSnackbarType.Success)
                )
            }
            _effect.emit(
                if (next == null) {
                    EditCoachProfileContract.Effect.NavigateBack
                } else {
                    EditCoachProfileContract.Effect.ContinueWithSessionHours
                }
            )
        }
    }

    private fun uploadProfilePhoto(image: ByteArray) {
        if (_state.value.isUploadingProfilePhoto) return
        viewModelScope.launch {
            _state.update { it.copy(isUploadingProfilePhoto = true) }
            try {
                val ref = profileImageRepository.upload(image)
                _state.update { it.copy(photoRef = ref) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _effect.emit(
                    EditCoachProfileContract.Effect.ShowSnackbar(
                        e.message ?: "Couldn't upload photo",
                        CoachSnackbarType.Error
                    )
                )
            } finally {
                _state.update { it.copy(isUploadingProfilePhoto = false) }
            }
        }
    }

    private fun uploadPickedPhotos(images: List<ByteArray>) {
        if (images.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(isUploadingPhotos = true) }
            try {
                // One at a time, so a failure keeps the photos already uploaded.
                images.forEach { bytes ->
                    val ref = profileImageRepository.upload(bytes)
                    _state.update { it.copy(galleryRefs = it.galleryRefs + ref) }
                }
                _state.update { it.copy(isUploadingPhotos = false) }
            } catch (e: Exception) {
                _state.update { it.copy(isUploadingPhotos = false) }
                _effect.emit(
                    EditCoachProfileContract.Effect.ShowSnackbar(
                        e.message ?: "Couldn't upload photo",
                        CoachSnackbarType.Error
                    )
                )
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                profileRepository.ensureLoaded()
            } catch (e: AccountDataException) {
                _state.update { it.copy(isLoading = false, error = e.message) }
                return@launch
            }
            val profile = profileRepository.profile.value
            wasBookable = profile.isBookable
            val categories = runCatching { coachRepository.getCategories() }.getOrDefault(emptyList())
            _state.update {
                it.copy(
                    isLoading = false,
                    name = profile.name,
                    photoRef = profile.photoRef,
                    bio = profile.bio,
                    galleryRefs = profile.galleryRefs,
                    selectedCategoryIds = profile.categoryIds.toSet(),
                    subcategory = profile.subcategory ?: "",
                    deliveryMode = profile.deliveryMode,
                    location = profile.location,
                    experienceYears = profile.experienceYears ?: 0,
                    priceText = profile.pricePerSession?.toString() ?: "",
                    availabilityEnabled = profile.availabilitySet,
                    allCategories = categories,
                    steps = profile.checklist(),
                    packages = profile.packages,
                    selectedAudienceTypes = profile.audienceTypes.toSet(),
                    selectedBatchTypes = profile.batchTypes.toSet(),
                    certifications = profile.certifications
                )
            }
            _state.update { it.copy(saved = it) }
        }
    }

    private fun save() {
        // The form is only filled in once the profile has loaded.
        val isReady = _state.value.let { !it.isLoading && it.error == null && it.canSave }
        if (!isReady || !addDrafts()) return
        val current = _state.value
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            val existing = profileRepository.profile.value
            try {
                profileRepository.update(
                    existing.copy(
                        // Blank name falls back to the model default rather than erasing it.
                        name = current.name.trim().ifBlank { existing.name },
                        photoRef = current.photoRef,
                        photoDone = existing.photoDone || current.photoRef != null,
                        bio = current.bio.trim(),
                        galleryRefs = current.galleryRefs,
                        categoryIds = current.selectedCategoryIds.toList(),
                        subcategory = current.subcategory.trim().ifBlank { null },
                        deliveryMode = current.deliveryMode,
                        location = current.location.trim(),
                        // 0 on the slider means "not set" — keeps the checklist honest.
                        experienceYears = current.experienceYears.takeIf { it > 0 },
                        pricePerSession = current.priceText.toIntOrNull(),
                        availabilitySet = current.availabilityEnabled,
                        packages = current.packages,
                        audienceTypes = current.selectedAudienceTypes.toList(),
                        batchTypes = current.selectedBatchTypes.toList(),
                        certifications = current.certifications
                    )
                )
                if (current.section != null) {
                    _state.update { it.copy(isSaving = false, saved = current.copy(saved = null)) }
                    goToNextStep()
                    return@launch
                }
                _state.update { it.copy(isSaving = false) }
                _effect.emit(
                    EditCoachProfileContract.Effect.ShowSnackbar(
                        "Profile saved",
                        CoachSnackbarType.Success
                    )
                )
                _effect.emit(EditCoachProfileContract.Effect.NavigateBack)
            } catch (e: Exception) {
                _state.update { it.copy(isSaving = false) }
                _effect.emit(
                    EditCoachProfileContract.Effect.ShowSnackbar(
                        e.message ?: "Couldn't save profile",
                        CoachSnackbarType.Error
                    )
                )
            }
        }
    }
}
