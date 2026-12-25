package com.example.coach.feature.coacheehome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.CoacheeProfileRepository
import com.example.coach.core.data.ProfileImageRepository
import com.example.coach.core.data.QueriesRepository
import com.example.coach.core.model.Coach
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.session.AccountDataException
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Coachee Home Screen implementing MVI.
 */
class CoacheeHomeViewModel(
    private val coachRepository: CoachRepository,
    session: SessionManager,
    private val profileRepository: CoacheeProfileRepository,
    private val profileImageRepository: ProfileImageRepository,
    private val queriesRepository: QueriesRepository
) : ViewModel() {

    private val _state = MutableStateFlow(
        CoacheeHomeContract.State(isGuest = session.activeRole == UserRole.GUEST)
    )
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<CoacheeHomeContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var searchJob: Job? = null

    /** Last resolved photo ref — avoids re-fetching bytes on unrelated profile updates. */
    private var loadedPhotoRef: String? = null

    init {
        loadHome()
        // A guest can sign in from here and come back to this same screen.
        viewModelScope.launch {
            session.state.collect {
                _state.update { it.copy(isGuest = session.activeRole == UserRole.GUEST) }
            }
        }
        viewModelScope.launch {
            queriesRepository.threads(asCoach = false).collect { threads ->
                _state.update { it.copy(unreadQueries = threads.any { t -> t.unread }) }
            }
        }
        // Live identity for the header: real name + onboarding selfie.
        viewModelScope.launch {
            profileRepository.profile.collect { profile ->
                _state.update {
                    it.copy(greetingName = profile.name.ifBlank { "there" })
                }
                val ref = profile.photoRef
                if (ref != null && ref != loadedPhotoRef) {
                    loadedPhotoRef = ref
                    val bytes = profileImageRepository.load(ref)
                    _state.update { it.copy(photoBytes = bytes) }
                }
            }
        }
    }

    fun handleIntent(intent: CoacheeHomeContract.Intent) {
        when (intent) {
            is CoacheeHomeContract.Intent.OnSearchQueryChanged -> onSearchQueryChanged(intent.query)

            is CoacheeHomeContract.Intent.OnCategoryClicked -> viewModelScope.launch {
                _effect.emit(CoacheeHomeContract.Effect.NavigateToCoachList(intent.categoryId))
            }

            is CoacheeHomeContract.Intent.OnCoachClicked -> viewModelScope.launch {
                _effect.emit(CoacheeHomeContract.Effect.NavigateToCoachDetail(intent.coachId))
            }

            CoacheeHomeContract.Intent.OnGalleryClicked -> viewModelScope.launch {
                _effect.emit(CoacheeHomeContract.Effect.NavigateToGallery)
            }

            CoacheeHomeContract.Intent.Refresh -> loadHome()

            // Filter sheet
            CoacheeHomeContract.Intent.OnFilterChipClicked ->
                _state.update { it.copy(isFilterSheetOpen = true) }

            CoacheeHomeContract.Intent.OnFilterSheetDismissed ->
                _state.update { it.copy(isFilterSheetOpen = false) }

            is CoacheeHomeContract.Intent.OnFiltersApplied -> _state.update { s ->
                s.copy(
                    filters = intent.filters,
                    isFilterSheetOpen = false,
                    filteredCoaches = computeFilteredCoaches(
                        all = s.allCoaches,
                        filters = intent.filters,
                        selectedLocation = s.selectedLocation
                    )
                )
            }

            // Location sheet
            CoacheeHomeContract.Intent.OnLocationClicked ->
                _state.update { it.copy(isLocationSheetOpen = true) }

            is CoacheeHomeContract.Intent.OnLocationSelected -> _state.update { s ->
                s.copy(
                    selectedLocation = intent.location,
                    isLocationSheetOpen = false,
                    filteredCoaches = computeFilteredCoaches(
                        all = s.allCoaches,
                        filters = s.filters,
                        selectedLocation = intent.location
                    )
                )
            }

            CoacheeHomeContract.Intent.OnLocationSheetDismissed ->
                _state.update { it.copy(isLocationSheetOpen = false) }

            // Promo banner
            CoacheeHomeContract.Intent.OnPromoBannerDismissed ->
                _state.update { it.copy(promoBannerDismissed = true) }

            // Quick actions
            CoacheeHomeContract.Intent.OnQueriesClicked -> viewModelScope.launch {
                _effect.emit(CoacheeHomeContract.Effect.NavigateToQueries)
            }

            CoacheeHomeContract.Intent.OnBecomeCoachClicked -> viewModelScope.launch {
                _effect.emit(CoacheeHomeContract.Effect.NavigateToWelcome)
            }

            CoacheeHomeContract.Intent.OnProfileClicked -> viewModelScope.launch {
                _effect.emit(CoacheeHomeContract.Effect.NavigateToCoacheeProfile)
            }
        }
    }

    private fun loadHome() {
        // Only the greeting and photo depend on it, so a failure isn't shown here.
        viewModelScope.launch {
            try {
                profileRepository.ensureLoaded()
            } catch (@Suppress("SwallowedException") e: AccountDataException) {
                // Tried again on the next refresh or when the profile is opened.
            }
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val categories = coachRepository.getCategories()
                val featured = coachRepository.getFeaturedCoaches()
                val all = coachRepository.getRankedCoaches(categoryId = null)
                _state.update { s ->
                    s.copy(
                        isLoading = false,
                        categories = categories,
                        featuredCoaches = featured,
                        allCoaches = all,
                        filteredCoaches = computeFilteredCoaches(
                            all = all,
                            filters = s.filters,
                            selectedLocation = s.selectedLocation
                        )
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Couldn't load coaches") }
            }
        }
    }

    private fun onSearchQueryChanged(query: String) {
        _state.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        if (query.isBlank()) {
            _state.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            _state.update { it.copy(isSearching = true) }
            val results = runCatching { coachRepository.searchCoaches(query) }.getOrDefault(emptyList())
            _state.update { it.copy(searchResults = results, isSearching = false) }
        }
    }

    /**
     * Applies location pre-filter then the user-controlled [CoachFilters].
     *
     * Location semantics: if [selectedLocation] is "Anywhere" all coaches pass;
     * otherwise only coaches whose [Coach.location] matches OR who offer remote /
     * hybrid delivery (they can reach any learner).
     */
    private fun computeFilteredCoaches(
        all: List<Coach>,
        filters: CoachFilters,
        selectedLocation: String
    ): List<Coach> {
        val locationFiltered = if (selectedLocation == "Anywhere") {
            all
        } else {
            all.filter { coach ->
                coach.location == selectedLocation ||
                    coach.deliveryMode == DeliveryMode.REMOTE ||
                    coach.deliveryMode == DeliveryMode.BOTH
            }
        }
        return locationFiltered.applyFilters(filters)
    }
}
