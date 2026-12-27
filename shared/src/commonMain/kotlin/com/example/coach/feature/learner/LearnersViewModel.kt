package com.example.coach.feature.learner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.LearnerRepository
import com.example.coach.core.model.ListedLearner
import com.example.coach.designsystem.components.CoachSnackbarType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val PAGE_SIZE = 20

/** The most the backend sends at once. */
private const val MAX_PAGE_SIZE = 100

/** With fewer than this, everyone is found at a glance. */
private const val MIN_TO_SEARCH = 6

private const val SEARCH_DEBOUNCE_MS = 300L

/** ViewModel for the list of a coach's learners, implementing MVI via [LearnersContract]. */
class LearnersViewModel(private val learnerRepository: LearnerRepository) : ViewModel() {

    private val _state = MutableStateFlow(LearnersContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<LearnersContract.Effect>()
    val effect = _effect.asSharedFlow()

    private var loadJob: Job? = null

    /** What the learners on screen were found with. */
    private var loadedQuery: String? = null

    fun handleIntent(intent: LearnersContract.Intent) {
        when (intent) {
            LearnersContract.Intent.OnShown -> load()
            LearnersContract.Intent.OnRetryClicked -> {
                _state.update { it.copy(error = null) }
                load()
            }
            is LearnersContract.Intent.OnQueryChanged -> {
                _state.update { it.copy(query = intent.query) }
                load(waitMs = SEARCH_DEBOUNCE_MS)
            }
            LearnersContract.Intent.OnShowMoreClicked -> if (loadJob?.isActive != true) loadMore()
            is LearnersContract.Intent.OnLearnerClicked ->
                with(intent.learner) { emit(LearnersContract.Effect.NavigateToLearner(threadId, name, accountDeleted)) }
            is LearnersContract.Intent.OnChatClicked ->
                emit(LearnersContract.Effect.NavigateToChat(intent.learner.threadId))
            is LearnersContract.Intent.OnAskBackClicked ->
                emit(with(intent.learner) { LearnersContract.Effect.NavigateToChat(threadId, askBack()) })
            LearnersContract.Intent.OnBackClicked -> emit(LearnersContract.Effect.NavigateBack)
        }
    }

    private fun emit(effect: LearnersContract.Effect) {
        viewModelScope.launch { _effect.emit(effect) }
    }

    /** Loads as many as are on screen, so that coming back leads to the same place in the list. */
    private fun load(waitMs: Long = 0) {
        loadJob?.cancel()
        _state.update { it.copy(isLoadingMore = false) }
        loadJob = viewModelScope.launch {
            delay(waitMs)
            val query = _state.value.query.trim()
            val shown = if (query == loadedQuery) _state.value.learners.orEmpty().size else 0
            try {
                val page = learnerRepository.list(query, offset = 0, limit = shown.coerceIn(PAGE_SIZE, MAX_PAGE_SIZE))
                loadedQuery = query
                _state.update {
                    it.copy(
                        learners = page.items,
                        total = page.total,
                        canSearch = it.canSearch || (query.isEmpty() && page.total >= MIN_TO_SEARCH),
                        error = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Those on screen can stay, unless something else was searched for.
                if (query != loadedQuery) {
                    _state.update { it.copy(error = e.message ?: "Couldn't load your coachees") }
                }
            }
        }
    }

    private fun loadMore() {
        _state.update { it.copy(isLoadingMore = true) }
        loadJob = viewModelScope.launch {
            try {
                val shown = _state.value.learners.orEmpty()
                val page = learnerRepository.list(loadedQuery.orEmpty(), offset = shown.size, limit = PAGE_SIZE)
                _state.update {
                    it.copy(learners = (shown + page.items).distinctBy(ListedLearner::threadId), total = page.total)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val message = e.message ?: "Couldn't load more coachees"
                emit(LearnersContract.Effect.ShowSnackbar(message, CoachSnackbarType.Error))
            }
            _state.update { it.copy(isLoadingMore = false) }
        }
    }
}
