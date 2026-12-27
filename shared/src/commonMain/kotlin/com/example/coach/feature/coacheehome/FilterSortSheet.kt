package com.example.coach.feature.coacheehome

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.coach.core.model.AudienceType
import com.example.coach.core.model.BatchType
import com.example.coach.core.model.Category
import com.example.coach.core.model.DeliveryMode
import com.example.coach.core.model.PartOfWeek
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCheckbox
import com.example.coach.designsystem.components.CoachModalBottomSheet
import com.example.coach.designsystem.components.CoachRadioButton
import com.example.coach.designsystem.theme.CoachTheme

/**
 * Playo-style master-detail filter sheet.
 *
 * Left rail: section labels. Right pane: options for the selected section.
 * Nothing applies until the user taps SEE RESULT; RESET reverts the draft to
 * a blank [CoachFilters]. It opens with the options of [openAt].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSortSheet(
    current: CoachFilters,
    openAt: FilterSection,
    categories: List<Category>,
    onApply: (CoachFilters) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(current) { mutableStateOf(current) }
    var selectedSection by remember { mutableStateOf(openAt) }

    CoachModalBottomSheet(onDismissRequest = onDismiss) {
        // Sheet title
        Text(
            text = "Filter & Sort",
            style = CoachTheme.typography.titleMedium,
            color = CoachTheme.colors.textPrimary,
            modifier = Modifier
                .padding(horizontal = CoachTheme.spacing.medium)
                .padding(top = CoachTheme.spacing.small, bottom = CoachTheme.spacing.medium)
        )

        HorizontalDivider(color = CoachTheme.colors.divider, thickness = 1.dp)

        // Master-detail area — fixed height so fillMaxHeight works for the rail + pane
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
        ) {
            // Left rail
            Column(
                modifier = Modifier
                    .width(120.dp)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .background(CoachTheme.colors.surfaceSecondary)
            ) {
                FilterSection.values().forEach { section ->
                    RailItem(
                        label = section.label,
                        selected = section == selectedSection,
                        onClick = { selectedSection = section }
                    )
                }
            }

            // Vertical separator
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(CoachTheme.colors.divider)
            )

            // Right pane
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(CoachTheme.spacing.medium),
                verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
            ) {
                when (selectedSection) {
                    FilterSection.SORT_BY -> SortByPane(draft = draft, onDraftChange = { draft = it })
                    FilterSection.CATEGORY -> CategoryPane(
                        draft = draft, categories = categories, onDraftChange = { draft = it }
                    )
                    FilterSection.WHEN -> WhenPane(draft = draft, onDraftChange = { draft = it })
                    FilterSection.DELIVERY -> DeliveryPane(draft = draft, onDraftChange = { draft = it })
                    FilterSection.AUDIENCE -> AudiencePane(draft = draft, onDraftChange = { draft = it })
                    FilterSection.BATCH -> BatchPane(draft = draft, onDraftChange = { draft = it })
                }
            }
        }

        HorizontalDivider(color = CoachTheme.colors.divider, thickness = 1.dp)

        // Footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CoachTheme.spacing.medium, vertical = CoachTheme.spacing.medium),
            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CoachButton(
                text = "Reset",
                onClick = { draft = CoachFilters() },
                variant = CoachButtonVariant.Outlined,
                modifier = Modifier.weight(1f),
                shape = CoachTheme.shapes.pill
            )
            CoachButton(
                text = "See Result",
                onClick = {
                    onApply(draft)
                    onDismiss()
                },
                variant = CoachButtonVariant.Filled,
                modifier = Modifier.weight(2f),
                shape = CoachTheme.shapes.pill
            )
        }

        Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun RailItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) {
                    CoachTheme.colors.surfacePrimary
                } else {
                    CoachTheme.colors.surfaceSecondary
                }
            )
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left indicator bar — always occupies the column; transparent when unselected
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(24.dp)
                .then(
                    if (selected) {
                        Modifier.background(CoachTheme.colors.brandPrimary, CoachTheme.shapes.pill)
                    } else {
                        Modifier
                    }
                )
        )
        Text(
            text = label,
            style = if (selected) CoachTheme.typography.labelMedium else CoachTheme.typography.bodyMedium,
            color = if (selected) CoachTheme.colors.brandPrimary else CoachTheme.colors.textSecondary,
            modifier = Modifier.padding(
                horizontal = CoachTheme.spacing.small,
                vertical = CoachTheme.spacing.medium
            )
        )
    }
}

@Composable
private fun SortByPane(draft: CoachFilters, onDraftChange: (CoachFilters) -> Unit) {
    val options = listOf(
        SortOption.RECOMMENDED to "Recommended",
        SortOption.SOONEST_FREE to "Free Soonest",
        SortOption.RATING to "Top Rated",
        SortOption.PRICE_LOW_TO_HIGH to "Price: Low to High",
        SortOption.EXPERIENCE to "Most Experienced"
    )
    options.forEach { (option, label) ->
        CoachRadioButton(
            selected = draft.sort == option,
            onClick = { onDraftChange(draft.copy(sort = option)) },
            label = label,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CategoryPane(
    draft: CoachFilters,
    categories: List<Category>,
    onDraftChange: (CoachFilters) -> Unit
) {
    if (categories.isEmpty()) {
        Text(
            text = "No categories available",
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textSecondary
        )
        return
    }
    categories.forEach { category ->
        val checked = category.id in draft.categoryIds
        CoachCheckbox(
            checked = checked,
            onCheckedChange = { selected ->
                val updated = if (selected) {
                    draft.categoryIds + category.id
                } else {
                    draft.categoryIds - category.id
                }
                onDraftChange(draft.copy(categoryIds = updated))
            },
            label = category.name,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun WhenPane(draft: CoachFilters, onDraftChange: (CoachFilters) -> Unit) {
    Text(
        text = "Coaches with a free time in the next two weeks on",
        style = CoachTheme.typography.bodyMedium,
        color = CoachTheme.colors.textSecondary
    )
    PartOfWeek.entries.forEach { part ->
        CoachCheckbox(
            checked = part in draft.freeAt,
            onCheckedChange = { isPicked ->
                onDraftChange(draft.copy(freeAt = if (isPicked) draft.freeAt + part else draft.freeAt - part))
            },
            label = part.label,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun DeliveryPane(draft: CoachFilters, onDraftChange: (CoachFilters) -> Unit) {
    val options = listOf(
        DeliveryMode.REMOTE to "Online",
        DeliveryMode.IN_PERSON to "In Person"
    )
    options.forEach { (mode, label) ->
        val checked = mode in draft.deliveryModes
        CoachCheckbox(
            checked = checked,
            onCheckedChange = { selected ->
                val updated = if (selected) {
                    draft.deliveryModes + mode
                } else {
                    draft.deliveryModes - mode
                }
                onDraftChange(draft.copy(deliveryModes = updated))
            },
            label = label,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun AudiencePane(draft: CoachFilters, onDraftChange: (CoachFilters) -> Unit) {
    val options = listOf(
        AudienceType.ADULTS to "Adults",
        AudienceType.KIDS to "Kids"
    )
    options.forEach { (type, label) ->
        val checked = type in draft.audienceTypes
        CoachCheckbox(
            checked = checked,
            onCheckedChange = { selected ->
                val updated = if (selected) {
                    draft.audienceTypes + type
                } else {
                    draft.audienceTypes - type
                }
                onDraftChange(draft.copy(audienceTypes = updated))
            },
            label = label,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun BatchPane(draft: CoachFilters, onDraftChange: (CoachFilters) -> Unit) {
    val options = listOf(
        BatchType.ONE_ON_ONE to "1-on-1 Classes",
        BatchType.GROUP to "Group Classes",
        BatchType.ONLINE to "Online Classes"
    )
    options.forEach { (type, label) ->
        val checked = type in draft.batchTypes
        CoachCheckbox(
            checked = checked,
            onCheckedChange = { selected ->
                val updated = if (selected) {
                    draft.batchTypes + type
                } else {
                    draft.batchTypes - type
                }
                onDraftChange(draft.copy(batchTypes = updated))
            },
            label = label,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
