package com.example.coach.navigation

import kotlin.test.Test
import kotlin.test.assertEquals

class SignUpTest {
    private val nav = NavViewModel()
    private val coach = Routes.CoachDetail("c1")
    private val onboarding = listOf(Routes.Welcome, Routes.YourName)

    @Test
    fun aGuestComesBackToTheCoachTheyWantedToBook() {
        nav.resetTo(listOf(Routes.Landing, coach))
        nav.signUp("c1")
        assertEquals(listOf(Routes.Landing, coach, Routes.Welcome), nav.backStack)

        nav.openStart(onboarding)
        assertEquals(onboarding, nav.backStack)
        nav.openStart(listOf(Routes.CoacheeHome))
        assertEquals(listOf(Routes.CoacheeHome, coach), nav.backStack)

        // Only once.
        nav.openStart(listOf(Routes.CoacheeHome))
        assertEquals(listOf<Routes>(Routes.CoacheeHome), nav.backStack)
    }

    @Test
    fun whoeverSignsUpAsACoachStartsWithTheirProfile() {
        nav.signUp("c1")
        val start = listOf(Routes.CoachHome, Routes.EditCoachProfile("PRICING"))
        nav.openStart(start)
        assertEquals(start, nav.backStack)
    }

    @Test
    fun aCoachSeenEarlierIsForgotten() {
        nav.signUp("c1")
        nav.pop()
        nav.signUp()
        nav.openStart(listOf(Routes.CoacheeHome))
        assertEquals(listOf<Routes>(Routes.CoacheeHome), nav.backStack)
    }
}
