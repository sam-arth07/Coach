package com.example.coach.feature.gallery

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Code
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.GraduationCap
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Lucide
import com.example.coach.designsystem.components.*
import com.example.coach.designsystem.theme.CoachTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComponentGalleryScreen() {
    // State management
    var textValue by remember { mutableStateOf("") }
    var passwordValue by remember { mutableStateOf("") }
    var isChecked by remember { mutableStateOf(false) }
    var isSwitched by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }
    var selectedTabIndex by remember { mutableStateOf(0) }
    var isDisclosureExpanded by remember { mutableStateOf(false) }
    var showModalSheet by remember { mutableStateOf(false) }

    var triState by remember { mutableStateOf(ToggleableState.Indeterminate) }
    var radioOption by remember { mutableStateOf("Coach") }
    var sliderValue by remember { mutableStateOf(0.5f) }

    // New component demos
    var selectedChips by remember { mutableStateOf(setOf("All")) }
    var pagerCurrentPage by remember { mutableStateOf(0) }
    var counterText by remember { mutableStateOf("") }
    var interactiveRating by remember { mutableStateOf<Double?>(null) }

    val scrollState = rememberScrollState()
    val chipScrollState = rememberScrollState()

    CoachBaseScreen { padding ->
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
        ) { scaffoldPadding ->
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(scaffoldPadding)
                        .padding(horizontal = CoachTheme.spacing.medium)
                        .verticalScroll(scrollState),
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

                    // TabGroup Integration
                    SectionTitle("Navigation")
                    CoachTabGroup(
                        selectedTabIndex = selectedTabIndex,
                        onTabSelected = { selectedTabIndex = it },
                        tabs = listOf("Dashboard", "Courses", "Settings")
                    )

                    // Buttons Section
                    SectionTitle("Buttons & Variants")
                    Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
                        CoachTooltip(text = "Toggle loading state") {
                            CoachButton(
                                text = "Primary Action",
                                onClick = { isLoading = !isLoading },
                                loading = isLoading,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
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
                    SectionTitle("Selection Controls & Progress")
                    Column(verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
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

                        CoachTriStateCheckbox(
                            state = triState,
                            onClick = {
                                triState = when (triState) {
                                    ToggleableState.On -> ToggleableState.Off
                                    ToggleableState.Off -> ToggleableState.Indeterminate
                                    ToggleableState.Indeterminate -> ToggleableState.On
                                }
                            },
                            label = "Course Progress Status"
                        )

                        CoachRadioGroup(
                            options = listOf("Coach", "Coachee", "Guest"),
                            selectedOption = radioOption,
                            onOptionSelected = { radioOption = it }
                        )

                        Text(
                            text = "Usage Progress",
                            style = CoachTheme.typography.labelSmall,
                            color = CoachTheme.colors.textSecondary
                        )
                        CoachLinearProgress(progress = sliderValue, modifier = Modifier.fillMaxWidth())
                        CoachSlider(value = sliderValue, onValueChange = { sliderValue = it })
                    }

                    CoachSeparator(modifier = Modifier.padding(vertical = CoachTheme.spacing.small))

                    // Disclosure / Accordion Integration
                    SectionTitle("Disclosure & Overlays")
                    CoachDisclosure(
                        expanded = isDisclosureExpanded,
                        onToggle = { isDisclosureExpanded = !isDisclosureExpanded },
                        headerContent = {
                            Text(
                                "Frequently Asked Questions",
                                style = CoachTheme.typography.titleMedium,
                                color = CoachTheme.colors.textPrimary
                            )
                        },
                        bodyContent = {
                            Text(
                                "The Coach design system is built to be modular and scalable across Android, iOS, and Desktop platforms.",
                                style = CoachTheme.typography.bodyMedium,
                                color = CoachTheme.colors.textPrimary
                            )
                        }
                    )

                    CoachButton(
                        text = "Open Modal Sheet",
                        onClick = { showModalSheet = true },
                        modifier = Modifier.fillMaxWidth()
                    )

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

                    // ── Filter Chips ─────────────────────────────────────
                    SectionTitle("Filter Chips")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(chipScrollState),
                        horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
                    ) {
                        val chipItems = listOf(
                            "All" to null,
                            "Fitness" to Lucide.Dumbbell,
                            "Programming" to Lucide.Code,
                            "Languages" to Lucide.GraduationCap,
                            "Wellness" to null
                        )
                        chipItems.forEach { (label, icon) ->
                            CoachFilterChip(
                                label = label,
                                selected = label in selectedChips,
                                onClick = {
                                    selectedChips = if (label in selectedChips) {
                                        selectedChips - label
                                    } else {
                                        selectedChips + label
                                    }
                                },
                                leadingIcon = icon
                            )
                        }
                    }

                    // ── Pager Dots ────────────────────────────────────────
                    SectionTitle("Page Indicators")
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
                    ) {
                        CoachPagerDots(pageCount = 4, currentPage = pagerCurrentPage)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
                        ) {
                            CoachButton(
                                text = "Prev",
                                onClick = { if (pagerCurrentPage > 0) pagerCurrentPage-- },
                                variant = CoachButtonVariant.Outlined
                            )
                            CoachButton(
                                text = "Next",
                                onClick = { if (pagerCurrentPage < 3) pagerCurrentPage++ }
                            )
                        }
                    }

                    // ── Sticky Bottom Bar ─────────────────────────────────
                    SectionTitle("Sticky Bottom Bar (Preview)")
                    CoachStickyBottomBar {
                        Text(
                            text = "Session: 60 min",
                            style = CoachTheme.typography.bodyMedium,
                            color = CoachTheme.colors.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        CoachButton(
                            text = "Book Now",
                            onClick = { }
                        )
                    }

                    // ── Empty State ───────────────────────────────────────
                    SectionTitle("Empty State")
                    CoachCard(modifier = Modifier.fillMaxWidth()) {
                        CoachEmptyState(
                            icon = Lucide.Info,
                            title = "No sessions yet",
                            message = "Book your first coaching session to get started on your journey.",
                            actionLabel = "Browse Coaches",
                            onAction = { }
                        )
                    }

                    // ── Rating Stars ──────────────────────────────────────
                    SectionTitle("Rating Stars")
                    Column(
                        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.large),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Rated",
                                    style = CoachTheme.typography.labelSmall,
                                    color = CoachTheme.colors.textSecondary
                                )
                                CoachRatingStars(rating = 4.5, ratingCount = 28)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Unrated",
                                    style = CoachTheme.typography.labelSmall,
                                    color = CoachTheme.colors.textSecondary
                                )
                                CoachRatingStars(rating = null)
                            }
                        }
                        Text(
                            text = "Interactive — tap a star:",
                            style = CoachTheme.typography.labelSmall,
                            color = CoachTheme.colors.textSecondary
                        )
                        CoachRatingStars(
                            rating = interactiveRating,
                            interactive = true,
                            onRatingChanged = { interactiveRating = it.toDouble() }
                        )
                        if (interactiveRating != null) {
                            Text(
                                text = "You rated: ${interactiveRating!!.toInt()} / 5",
                                style = CoachTheme.typography.bodyMedium,
                                color = CoachTheme.colors.textPrimary
                            )
                        }
                    }

                    // ── Counter Text Field ────────────────────────────────
                    SectionTitle("Counter Text Field")
                    CoachCounterTextField(
                        value = counterText,
                        onValueChange = { counterText = it },
                        maxLength = 150,
                        label = "Bio",
                        placeholder = "Tell coaches about yourself…",
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(CoachTheme.spacing.huge))
                }

                // Cross-platform scrollbar overlay
                CoachScrollbar(
                    scrollState = scrollState,
                    modifier = Modifier.align(Alignment.CenterEnd).padding(padding)
                )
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

            // Modal Bottom Sheet Integration
            if (showModalSheet) {
                CoachModalBottomSheet(
                    onDismissRequest = { showModalSheet = false }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(CoachTheme.spacing.large),
                        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)
                    ) {
                        Text(
                            "Verify Identity",
                            style = CoachTheme.typography.headlineMedium,
                            color = CoachTheme.colors.textPrimary
                        )
                        Text(
                            "Please complete the following steps to verify your identity.",
                            style = CoachTheme.typography.bodyLarge,
                            color = CoachTheme.colors.textPrimary
                        )

                        CoachCircularProgress(modifier = Modifier.align(Alignment.CenterHorizontally))

                        CoachButton(
                            text = "Dismiss",
                            onClick = { showModalSheet = false },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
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
