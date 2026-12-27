package com.example.coach.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.theme.CoachTheme

/** For one part of a screen that couldn't be loaded, while the rest of it stays. */
@Composable
internal fun LoadFailedCard(title: String, message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    CoachCard(modifier = modifier.fillMaxWidth(), variant = CoachCardVariant.Outlined) {
        Column(
            modifier = Modifier.padding(CoachTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            Text(text = title, style = CoachTheme.typography.titleMedium, color = CoachTheme.colors.textPrimary)
            Text(text = message, style = CoachTheme.typography.bodyMedium, color = CoachTheme.colors.textSecondary)
            CoachButton(text = "Try again", onClick = onRetry, variant = CoachButtonVariant.Outlined)
        }
    }
}
