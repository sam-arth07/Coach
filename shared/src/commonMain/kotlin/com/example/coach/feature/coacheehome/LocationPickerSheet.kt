package com.example.coach.feature.coacheehome

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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

internal const val ANYWHERE = "Anywhere"

/**
 * Lists the places coaches teach in person, after "Anywhere" (null). Tapping a
 * row selects it, which also closes the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerSheet(
    locations: List<CoachLocation>,
    selectedLocation: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    CoachModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = "Select Location",
            style = CoachTheme.typography.titleMedium,
            color = CoachTheme.colors.textPrimary,
            modifier = Modifier
                .padding(horizontal = CoachTheme.spacing.medium)
                .padding(top = CoachTheme.spacing.small)
        )
        Text(
            text = "Online coaches are always included.",
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textSecondary,
            modifier = Modifier
                .padding(horizontal = CoachTheme.spacing.medium)
                .padding(bottom = CoachTheme.spacing.medium)
        )

        HorizontalDivider(color = CoachTheme.colors.divider, thickness = 1.dp)

        LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
            item {
                LocationRow(name = ANYWHERE, detail = null, isSelected = selectedLocation == null) { onSelect(null) }
                HorizontalDivider(color = CoachTheme.colors.divider, thickness = 0.5.dp)
            }
            items(locations, key = { it.name }) { location ->
                LocationRow(
                    name = location.name,
                    detail = "${location.coachCount} in person",
                    isSelected = location.name.equals(selectedLocation, ignoreCase = true)
                ) { onSelect(location.name) }
                HorizontalDivider(color = CoachTheme.colors.divider, thickness = 0.5.dp)
            }
        }

        Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun LocationRow(name: String, detail: String?, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(CoachTheme.spacing.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            style = CoachTheme.typography.bodyMedium,
            color = if (isSelected) CoachTheme.colors.brandPrimary else CoachTheme.colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (detail != null) {
            Text(
                text = detail,
                style = CoachTheme.typography.labelSmall,
                color = CoachTheme.colors.textSecondary
            )
        }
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
}
