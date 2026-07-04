package com.example.coach.feature.coacheehome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.CoachRepository
import com.example.coach.core.model.Coach
import com.example.coach.core.model.DeliveryMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the per-category Coach List Screen implementing MVI.
 * The category id arrives via the Load intent (sent from the route entry),
 * establishing the route-arg-into-ViewModel pattern.
 */
class CoachListViewModel(
    private val coachRepository: CoachRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CoachListContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<CoachListContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var categoryId: String? = null

    fun handleIntent(intent: CoachListContract.Intent) {
        when (intent) {
            is CoachListContract.Intent.Load -> {
                if (categoryId != intent.categoryId) {
                    categoryId = intent.categoryId
                    load(intent.categoryId)
                }
            }
            is CoachListContract.Intent.OnDeliveryFilterChanged -> {
                _state.update {
                    it.copy(
                        selectedDeliveryTab = intent.tabIndex,
                        filteredCoaches = applyFilter(it.coaches, intent.tabIndex)
                    )
                }
            }
            is CoachListContract.Intent.OnCoachClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoachListContract.Effect.NavigateToCoachDetail(intent.coachId))
                }
            }
            CoachListContract.Intent.OnBackClicked -> {
                viewModelScope.launch {
                    _effect.emit(CoachListContract.Effect.NavigateBack)
                }
            }
            CoachListContract.Intent.Refresh -> {
                categoryId?.let { load(it) }
            }
        }
    }

    private fun load(categoryId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val categoryName = coachRepository.getCategories()
                .find { it.id == categoryId }?.name ?: ""
            val coaches = coachRepository.getCoachesByCategory(categoryId)
            _state.update {
                it.copy(
                    isLoading = false,
                    categoryName = categoryName,
                    coaches = coaches,
                    filteredCoaches = applyFilter(coaches, it.selectedDeliveryTab)
                )
            }
        }
    }

    private fun applyFilter(coaches: List<Coach>, tabIndex: Int): List<Coach> = when (tabIndex) {
        1 -> coaches.filter { it.deliveryMode == DeliveryMode.REMOTE || it.deliveryMode == DeliveryMode.BOTH }
        2 -> coaches.filter { it.deliveryMode == DeliveryMode.IN_PERSON || it.deliveryMode == DeliveryMode.BOTH }
        else -> coaches
    }
}
