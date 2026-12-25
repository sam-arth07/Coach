package com.example.coach.core.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Whether the app is on screen. `App.kt` reports it. Anything that polls the
 * backend follows it, to save battery and data, and because fetching a chat
 * marks it as read, which must not happen while nobody can see it.
 */
class AppVisibility {
    private val _isVisible = MutableStateFlow(false)
    val isVisible: StateFlow<Boolean> = _isVisible.asStateFlow()

    fun onShown() {
        _isVisible.value = true
    }

    fun onHidden() {
        _isVisible.value = false
    }
}
