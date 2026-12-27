package com.example.coach.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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

    /** The open form was sent and only shows the result, so closing it loses nothing. */
    var isFormSent by mutableStateOf(false)

    /** Goes up when the open screen is asked for again, which is when it should load what is new. */
    var refreshes by mutableIntStateOf(0)
        private set

    fun refreshCurrent() {
        refreshes++
    }

    /** The open tab, or null while there are none to show. A chat takes up the whole screen. */
    val selectedTab: HomeTab?
        get() {
            // The id stays set until a closed chat has moved out of sight.
            val isInChat = openThreadId != null && backStack.last() is Routes.Queries
            return backStack.selectedTab().takeIf { !hasUnsavedChanges && !isInChat }
        }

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

    /**
     * Back to [route] if it is open already, for screens that lead to each other. Otherwise like
     * [navigateTo], also when the current screen has to stay ([keepCurrent]), for example for a draft.
     */
    fun returnToOrOpen(route: Routes, keepCurrent: Boolean = false) {
        val index = if (keepCurrent) -1 else backStack.lastIndexOf(route)
        backStack = if (index >= 0) backStack.take(index + 1) else backStack + route
    }

    /** Replaces the whole stack — [route] becomes the new root (e.g. Home after onboarding). */
    fun resetTo(route: Routes) = resetTo(listOf(route))

    /** Same, with more than one screen, for when back should have somewhere to go. */
    fun resetTo(stack: List<Routes>) {
        backStack = stack
    }

    /** The coach that made someone sign up, who should see them again once they have. */
    private var coachAfterSignUp: String? = null

    /** For a guest. [coachId] is whom they wanted to book or write to, if anyone. */
    fun signUp(coachId: String? = null) {
        coachAfterSignUp = coachId
        navigateTo(Routes.Welcome)
    }

    /** Like [signUp], for someone who is in the middle of it. */
    fun showAfterSignUp(coachId: String) {
        coachAfterSignUp = coachId
    }

    /** Goes to where someone who signed in starts: home, or the rest of the onboarding. */
    fun openStart(stack: List<Routes>) {
        val coachId = coachAfterSignUp
        val isStillSigningUp = stack.first() == Routes.Welcome || stack.first() == Routes.Splash
        if (!isStillSigningUp) coachAfterSignUp = null
        resetTo(if (coachId != null && stack == listOf(Routes.CoacheeHome)) stack + Routes.CoachDetail(coachId) else stack)
    }

    /** Back to where a guest starts, without what the last person wanted. */
    fun signOut() {
        coachAfterSignUp = null
        resetTo(Routes.Landing)
    }

    fun pop() {
        if (backStack.size > 1) backStack = backStack.dropLast(1)
    }
}
