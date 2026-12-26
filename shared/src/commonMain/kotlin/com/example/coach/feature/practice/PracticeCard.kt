package com.example.coach.feature.practice

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.example.coach.designsystem.components.CoachButton
import com.example.coach.designsystem.components.CoachButtonVariant
import com.example.coach.designsystem.components.CoachCard
import com.example.coach.designsystem.components.CoachCardVariant
import com.example.coach.designsystem.theme.CoachTheme

/** How many tasks show before the learner asks for the rest. */
private const val FIRST_TASKS = 3

/** What the learner's coaches gave them to do, to tick off right here. Empty without any. */
@Composable
internal fun PracticeCard(
    state: PracticeCardContract.State,
    onIntent: (PracticeCardContract.Intent) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.items.isEmpty()) return
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    CoachCard(modifier = modifier.fillMaxWidth(), variant = CoachCardVariant.Outlined) {
        Column(modifier = Modifier.padding(CoachTheme.spacing.medium)) {
            Text(
                text = if (state.isAllDone) "All done. Well done!" else "Your practice",
                style = CoachTheme.typography.titleMedium,
                color = CoachTheme.colors.textPrimary
            )
            (if (isExpanded) state.items else state.items.take(FIRST_TASKS)).forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PracticeRow(
                        text = item.task.text,
                        isDone = item.isDone,
                        onDoneChange = { onIntent(PracticeCardContract.Intent.OnDoneChanged(item.task.id, it)) },
                        detail = item.task.coachName.takeIf { it.isNotBlank() }?.let { "From $it" },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onIntent(PracticeCardContract.Intent.OnTaskClicked(item.task.threadId)) }) {
                        Icon(
                            imageVector = Lucide.ChevronRight,
                            contentDescription = "All tasks from ${item.task.coachName.ifBlank { "this coach" }}",
                            tint = CoachTheme.colors.textSecondary
                        )
                    }
                }
            }
            if (!isExpanded && state.items.size > FIRST_TASKS) {
                CoachButton(
                    text = "Show all ${state.items.size}",
                    onClick = { isExpanded = true },
                    variant = CoachButtonVariant.Text,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
