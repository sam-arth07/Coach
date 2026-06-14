package com.example.coach.designsystem.components

import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.coach.designsystem.theme.CoachTheme

/**
 * A custom TabGroup implementation with an animated indicator.
 *
 * @param selectedTabIndex Current active tab index.
 * @param onTabSelected Callback when a tab is clicked.
 * @param tabs List of strings for tab labels.
 * @param modifier Modifier for the TabRow.
 */
@Composable
fun CoachTabGroup(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    tabs: List<String>,
    modifier: Modifier = Modifier
) {
    SecondaryTabRow(
        selectedTabIndex = selectedTabIndex,
        modifier = modifier,
        containerColor = CoachTheme.colors.surfacePrimary,
        contentColor = CoachTheme.colors.brandPrimary,
        indicator = {
            SecondaryIndicator(
                modifier = Modifier.tabIndicatorOffset(selectedTabIndex),
                color = CoachTheme.colors.brandPrimary
            )
        },
        divider = {
            CoachSeparator()
        }
    ) {
        tabs.forEachIndexed { index, label ->
            val isSelected = index == selectedTabIndex
            Tab(
                selected = isSelected,
                onClick = { onTabSelected(index) },
                text = {
                    Text(
                        text = label,
                        style = CoachTheme.typography.labelMedium,
                        color = if (isSelected) CoachTheme.colors.brandPrimary else CoachTheme.colors.textSecondary
                    )
                }
            )
        }
    }
}
