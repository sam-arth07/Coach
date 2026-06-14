package com.example.coach.feature.home.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.coach.designlib.components.CoachBottomSheet
import com.example.coach.designlib.components.CoachButton
import com.example.coach.designlib.components.CoachButtonVariant
import com.example.coach.designlib.components.CoachDialog
import com.example.coach.designlib.components.CoachDropdown
import com.example.coach.designlib.components.CoachTextField
import com.example.coach.feature.home.viewmodel.HomeScreenViewModel
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeScreenViewModel = koinViewModel()
) {
    var textValue by remember { mutableStateOf("") }
    var selectedOption by remember { mutableStateOf<String?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var showBottomSheet by remember { mutableStateOf(false) }

    val options = listOf("Option 1", "Option 2", "Option 3")

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Coach Design Library") })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(text = "ViewModel Data: ${viewModel.text}")

            CoachTextField(
                value = textValue,
                onValueChange = { textValue = it },
                label = "Input Field",
                placeholder = "Type something...",
                modifier = Modifier.fillMaxWidth()
            )

            CoachDropdown(
                label = "Select an Option",
                options = options,
                selectedOption = selectedOption,
                onOptionSelected = { selectedOption = it },
                modifier = Modifier.fillMaxWidth()
            )

            CoachButton(
                text = "Show Dialog",
                onClick = { showDialog = true },
                modifier = Modifier.fillMaxWidth()
            )

            CoachButton(
                text = "Show Bottom Sheet",
                onClick = { showBottomSheet = true },
                variant = CoachButtonVariant.Secondary,
                modifier = Modifier.fillMaxWidth()
            )

            if (showDialog) {
                CoachDialog(
                    onDismissRequest = { showDialog = false },
                    title = "Confirmation",
                    text = "Are you sure you want to proceed with: $textValue?",
                    confirmButtonText = "Yes",
                    onConfirm = { /* Handle confirm */ },
                    dismissButtonText = "Cancel"
                )
            }

            if (showBottomSheet) {
                CoachBottomSheet(
                    onDismissRequest = { showBottomSheet = false }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(text = "Bottom Sheet Content")
                        Text(text = "Selected: $selectedOption")
                        CoachButton(
                            text = "Close",
                            onClick = { showBottomSheet = false },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
