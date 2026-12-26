package com.example.coach.feature.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.core.data.PracticeRepository
import com.example.coach.core.model.OwnPracticeTask
import com.example.coach.core.session.SessionManager
import com.example.coach.core.session.UserRole
import com.example.coach.core.session.userIdAs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** ViewModel for what a learner has left to practise, implementing MVI via [PracticeCardContract]. */
class PracticeCardViewModel(
    private val practiceRepository: PracticeRepository,
    session: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(PracticeCardContract.State())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<PracticeCardContract.Effect>()
    val effect = _effect.asSharedFlow()

    init {
        viewModelScope.launch {
            // Guests have no coach. The learner who just signed in may have one.
            session.userIdAs(UserRole.COACHEE).collectLatest { userId ->
                _state.value = PracticeCardContract.State()
                if (userId == null) return@collectLatest
                practiceRepository.open().collect { result ->
                    // Nothing depends on it, so a failure isn't shown.
                    result.onSuccess { tasks -> _state.update { it.with(tasks) } }
                }
            }
        }
    }

    fun handleIntent(intent: PracticeCardContract.Intent) {
        when (intent) {
            PracticeCardContract.Intent.OnShown ->
                _state.update { s -> s.copy(items = s.items.filter { !it.isDone || it.task.id in s.savingIds }) }
            is PracticeCardContract.Intent.OnDoneChanged -> setDone(intent.taskId, intent.isDone)
            is PracticeCardContract.Intent.OnTaskClicked -> viewModelScope.launch {
                _effect.emit(PracticeCardContract.Effect.NavigateToPractice(intent.threadId))
            }
        }
    }

    private fun setDone(taskId: String, isDone: Boolean) {
        if (taskId in _state.value.savingIds) return
        _state.update { it.copy(savingIds = it.savingIds + taskId).mark(taskId, isDone) }
        viewModelScope.launch {
            try {
                practiceRepository.setDone(taskId, isDone)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.mark(taskId, !isDone) }
                _effect.emit(PracticeCardContract.Effect.ShowSnackbar(e.message ?: "Couldn't save that"))
            } finally {
                _state.update { it.copy(savingIds = it.savingIds - taskId) }
            }
        }
    }

    private fun PracticeCardContract.State.mark(taskId: String, isDone: Boolean) =
        copy(items = items.map { if (it.task.id == taskId) it.copy(isDone = isDone) else it })

    /** With what is left to do now. What was ticked off here keeps its place. */
    private fun PracticeCardContract.State.with(left: List<OwnPracticeTask>): PracticeCardContract.State {
        val leftById = left.associateBy { it.id }
        val known = items.mapNotNull { item ->
            val task = leftById[item.task.id]
            when {
                item.task.id in savingIds -> item
                task != null -> PracticeCardContract.Item(task)
                else -> item.takeIf { it.isDone }
            }
        }
        val knownIds = known.map { it.task.id }.toSet()
        return copy(items = known + left.filterNot { it.id in knownIds }.map { PracticeCardContract.Item(it) })
    }
}
