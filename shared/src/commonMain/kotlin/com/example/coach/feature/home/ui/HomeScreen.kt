package com.example.coach.feature.home.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.components.*
import com.example.coach.designsystem.theme.CoachTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    CoachTheme {
        var textValue by remember { mutableStateOf("") }
        var passwordValue by remember { mutableStateOf("") }
        var isChecked by remember { mutableStateOf(false) }
        var isSwitched by remember { mutableStateOf(false) }
        var isLoading by remember { mutableStateOf(false) }
        var showDialog by remember { mutableStateOf(false) }

        Scaffold(
            containerColor = CoachTheme.colors.backgroundMain,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Coach Design System",
                            style = CoachTheme.typography.headlineMedium
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = CoachTheme.colors.surfacePrimary,
                        titleContentColor = CoachTheme.colors.textPrimary
                    )
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = CoachTheme.spacing.medium)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.large)
            ) {
                Spacer(Modifier.height(CoachTheme.spacing.small))

                // Typography & Theme Section
                CoachCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(CoachTheme.spacing.medium)) {
                        Text(
                            text = "Learn Anything. Anywhere.",
                            style = CoachTheme.typography.titleLarge,
                            color = CoachTheme.colors.textPrimary
                        )
                        Text(
                            text = "A professional, trusted, and clean identity.",
                            style = CoachTheme.typography.bodyMedium,
                            color = CoachTheme.colors.textSecondary
                        )
                    }
                }

                // Buttons Section
                SectionTitle("Buttons & Variants")
                Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
                    CoachButton(
                        text = "Primary Action",
                        onClick = { isLoading = !isLoading },
                        loading = isLoading,
                        modifier = Modifier.fillMaxWidth()
                    )
                    CoachButton(
                        text = "Secondary Action",
                        onClick = { },
                        variant = CoachButtonVariant.Outlined,
                        modifier = Modifier.fillMaxWidth()
                    )
                    CoachButton(
                        text = "Ghost Action",
                        onClick = { },
                        variant = CoachButtonVariant.Text,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Swipeable Action
                SectionTitle("High-Stakes Action")
                CoachSwipeableButton(
                    text = "Swipe to Confirm",
                    onSwipeComplete = { showDialog = true }
                )

                // Inputs Section
                SectionTitle("Text Inputs")
                CoachTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    label = "Mobile Number",
                    placeholder = "Enter 10-digit mobile number",
                    modifier = Modifier.fillMaxWidth()
                )
                CoachTextField(
                    value = passwordValue,
                    onValueChange = { passwordValue = it },
                    label = "Password",
                    isPassword = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Selection Section
                SectionTitle("Selection Controls")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoachCheckbox(
                        checked = isChecked,
                        onCheckedChange = { isChecked = it },
                        label = "I agree to Terms"
                    )
                    CoachSwitch(
                        checked = isSwitched,
                        onCheckedChange = { isSwitched = it }
                    )
                }

                // Display Section
                SectionTitle("Information Display")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoachAvatar()
                    Column {
                        Text(
                            text = "John Doe",
                            style = CoachTheme.typography.titleMedium,
                            color = CoachTheme.colors.textPrimary
                        )
                        CoachDivider(modifier = Modifier.padding(vertical = 4.dp).fillMaxWidth())
                        Text(
                            text = "Premium Member",
                            style = CoachTheme.typography.labelSmall,
                            color = CoachTheme.colors.brandPrimary
                        )
                    }
                }

                Spacer(Modifier.height(CoachTheme.spacing.huge))
            }

            if (showDialog) {
                CoachDialog(
                    onDismissRequest = { showDialog = false },
                    title = "Success",
                    text = "Action confirmed via Swipeable Button!",
                    confirmButtonText = "Awesome",
                    onConfirm = { }
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = CoachTheme.typography.labelSmall,
        color = CoachTheme.colors.textSecondary,
        modifier = Modifier.padding(top = CoachTheme.spacing.small)
    )
}
