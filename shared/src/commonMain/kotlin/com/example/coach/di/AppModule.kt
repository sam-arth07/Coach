package com.example.coach.di

import com.example.coach.feature.home.viewmodel.HomeScreenViewModel
import com.example.coach.navigation.NavViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    viewModelOf(::NavViewModel)
    viewModelOf(::HomeScreenViewModel)
}