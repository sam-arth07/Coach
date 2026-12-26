package com.example.coach.feature.booking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.example.coach.core.time.dateIn
import com.example.coach.core.time.dateLabel
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachFilterChip
import com.example.coach.designsystem.components.CoachInlineButton
import com.example.coach.designsystem.theme.CoachTheme
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** Single dates on which nobody can book, for a holiday or a busy day. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DaysOff(
    dates: List<LocalDate>,
    onIntent: (SessionHoursContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)) {
        BookingSectionTitle("Days off")
        Text(
            text = "Nobody can book you on these dates. Sessions you already have on them stay, so cancel those yourself.",
            style = CoachTheme.typography.bodyMedium,
            color = CoachTheme.colors.textSecondary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small),
            verticalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            dates.forEach { date ->
                CoachFilterChip(
                    label = date.dateLabel(),
                    selected = true,
                    onClick = { onIntent(SessionHoursContract.Intent.OnDayOffRemoved(date)) },
                    modifier = Modifier.semantics { contentDescription = "Remove ${date.dateLabel()}" },
                    leadingIcon = Lucide.X
                )
            }
        }
        CoachInlineButton(
            text = "Add a day off",
            onClick = { onIntent(SessionHoursContract.Intent.OnAddDayOffClicked) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DayOffPicker(timeZone: String?, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    // Days off are dates where the hours are kept, which may not be where the phone is.
    val today = remember(timeZone) {
        val zone = timeZone?.let { runCatching { TimeZone.of(it) }.getOrNull() } ?: TimeZone.currentSystemDefault()
        Clock.System.now().toEpochMilliseconds().dateIn(zone)
    }
    // The picker counts in UTC, whatever zone the phone is in.
    val state = rememberDatePickerState(
        selectableDates = remember(today) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis.dateIn(TimeZone.UTC) >= today
                override fun isSelectableYear(year: Int) = year in today.year..today.year + 1
            }
        }
    )
    val colors = DatePickerDefaults.colors(containerColor = CoachTheme.colors.surfacePrimary)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            CoachButton(
                text = "Add",
                onClick = { state.selectedDateMillis?.let { onPick(it.dateIn(TimeZone.UTC)) } },
                enabled = state.selectedDateMillis != null,
                variant = CoachButtonVariant.Text
            )
        },
        dismissButton = { CoachButton(text = "Cancel", onClick = onDismiss, variant = CoachButtonVariant.Text) },
        colors = colors
    ) {
        DatePicker(state = state, colors = colors)
    }
}
