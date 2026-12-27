package com.example.coach.feature.coacheehome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.BookingRepository
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.data.SavedCoachRepository
import com.example.coach.core.model.Coach
import com.example.coach.core.session.SessionManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the per-category (or all-coaches) Coach List Screen.
 *
 * Category id arrives via [CoachListContract.Intent.Load]; null means browse
 * all. A sentinel flag prevents re-loading the same category on recomposition.
 */
class CoachListViewModel(
    private val coachRepository: CoachRepository,
    private val bookingRepository: BookingRepository,
    private val savedCoachRepository: SavedCoachRepository,
    private val session: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(CoachListContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<CoachListContract.Effect>()
    val effect = _effect.asSharedFlow()

    /** Sentinel: distinguish "never loaded" (UNSET) from "loaded with null". */
    private var initialLoadDone = false
    private var currentCategoryId: String? = null

    init {
        viewModelScope.launch {
            savedCoachRepository.saved.collect { saved ->
                _state.update { it.copy(savedIds = saved.mapTo(mutableSetOf()) { coach -> coach.id }) }
            }
        }
        // The list works without them, so a failure isn't shown.
        viewModelScope.launch {
            bookingRepository.nextFreeTimes().collect { result ->
                result.onSuccess { times ->
                    _state.update { it.copy(nextFree = times, filteredCoaches = it.coaches.applyFilters(it.filters, times)) }
                }
            }
        }
    }

    fun handleIntent(intent: CoachListContract.Intent) {
        when (intent) {
            is CoachListContract.Intent.Load -> {
                if (!initialLoadDone || currentCategoryId != intent.categoryId) {
                    initialLoadDone = true
                    currentCategoryId = intent.categoryId
                    load(intent.categoryId)
                }
            }

            is CoachListContract.Intent.OnCoachClicked -> viewModelScope.launch {
                _effect.emit(CoachListContract.Effect.NavigateToCoachDetail(intent.coachId))
            }

            is CoachListContract.Intent.OnSaveClicked -> toggleSaved(intent.coach)

            CoachListContract.Intent.OnBackClicked -> viewModelScope.launch {
                _effect.emit(CoachListContract.Effect.NavigateBack)
            }

            CoachListContract.Intent.Refresh -> {
                if (initialLoadDone) load(currentCategoryId)
            }

            // Filter sheet
            is CoachListContract.Intent.OnFilterChipClicked ->
                _state.update { it.copy(openFilterSection = intent.section) }

            CoachListContract.Intent.OnFilterSheetDismissed ->
                _state.update { it.copy(openFilterSection = null) }

            is CoachListContract.Intent.OnFiltersApplied -> _state.update { s ->
                s.copy(
                    filters = intent.filters,
                    openFilterSection = null,
                    filteredCoaches = s.coaches.applyFilters(intent.filters, s.nextFree)
                )
            }
        }
    }

    private fun toggleSaved(coach: Coach) {
        viewModelScope.launch {
            if (session.account == null) {
                _effect.emit(CoachListContract.Effect.ShowSnackbar("Sign in to save coaches"))
                _effect.emit(CoachListContract.Effect.NavigateToWelcome)
                return@launch
            }
            savedCoachRepository.trySetSaved(coach, isSaved = coach.id !in _state.value.savedIds)
        }
    }

    private fun load(categoryId: String?) {
        viewModelScope.launch { savedCoachRepository.tryRefresh() }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val coaches = coachRepository.getRankedCoaches(categoryId)

                val categoryName = when {
                    categoryId == null -> "All Coaches"
                    else -> coachRepository.getCategories()
                        .find { it.id == categoryId }?.name ?: ""
                }

                _state.update { s ->
                    s.copy(
                        isLoading = false,
                        categoryName = categoryName,
                        coaches = coaches,
                        filteredCoaches = coaches.applyFilters(s.filters, s.nextFree)
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Couldn't load coaches") }
            }
        }
    }
}
