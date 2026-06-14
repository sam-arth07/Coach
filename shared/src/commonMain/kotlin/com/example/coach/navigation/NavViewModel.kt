package com.example.coach.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class NavViewModel: ViewModel() {

    var backStack by mutableStateOf<List<Routes>>(listOf(Routes.Landing))
        private set

    fun navigateTo(route: Routes) {
        backStack = backStack + route
    }

    fun pop() {
        if(backStack.size > 1) backStack = backStack.dropLast(1)
    }
}