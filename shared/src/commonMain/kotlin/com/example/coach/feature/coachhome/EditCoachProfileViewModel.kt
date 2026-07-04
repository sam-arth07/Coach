package com.example.coach.feature.coachhome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.model.ProfileSection
import com.example.coach.designsystem.components.CoachSnackbarType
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
    private val coachRepository: CoachRepository
) : ViewModel() {

    private val _state = MutableStateFlow(EditCoachProfileContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<EditCoachProfileContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var loaded = false

    fun handleIntent(intent: EditCoachProfileContract.Intent) {
        when (intent) {
            is EditCoachProfileContract.Intent.Load -> {
                if (!loaded) {
                    loaded = true
                    load(intent.section)
                }
            }
            is EditCoachProfileContract.Intent.OnBioChanged -> {
                _state.update { it.copy(bio = intent.bio) }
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
            EditCoachProfileContract.Intent.OnSaveClicked -> {
                save()
            }
            EditCoachProfileContract.Intent.OnBackClicked -> {
                viewModelScope.launch {
                    _effect.emit(EditCoachProfileContract.Effect.NavigateBack)
                }
            }
        }
    }

    private fun load(section: ProfileSection?) {
        viewModelScope.launch {
            val profile = profileRepository.profile.value
            val categories = coachRepository.getCategories()
            _state.update {
                it.copy(
                    isLoading = false,
                    bio = profile.bio,
                    selectedCategoryIds = profile.categoryIds.toSet(),
                    experienceYears = profile.experienceYears ?: 0,
                    priceText = profile.pricePerSession?.toString() ?: "",
                    availabilityEnabled = profile.availabilitySet,
                    allCategories = categories,
                    focusSection = section
                )
            }
        }
    }

    private fun save() {
        viewModelScope.launch {
            val current = _state.value
            _state.update { it.copy(isSaving = true) }
            val existing = profileRepository.profile.value
            profileRepository.update(
                existing.copy(
                    bio = current.bio.trim(),
                    categoryIds = current.selectedCategoryIds.toList(),
                    // 0 on the slider means "not set" — keeps the checklist honest.
                    experienceYears = current.experienceYears.takeIf { it > 0 },
                    pricePerSession = current.priceText.toIntOrNull(),
                    availabilitySet = current.availabilityEnabled
                )
            )
            _state.update { it.copy(isSaving = false) }
            _effect.emit(
                EditCoachProfileContract.Effect.ShowSnackbar(
                    "Profile saved",
                    CoachSnackbarType.Success
                )
            )
            _effect.emit(EditCoachProfileContract.Effect.NavigateBack)
        }
    }
}
