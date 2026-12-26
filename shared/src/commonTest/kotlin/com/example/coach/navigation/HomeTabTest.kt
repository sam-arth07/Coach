package com.example.coach.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HomeTabTest {
    private val learner = listOf(Routes.CoacheeHome)
    private val coach = listOf(Routes.CoachHome)

    @Test
    fun everyTabIsSelectedOnceItIsOpenAndLeadsBackHome() {
        listOf(learner, coach).forEach { home ->
            HomeTab.entries.forEach { tab ->
                // From another tab, which must not stay underneath.
                val stack = home.withTab(HomeTab.Sessions).withTab(tab)
                assertEquals(tab, stack.selectedTab())
                assertEquals(home.first(), stack.first())
            }
        }
        assertEquals(listOf(Routes.CoachHome, Routes.CoachProfile), coach.withTab(HomeTab.Profile))
        assertEquals(listOf(Routes.CoacheeHome, Routes.CoacheeProfile), learner.withTab(HomeTab.Profile))
    }

    @Test
    fun aChatOpenedFromTheHomeScreenIsTheChatsTab() {
        assertEquals(HomeTab.Chats, (coach + Routes.Queries("t1")).selectedTab())
    }

    @Test
    fun detailsAndGuestsHaveNoTabs() {
        assertNull((learner + Routes.CoachDetail("c1")).selectedTab())
        assertNull((learner + Routes.Sessions + Routes.SessionDetail("b1") + Routes.Queries("t1")).selectedTab())
        assertNull(listOf(Routes.Landing, Routes.Welcome, Routes.CoacheeHome).selectedTab())
        assertNull(listOf(Routes.Splash).selectedTab())
    }

    @Test
    fun tabStaysATabWhileTheScreenAboveItCloses() {
        val stack = listOf(Routes.CoachHome, Routes.Sessions, Routes.SessionDetail("b1"))
        assertEquals(true, stack.isTab(Routes.Sessions))
        assertEquals(false, stack.isTab(Routes.SessionDetail("b1")))
    }

    @Test
    fun chatOpenedFurtherUpIsNoTab() {
        val stack = listOf(Routes.CoacheeHome, Routes.Sessions, Routes.SessionDetail("b1"), Routes.Queries("t1"))
        assertEquals(false, stack.isTab(Routes.Queries("t1")))
    }
}
