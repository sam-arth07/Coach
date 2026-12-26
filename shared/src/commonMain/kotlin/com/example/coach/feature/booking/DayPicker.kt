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
import kotlinx.datetime.LocalDate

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
    var showsAll by rememberSaveable { mutableStateOf(false) }
    val hasMore = days.size > FIRST_DAYS && !showsAll && selectedDay !in days.drop(FIRST_DAYS)
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
        verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
    ) {
        days.take(if (hasMore) FIRST_DAYS else days.size).forEachIndexed { index, day ->
            CoachFilterChip(
                label = if (index < FIRST_DAYS) day.dayLabel() else day.dateLabel(),
                selected = day == selectedDay,
                onClick = { onDayClick(day) }
            )
        }
        if (hasMore) CoachFilterChip(label = "Later days", selected = false, onClick = { showsAll = true })
    }
}
