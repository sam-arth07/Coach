package com.example.coach.navigation

/** The tabs of someone who is signed in. A coach and a learner have the same four. */
enum class HomeTab { Home, Sessions, Chats, Profile }

private val homes = setOf(Routes.CoacheeHome, Routes.CoachHome)

/**
 * The tab that is open, or null on a screen without tabs. A tab is the home screen,
 * or one step from it. Guests have none: their home isn't the first screen.
 */
fun List<Routes>.selectedTab(): HomeTab? = when {
    first() !in homes -> null
    size == 1 -> HomeTab.Home
    size == 2 -> last().asTab()
    else -> null
}

/** Whether [route] is open as a tab, also while a screen above it is being closed. */
fun List<Routes>.isTab(route: Routes): Boolean = getOrNull(1) == route && take(2).selectedTab() != null

/** The stack with [tab] open. Back leads to the home screen from every other tab. */
fun List<Routes>.withTab(tab: HomeTab): List<Routes> {
    val home = first()
    val route = when (tab) {
        HomeTab.Home -> null
        HomeTab.Sessions -> Routes.Sessions
        HomeTab.Chats -> Routes.Queries()
        HomeTab.Profile -> if (home == Routes.CoachHome) Routes.CoachProfile else Routes.CoacheeProfile
    }
    return listOfNotNull(home, route)
}

private fun Routes.asTab(): HomeTab? = when (this) {
    Routes.Sessions -> HomeTab.Sessions
    is Routes.Queries -> HomeTab.Chats
    Routes.CoachProfile, Routes.CoacheeProfile -> HomeTab.Profile
    else -> null
}
