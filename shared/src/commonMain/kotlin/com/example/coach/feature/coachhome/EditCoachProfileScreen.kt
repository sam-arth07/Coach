package com.example.coach.feature.coachhome

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Lucide
import com.example.coach.designsystem.components.CoachBaseScreen
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachCheckbox
import com.example.coach.designsystem.components.CoachDivider
import com.example.coach.designsystem.components.CoachSlider
import com.example.coach.designsystem.components.CoachSwitch
import com.example.coach.designsystem.components.CoachTextField
import com.example.coach.designsystem.theme.CoachTheme

@Composable
fun EditCoachProfileScreen(
    state: EditCoachProfileContract.State,
    onIntent: (EditCoachProfileContract.Intent) -> Unit
) {
    CoachBaseScreen(
        isLoading = state.isLoading,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CoachTheme.spacing.small, vertical = CoachTheme.spacing.small),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onIntent(EditCoachProfileContract.Intent.OnBackClicked) }) {
                    Icon(
                        imageVector = Lucide.ArrowLeft,
                        contentDescription = "Back",
                        tint = CoachTheme.colors.textPrimary
                    )
                }
                Text(
                    text = "Edit profile",
                    style = CoachTheme.typography.titleLarge,
                    color = CoachTheme.colors.textPrimary
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                SectionTitle("Bio")
                CoachTextField(
                    value = state.bio,
                    onValueChange = { onIntent(EditCoachProfileContract.Intent.OnBioChanged(it)) },
                    placeholder = "Tell coachees who you are, what you teach, and how you teach it",
                    singleLine = false
                )

                SectionDivider()

                SectionTitle("What do you teach?")
                state.allCategories.forEach { category ->
                    CoachCheckbox(
                        checked = category.id in state.selectedCategoryIds,
                        onCheckedChange = {
                            onIntent(EditCoachProfileContract.Intent.OnCategoryToggled(category.id))
                        },
                        label = category.name,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                SectionDivider()

                SectionTitle("Experience")
                Text(
                    text = if (state.experienceYears > 0) {
                        "${state.experienceYears} year${if (state.experienceYears == 1) "" else "s"}"
                    } else {
                        "Slide to set your years of experience"
                    },
                    style = CoachTheme.typography.bodyMedium,
                    color = CoachTheme.colors.textSecondary
                )
                CoachSlider(
                    value = state.experienceYears.toFloat(),
                    onValueChange = {
                        onIntent(EditCoachProfileContract.Intent.OnExperienceChanged(it.toInt()))
                    },
                    valueRange = 0f..30f
                )

                SectionDivider()

                SectionTitle("Price per session")
                CoachTextField(
                    value = state.priceText,
                    onValueChange = { onIntent(EditCoachProfileContract.Intent.OnPriceChanged(it)) },
                    placeholder = "e.g. 500",
                    label = "₹ per session",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                SectionDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SectionTitle("Availability")
                        Text(
                            text = "I'm currently accepting new coachees",
                            style = CoachTheme.typography.bodyMedium,
                            color = CoachTheme.colors.textSecondary
                        )
                    }
                    CoachSwitch(
                        checked = state.availabilityEnabled,
                        onCheckedChange = {
                            onIntent(EditCoachProfileContract.Intent.OnAvailabilityToggled)
                        }
                    )
                }

                Spacer(Modifier.height(CoachTheme.spacing.large))
            }

            CoachButton(
                text = "Save profile",
                onClick = { onIntent(EditCoachProfileContract.Intent.OnSaveClicked) },
                loading = state.isSaving,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = CoachTheme.typography.titleMedium,
        color = CoachTheme.colors.textPrimary,
        modifier = Modifier.padding(bottom = CoachTheme.spacing.small)
    )
}

@Composable
private fun SectionDivider() {
    CoachDivider(modifier = Modifier.padding(vertical = CoachTheme.spacing.medium))
}
