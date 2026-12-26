package com.example.coach.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageCircle
import com.composables.icons.lucide.User
import com.example.coach.designsystem.components.CoachBottomBar
import com.example.coach.designsystem.components.CoachBottomBarItem
import com.example.coach.designsystem.theme.CoachTheme
import com.example.coach.navigation.HomeTab

/**
 * Puts the tabs under [content]. They make room for the keyboard.
 *
 * @param selected The open tab. Null hides the tabs.
 */
@Composable
fun HomeTabs(
    selected: HomeTab?,
    hasUnreadChats: Boolean,
    onSelect: (HomeTab) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isShown = selected != null && !isKeyboardOpen()
    CoachTheme {
        Column(modifier = modifier.fillMaxSize().background(CoachTheme.colors.backgroundMain)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    // The tabs keep clear of the system's bar, so the screen doesn't have to.
                    .then(if (isShown) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier)
            ) {
                content()
            }
            if (isShown) {
                CoachBottomBar(
                    HomeTab.entries.map { tab ->
                        CoachBottomBarItem(
                            label = tab.name,
                            icon = tab.icon(),
                            isSelected = tab == selected,
                            onClick = { if (tab != selected) onSelect(tab) },
                            news = "Unread messages".takeIf { tab == HomeTab.Chats && hasUnreadChats }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun isKeyboardOpen(): Boolean {
    val density = LocalDensity.current
    val keyboard = WindowInsets.ime
    // Its height changes on every frame while it moves, and only this matters here.
    val isOpen by remember(density, keyboard) { derivedStateOf { keyboard.getBottom(density) > 0 } }
    return isOpen
}

private fun HomeTab.icon(): ImageVector = when (this) {
    HomeTab.Home -> Lucide.House
    HomeTab.Sessions -> Lucide.CalendarClock
    HomeTab.Chats -> Lucide.MessageCircle
    HomeTab.Profile -> Lucide.User
}
