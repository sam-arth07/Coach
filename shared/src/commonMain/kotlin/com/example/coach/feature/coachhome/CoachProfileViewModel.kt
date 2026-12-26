package com.example.coach.feature.coachhome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.auth.AuthException
import com.example.coach.core.data.CoachProfileRepository
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.UserRepository
import com.example.coach.core.session.AccountDataException
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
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
    private val userRepository: UserRepository,
    private val session: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(CoachProfileContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<CoachProfileContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var loaded = false

    fun handleIntent(intent: CoachProfileContract.Intent) {
        when (intent) {
            CoachProfileContract.Intent.Load -> {
                if (!loaded) {
                    loaded = true
                    load()
                }
            }
            CoachProfileContract.Intent.Retry -> load()
            CoachProfileContract.Intent.OnEditClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoachProfileContract.Effect.NavigateToEdit)
                }
            }
            CoachProfileContract.Intent.OnPageClicked -> openPage()
            CoachProfileContract.Intent.OnBackClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoachProfileContract.Effect.NavigateBack)
                }
            }
            CoachProfileContract.Intent.OnSwitchToLearningClicked -> switchToLearning()
            CoachProfileContract.Intent.OnSignOutClicked -> _state.update { it.copy(isSignOutDialogOpen = true) }
            CoachProfileContract.Intent.OnSignOutDismissed -> _state.update { it.copy(isSignOutDialogOpen = false) }
            CoachProfileContract.Intent.OnSignOutConfirmed -> signOut()
            CoachProfileContract.Intent.OnDeleteAccountClicked -> {
                viewModelScope.launch { _effect.emit(CoachProfileContract.Effect.NavigateToDeleteAccount) }
            }
        }
    }

    private fun openPage() {
        if (_state.value.isOpeningPage) return
        viewModelScope.launch {
            _state.update { it.copy(isOpeningPage = true) }
            try {
                _effect.emit(CoachProfileContract.Effect.NavigateToPage(userRepository.getId()))
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("SwallowedException") e: Exception) {
                _effect.emit(
                    CoachProfileContract.Effect.ShowSnackbar(
                        "Couldn't open your page. Check your connection and try again",
                        CoachSnackbarType.Error
                    )
                )
            } finally {
                _state.update { it.copy(isOpeningPage = false) }
            }
        }
    }

    // No navigation effect on success: App follows SessionManager.roleSwitches, which
    // still arrives when another screen was opened in the meantime.
    private fun switchToLearning() {
        if (_state.value.isSwitchingRole) return
        viewModelScope.launch {
            _state.update { it.copy(isSwitchingRole = true) }
            try {
                session.selectRole(UserRole.COACHEE)
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("SwallowedException") e: Exception) {
                _effect.emit(
                    CoachProfileContract.Effect.ShowSnackbar(
                        "Couldn't switch. Check your connection and try again",
                        CoachSnackbarType.Error
                    )
                )
            } finally {
                _state.update { it.copy(isSwitchingRole = false) }
            }
        }
    }

    // No navigation effect on success: App follows SessionManager.signOuts, which
    // also covers a session that ends on its own.
    private fun signOut() {
        if (_state.value.isSigningOut) return
        viewModelScope.launch {
            _state.update { it.copy(isSignOutDialogOpen = false, isSigningOut = true) }
            try {
                session.signOut()
            } catch (e: AuthException) {
                _effect.emit(CoachProfileContract.Effect.ShowSnackbar(e.message, CoachSnackbarType.Error))
            } finally {
                _state.update { it.copy(isSigningOut = false) }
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
            val categories = runCatching { coachRepository.getCategories() }.getOrDefault(emptyList())
            profileRepository.profile.collect { profile ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        photoRef = profile.photoRef,
                        galleryRefs = profile.galleryRefs,
                        name = profile.name,
                        phone = session.account?.phoneNumber,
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
                        completionPercent = profile.completionPercent,
                        hasPage = profile.missingForListing.isEmpty()
                    )
                }
            }
        }
    }
}
