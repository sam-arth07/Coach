package com.example.coach.feature.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.PracticeRepository
import com.example.coach.core.data.RequestIds
import com.example.coach.core.model.PracticeTask
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal const val MAX_TASK_LENGTH = 200

/** ViewModel for the tasks of one conversation, implementing MVI via [PracticeContract]. */
class PracticeViewModel(
    private val practiceRepository: PracticeRepository,
    session: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(PracticeContract.State(isCoachView = session.activeRole == UserRole.COACH))
    val state = _state.asStateFlow()

    // A channel, because a tapped notification can cover the screen while something is being saved.
    private val _effect = Channel<PracticeContract.Effect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private val requestIds = RequestIds()
    private var threadId: String? = null

    /** Goes up with every change made here. What was fetched before one is out of date. */
    private var changes = 0

    fun handleIntent(intent: PracticeContract.Intent) {
        when (intent) {
            is PracticeContract.Intent.Load -> {
                threadId = intent.threadId
                load(intent.threadId)
            }
            PracticeContract.Intent.OnRetryClicked -> threadId?.let(::load)
            PracticeContract.Intent.OnBackClicked -> goBack()
            is PracticeContract.Intent.OnDoneChanged -> setDone(intent.taskId, intent.isDone)
            is PracticeContract.Intent.CoachIntent -> handleCoachIntent(intent)
        }
    }

    private fun handleCoachIntent(intent: PracticeContract.Intent.CoachIntent) {
        when (intent) {
            is PracticeContract.Intent.OnDraftChanged ->
                _state.update { if (it.isAdding) it else it.copy(draft = intent.text.take(MAX_TASK_LENGTH)) }
            PracticeContract.Intent.OnAddClicked -> add()
            is PracticeContract.Intent.OnRemoveClicked -> _state.update { it.copy(removing = intent.task) }
            PracticeContract.Intent.OnRemoveConfirmed -> remove()
            PracticeContract.Intent.OnRemoveDismissed ->
                _state.update { if (it.isRemoving) it else it.copy(removing = null) }
            PracticeContract.Intent.OnDiscardConfirmed -> {
                _state.update { it.copy(isConfirmingDiscard = false) }
                emit(PracticeContract.Effect.NavigateBack)
            }
            PracticeContract.Intent.OnDiscardDismissed -> _state.update { it.copy(isConfirmingDiscard = false) }
        }
    }

    private fun goBack() {
        val s = _state.value
        when {
            s.isAdding -> Unit
            s.hasUnsavedChanges -> _state.update { it.copy(isConfirmingDiscard = true) }
            else -> emit(PracticeContract.Effect.NavigateBack)
        }
    }

    private fun load(id: String) {
        val changesBefore = changes
        _state.update { it.copy(isLoading = it.tasks.isEmpty(), error = null) }
        viewModelScope.launch {
            try {
                val tasks = practiceRepository.tasks(id)
                _state.update { it.copy(isLoading = false, tasks = if (changes == changesBefore) tasks else it.tasks) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Tasks that are on screen already stay there.
                val error = (e.message ?: "Couldn't load the tasks").takeIf { _state.value.tasks.isEmpty() }
                _state.update { it.copy(isLoading = false, error = error) }
            }
        }
    }

    private fun add() {
        val s = _state.value
        val id = threadId
        if (id == null || !s.canAdd) return
        val text = s.draft.trim()
        val requestId = requestIds.idFor(text)
        _state.update { it.copy(isAdding = true) }
        change("Couldn't add the task", onEnd = { copy(isAdding = false) }) {
            val task = practiceRepository.add(id, text, requestId)
            requestIds.confirm(requestId)
            _state.update { it.copy(draft = "", tasks = it.toDo + task + it.done) }
        }
    }

    private fun remove() {
        val task = _state.value.removing
        if (task == null || _state.value.isRemoving) return
        _state.update { it.copy(isRemoving = true) }
        change("Couldn't remove the task", onEnd = { copy(isRemoving = false, removing = null) }) {
            practiceRepository.remove(task.id)
            _state.update { it.copy(tasks = it.tasks.filterNot { other -> other.id == task.id }) }
        }
    }

    private fun setDone(taskId: String, isDone: Boolean) {
        val before = _state.value.tasks.find { it.id == taskId }
        if (before == null || before.isDone == isDone || taskId in _state.value.savingIds) return
        val now = Clock.System.now().toEpochMilliseconds()
        _state.update {
            it.copy(savingIds = it.savingIds + taskId).with(before.copy(doneAtEpochMs = now.takeIf { isDone }))
                .copy(hasJustFinished = false)
        }
        change("Couldn't save that", onEnd = { copy(savingIds = savingIds - taskId) }) {
            try {
                val saved = practiceRepository.setDone(taskId, isDone)
                _state.update { s -> s.with(saved).let { it.copy(hasJustFinished = isDone && it.toDo.isEmpty()) } }
            } catch (e: Exception) {
                _state.update { it.with(before) }
                throw e
            }
        }
    }

    /** Runs [block], which changes something, and says so if it fails. */
    private fun change(
        failure: String,
        onEnd: PracticeContract.State.() -> PracticeContract.State,
        block: suspend () -> Unit
    ) {
        changes++
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _effect.send(PracticeContract.Effect.ShowSnackbar(e.message ?: failure))
            } finally {
                changes++
                _state.update { it.onEnd() }
            }
        }
    }

    private fun emit(effect: PracticeContract.Effect) {
        viewModelScope.launch { _effect.send(effect) }
    }

    private fun PracticeContract.State.with(task: PracticeTask) =
        copy(tasks = tasks.map { if (it.id == task.id) task else it })
}
