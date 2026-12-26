package com.example.coach.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class NavViewModel : ViewModel() {

    var backStack by mutableStateOf<List<Routes>>(listOf(Routes.Splash))
        private set

    /** The chat that is open in the inbox, if any. */
    var openThreadId by mutableStateOf<String?>(null)

    /** The open screen holds changes that aren't saved. Its own back button asks about them, a tab wouldn't. */
    var hasUnsavedChanges by mutableStateOf(false)

    /** The open tab, or null while there are none to show. */
    val selectedTab: HomeTab? get() = backStack.selectedTab().takeIf { !hasUnsavedChanges }

    /** Opens [tab] and closes everything above the home screen, for a tap on it or a finished form that leads there. */
    fun openTab(tab: HomeTab) {
        backStack = backStack.withTab(tab)
    }

    private val _chatRequests = Channel<String>(Channel.CONFLATED)

    /** Threads to open in the inbox that is already on screen, which is the one collector. */
    val chatRequests: Flow<String> = _chatRequests.receiveAsFlow()

    fun requestChat(threadId: String) {
        _chatRequests.trySend(threadId)
    }

    /**
     * Pushes [route]. If [popUpTo] is given, first trims the stack back to the most
     * recent occurrence of that route (inclusive), so completed intermediate steps
     * (e.g. OTP screens after verification) don't linger in back navigation.
     */
    fun navigateTo(route: Routes, popUpTo: Routes? = null) {
        val base = popUpTo?.let { target ->
            val idx = backStack.indexOfLast { it == target }
            if (idx >= 0) backStack.take(idx + 1) else backStack
        } ?: backStack
        backStack = base + route
    }

    /** Replaces the whole stack — [route] becomes the new root (e.g. Home after onboarding). */
    fun resetTo(route: Routes) = resetTo(listOf(route))

    /** Same, with more than one screen, for when back should have somewhere to go. */
    fun resetTo(stack: List<Routes>) {
        backStack = stack
    }

    /**
     * Replaces the current top with [route]. Use when leaving a one-shot screen
     * (submitted form, confirmation step) that must not be reachable via back —
     * e.g. SendInterest -> Queries, so back can't re-submit the form.
     */
    fun replaceTop(route: Routes) {
        backStack = backStack.dropLast(1) + route
    }

    fun pop() {
        if (backStack.size > 1) backStack = backStack.dropLast(1)
    }
}
