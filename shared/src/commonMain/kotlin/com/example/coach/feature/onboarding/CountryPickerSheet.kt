package com.example.coach.feature.onboarding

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
import com.example.coach.core.model.Country
import com.example.coach.core.model.SUPPORTED_COUNTRIES
import com.example.coach.designsystem.components.CoachModalBottomSheet
import com.example.coach.designsystem.theme.CoachTheme

/**
 * Country picker sheet for the mobile-number country code, mirroring
 * [com.example.coach.feature.coacheehome.LocationPickerSheet]'s pattern.
 * Tapping a row selects it and dismisses the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountryPickerSheet(
    selectedCountry: Country,
    onSelect: (Country) -> Unit,
    onDismiss: () -> Unit
) {
    CoachModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = "Select Country",
            style = CoachTheme.typography.titleMedium,
            color = CoachTheme.colors.textPrimary,
            modifier = Modifier
                .padding(horizontal = CoachTheme.spacing.medium)
                .padding(top = CoachTheme.spacing.small, bottom = CoachTheme.spacing.medium)
        )

        HorizontalDivider(color = CoachTheme.colors.divider, thickness = 1.dp)

        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(SUPPORTED_COUNTRIES) { country ->
                val isSelected = country.isoCode == selectedCountry.isoCode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelect(country)
                            onDismiss()
                        }
                        .padding(
                            horizontal = CoachTheme.spacing.medium,
                            vertical = CoachTheme.spacing.medium
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = country.flagEmoji, style = CoachTheme.typography.bodyLarge)
                    Spacer(Modifier.width(CoachTheme.spacing.small))
                    Text(
                        text = country.name,
                        style = CoachTheme.typography.bodyMedium,
                        color = if (isSelected) CoachTheme.colors.brandPrimary else CoachTheme.colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = country.dialCode,
                        style = CoachTheme.typography.bodyMedium,
                        color = CoachTheme.colors.textSecondary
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
        }

        Spacer(Modifier.navigationBarsPadding())
    }
}
