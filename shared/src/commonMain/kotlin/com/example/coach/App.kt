package com.example.coach

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.example.coach.di.appModule
import com.example.coach.feature.home.ui.HomeScreen
import com.example.coach.navigation.NavViewModel
import com.example.coach.navigation.Routes
import org.koin.compose.KoinApplication
import org.koin.compose.viewmodel.koinViewModel
import org.koin.dsl.koinConfiguration

@Composable
fun App() {
    KoinApplication(
        configuration = koinConfiguration(declaration = { modules(appModule) }),
        content = {
            val viewModel: NavViewModel = koinViewModel()
            NavDisplay(
                modifier = Modifier.systemBarsPadding().navigationBarsPadding(),
                backStack = viewModel.backStack,
                onBack = { viewModel.pop() },
                entryProvider = entryProvider {
                    entry<Routes.Home> {
                        HomeScreen()
                    }
                },
                transitionSpec = { fadeIn() togetherWith fadeOut() }
            )
        })
}
