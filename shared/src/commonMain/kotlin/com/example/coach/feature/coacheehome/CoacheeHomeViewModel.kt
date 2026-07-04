package com.example.coach.feature.coacheehome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.session.UserRole
import com.example.coach.core.session.UserSessionRepository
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
    session: UserSessionRepository
) : ViewModel() {

    private val _state = MutableStateFlow(
        CoacheeHomeContract.State(isGuest = session.activeRole.value == UserRole.GUEST)
    )
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<CoacheeHomeContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var searchJob: Job? = null

    init {
        loadHome()
    }

    fun handleIntent(intent: CoacheeHomeContract.Intent) {
        when (intent) {
            is CoacheeHomeContract.Intent.OnSearchQueryChanged -> {
                onSearchQueryChanged(intent.query)
            }
            is CoacheeHomeContract.Intent.OnCategoryClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoacheeHomeContract.Effect.NavigateToCoachList(intent.categoryId))
                }
            }
            is CoacheeHomeContract.Intent.OnCoachClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoacheeHomeContract.Effect.NavigateToCoachDetail(intent.coachId))
                }
            }
            CoacheeHomeContract.Intent.OnGalleryClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoacheeHomeContract.Effect.NavigateToGallery)
                }
            }
            CoacheeHomeContract.Intent.Refresh -> {
                loadHome()
            }
        }
    }

    private fun loadHome() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val categories = coachRepository.getCategories()
            val featured = coachRepository.getFeaturedCoaches()
            _state.update {
                it.copy(
                    isLoading = false,
                    categories = categories,
                    featuredCoaches = featured
                )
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
            val results = coachRepository.searchCoaches(query)
            _state.update { it.copy(searchResults = results, isSearching = false) }
        }
    }
}
