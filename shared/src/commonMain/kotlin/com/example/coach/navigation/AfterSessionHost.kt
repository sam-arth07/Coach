package com.example.coach.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.coach.designsystem.components.CoachSnackbarManager
import com.example.coach.feature.aftersession.AfterSessionCard
import com.example.coach.feature.aftersession.AfterSessionContract
import com.example.coach.feature.aftersession.AfterSessionViewModel
import org.koin.compose.viewmodel.koinViewModel

/** The card about a session that just took place, which both home screens have. */
@Composable
internal fun AfterSessionHost(navViewModel: NavViewModel, isAppVisible: Boolean, modifier: Modifier = Modifier) {
    val viewModel: AfterSessionViewModel = koinViewModel()
    val state by viewModel.state.collectAsState()

    LaunchedEffect(viewModel, isAppVisible) {
        if (isAppVisible) viewModel.handleIntent(AfterSessionContract.Intent.OnShown)
    }

    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is AfterSessionContract.Effect.NavigateToSession -> {
                    navViewModel.navigateTo(Routes.SessionDetail(effect.bookingId))
                }
                is AfterSessionContract.Effect.NavigateToSummary -> {
                    navViewModel.navigateTo(Routes.SessionSummary(effect.bookingId))
                }
                is AfterSessionContract.Effect.NavigateToRating -> {
                    navViewModel.navigateTo(Routes.Queries(effect.threadId, rate = true, rating = effect.rating))
                }
                is AfterSessionContract.Effect.ShowSnackbar -> {
                    CoachSnackbarManager.show(effect.message, effect.type)
                }
            }
        }
    }

    AfterSessionCard(state, viewModel::handleIntent, modifier)
}
