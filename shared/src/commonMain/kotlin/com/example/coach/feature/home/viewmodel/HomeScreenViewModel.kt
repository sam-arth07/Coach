package com.example.coach.feature.home.viewmodel

import androidx.lifecycle.ViewModel
import org.koin.core.annotation.KoinViewModel


@KoinViewModel
class HomeScreenViewModel: ViewModel() {
    val text = "From ViewModel"
}