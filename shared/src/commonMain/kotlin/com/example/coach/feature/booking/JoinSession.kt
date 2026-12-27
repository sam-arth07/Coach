package com.example.coach.feature.booking

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant

/** Opens the link of an online session or the way to the coach, or says how to get them. Belongs in a column. */
@Composable
internal fun JoinSession(
    state: SessionDetailContract.State,
    otherFirstName: String,
    onIntent: (SessionDetailContract.Intent) -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val now by currentMinute()
    val way = state.booking?.wayThere(state.isCoachView, now)
    when {
        way != null -> CoachButton(
            text = way.action,
            onClick = {
                runCatching { uriHandler.openUri(way.link) }
                    .onFailure { onIntent(SessionDetailContract.Intent.OnLinkNotOpened(way.name)) }
            },
            modifier = Modifier.fillMaxWidth()
        )
        state.needsLink && state.isCoachView -> AddPlace(
            reason = "$otherFirstName has no link to join yet. Add one and it shows on all your online sessions.",
            action = "Add your meeting link",
            onIntent = onIntent
        )
        state.needsLink -> SecondaryText("${otherFirstName.capitalized()} hasn't added a link to join yet. You can ask for it in the chat.")
        state.needsAddress && state.isCoachView -> AddPlace(
            reason = "$otherFirstName only sees your area. Add your address and it shows on all your sessions in person.",
            action = "Add your address",
            onIntent = onIntent
        )
        state.needsAddress -> SecondaryText("${otherFirstName.capitalized()} hasn't added the address yet. You can ask for it in the chat.")
    }
}

@Composable
private fun AddPlace(reason: String, action: String, onIntent: (SessionDetailContract.Intent) -> Unit) {
    SecondaryText(reason)
    CoachButton(
        text = action,
        onClick = { onIntent(SessionDetailContract.Intent.OnAddPlaceClicked) },
        variant = CoachButtonVariant.Outlined,
        modifier = Modifier.fillMaxWidth()
    )
}
