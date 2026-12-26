package com.example.coach.feature.booking

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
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
                    .onFailure { onIntent(SessionDetailContract.Intent.OnLinkNotOpened) }
            },
            modifier = Modifier.fillMaxWidth()
        )
        state.isCoachView -> {
            SecondaryText("$otherFirstName has no link to join yet. Add one and it shows on all your online sessions.")
            CoachButton(
                text = "Add your meeting link",
                onClick = { onIntent(SessionDetailContract.Intent.OnAddLinkClicked) },
                variant = CoachButtonVariant.Outlined,
                modifier = Modifier.fillMaxWidth()
            )
        }
        else -> SecondaryText("$otherFirstName hasn't added a link to join yet. You can ask for it in the chat.")
    }
}
