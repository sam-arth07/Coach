package com.example.coach.feature.booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.coach.core.time.dateLabel
import com.example.coach.core.time.dayLabel
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.theme.CoachTheme
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** Two weeks of days. Any further ones are behind "Later days", so that the times stay in sight. */
private const val FIRST_DAYS = 14

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DayPicker(
    days: List<LocalDate>,
    selectedDay: LocalDate?,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    // By date, because a coach may have a free time on only one or two days of a week.
    val limit = days.firstOrNull()?.plus(FIRST_DAYS, DateTimeUnit.DAY)
    val (near, later) = days.partition { limit == null || it < limit }
    // Once a later day was selected, they stay, also when an earlier one is picked.
    var showsLater by rememberSaveable { mutableStateOf(selectedDay in later) }
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
    ) {
        near.forEach { day ->
            CoachFilterChip(label = day.dayLabel(), selected = day == selectedDay, onClick = { onDayClick(day) })
        }
        if (showsLater) {
            later.forEach { day ->
                CoachFilterChip(label = day.dateLabel(), selected = day == selectedDay, onClick = { onDayClick(day) })
            }
        } else if (later.isNotEmpty()) {
            CoachFilterChip(label = "Later days", selected = false, onClick = { showsLater = true })
        }
    }
}
