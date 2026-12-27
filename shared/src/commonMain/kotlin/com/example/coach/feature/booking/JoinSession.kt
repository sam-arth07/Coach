package com.example.coach.feature.booking

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import com.example.coach.core.link.mapLink
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant

/** Opens the link of an online session, or says how to get one. Belongs in a column. */
@Composable
internal fun JoinSession(
    state: SessionDetailContract.State,
    otherFirstName: String,
    onIntent: (SessionDetailContract.Intent) -> Unit
) {
    if (!state.isOnlineAhead) return
    val uriHandler = LocalUriHandler.current
    val link = state.joinLink
    when {
        link != null -> CoachButton(
            text = "Join online",
            onClick = {
                runCatching { uriHandler.openUri(link) }
                    .onFailure { onIntent(SessionDetailContract.Intent.OnLinkNotOpened("the meeting link")) }
            },
            modifier = Modifier.fillMaxWidth()
        )
        state.isCoachView -> {
            SecondaryText("$otherFirstName has no link to join yet. Add one and it shows on all your online sessions.")
            CoachButton(
                text = "Add your meeting link",
                onClick = { onIntent(SessionDetailContract.Intent.OnAddPlaceClicked) },
                variant = CoachButtonVariant.Outlined,
                modifier = Modifier.fillMaxWidth()
            )
        }
        else -> SecondaryText("$otherFirstName hasn't added a link to join yet. You can ask for it in the chat.")
    }
}

/** Shows the way to a session in person, or says how to get the address. Belongs in a column. */
@Composable
internal fun FindSession(
    state: SessionDetailContract.State,
    otherFirstName: String,
    onIntent: (SessionDetailContract.Intent) -> Unit
) {
    if (!state.isInPersonAhead) return
    val uriHandler = LocalUriHandler.current
    val address = state.booking?.address.orEmpty()
    when {
        address.isNotBlank() && !state.isCoachView -> CoachButton(
            text = "Get directions",
            onClick = {
                runCatching { uriHandler.openUri(mapLink(address)) }
                    .onFailure { onIntent(SessionDetailContract.Intent.OnLinkNotOpened("the map")) }
            },
            modifier = Modifier.fillMaxWidth()
        )
        address.isNotBlank() -> Unit
        state.isCoachView -> {
            SecondaryText("$otherFirstName only sees your area. Add your address and it shows on all your sessions in person.")
            CoachButton(
                text = "Add your address",
                onClick = { onIntent(SessionDetailContract.Intent.OnAddPlaceClicked) },
                variant = CoachButtonVariant.Outlined,
                modifier = Modifier.fillMaxWidth()
            )
        }
        else -> SecondaryText("$otherFirstName hasn't added the address yet. You can ask for it in the chat.")
    }
}
