package com.example.coach.feature.booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.coach.core.time.dayLabel
import com.example.coach.core.time.timeLabel
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.theme.CoachTheme
import kotlinx.datetime.LocalDate

/** @param keptHint What the learner doesn't lose when their time was taken, empty if nothing. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TimePicker(
    choice: TimeChoice,
    onDayClick: (LocalDate) -> Unit,
    onTimeClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    keptHint: String = ""
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.medium)) {
        if (choice.takenTime != null) {
            CoachCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(CoachTheme.spacing.medium)) {
                    Text(
                        text = "${choice.takenTime.timeLabel(choice.timeZone)} was just taken",
                        style = CoachTheme.typography.titleMedium,
                        color = CoachTheme.colors.textPrimary
                    )
                    SecondaryText("Pick another time. $keptHint".trim())
                }
            }
        }
        BookingSectionTitle("Day")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            choice.days.forEach { day ->
                CoachFilterChip(
                    label = day.dayLabel(),
                    selected = day == choice.selectedDay,
                    onClick = { onDayClick(day) }
                )
            }
        }
        BookingSectionTitle("Time")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            choice.timesOnSelectedDay.forEach { time ->
                CoachFilterChip(
                    label = time.timeLabel(choice.timeZone),
                    selected = time == choice.selectedTime,
                    onClick = { onTimeClick(time) }
                )
            }
        }
        SecondaryText("Times are in your time zone (${choice.timeZone.id}).")
    }
}

@Composable
internal fun SecondaryText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = CoachTheme.typography.bodyMedium,
        color = CoachTheme.colors.textSecondary,
        modifier = modifier
    )
}
