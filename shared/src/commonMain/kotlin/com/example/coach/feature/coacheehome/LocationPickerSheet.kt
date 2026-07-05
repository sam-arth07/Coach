package com.example.coach.feature.coacheehome

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.example.coach.designsystem.components.CoachModalBottomSheet
import com.example.coach.designsystem.theme.CoachTheme

private val LOCATIONS = listOf(
    "Sector 57, Gurugram",
    "Sector 45, Gurugram",
    "Sector 50, Gurugram",
    "Sector 29, Gurugram",
    "DLF Phase 3, Gurugram",
    "Anywhere"
)

/**
 * Simple location picker sheet. Tapping a row selects it and dismisses the
 * sheet. The current selection is highlighted with a check icon.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerSheet(
    selectedLocation: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    CoachModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = "Select Location",
            style = CoachTheme.typography.titleMedium,
            color = CoachTheme.colors.textPrimary,
            modifier = Modifier
                .padding(horizontal = CoachTheme.spacing.medium)
                .padding(top = CoachTheme.spacing.small, bottom = CoachTheme.spacing.medium)
        )

        HorizontalDivider(color = CoachTheme.colors.divider, thickness = 1.dp)

        LOCATIONS.forEach { location ->
            val isSelected = location == selectedLocation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onSelect(location)
                        onDismiss()
                    }
                    .padding(
                        horizontal = CoachTheme.spacing.medium,
                        vertical = CoachTheme.spacing.medium
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = location,
                    style = CoachTheme.typography.bodyMedium,
                    color = if (isSelected) CoachTheme.colors.brandPrimary else CoachTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (isSelected) {
                    Spacer(Modifier.width(CoachTheme.spacing.small))
                    Icon(
                        imageVector = Lucide.Check,
                        contentDescription = "Selected",
                        tint = CoachTheme.colors.brandPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            HorizontalDivider(color = CoachTheme.colors.divider, thickness = 0.5.dp)
        }

        Spacer(Modifier.navigationBarsPadding())
    }
}
