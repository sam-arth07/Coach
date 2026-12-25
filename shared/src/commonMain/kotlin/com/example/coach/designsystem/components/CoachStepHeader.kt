package com.example.coach.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Lucide
import com.example.coach.designsystem.theme.CoachTheme

private const val FILL_MILLIS = 500

/** Lets the screen settle first, so the step is seen filling up. */
private const val FILL_DELAY_MILLIS = 200

/**
 * The top of one screen in a flow with several steps: its name, how far along the person is, and a
 * bar per step. The bar of the step they just finished fills up when the screen opens.
 *
 * @param step The step this screen is, counted from 1.
 * @param isDone This step is finished too, while its screen is still showing.
 * @param isPreviousStepSeen The screen before already showed its own bar fill up.
 * @param onBack Leaves out the back arrow when null. [isBackEnabled] greys it out.
 */
@Composable
fun CoachStepHeader(
    title: String,
    step: Int,
    stepCount: Int,
    modifier: Modifier = Modifier,
    isDone: Boolean = false,
    isPreviousStepSeen: Boolean = false,
    onBack: (() -> Unit)? = null,
    isBackEnabled: Boolean = true
) {
    val doneCount = if (isDone) step else step - 1
    var shownCount by rememberSaveable {
        mutableIntStateOf(if (isPreviousStepSeen) doneCount else (doneCount - 1).coerceAtLeast(0))
    }
    LaunchedEffect(doneCount) { shownCount = doneCount }

    Column(modifier = modifier.fillMaxWidth().padding(bottom = CoachTheme.spacing.small)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(
                    start = if (onBack == null) CoachTheme.spacing.medium else CoachTheme.spacing.extraSmall,
                    end = CoachTheme.spacing.medium
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, enabled = isBackEnabled) {
                    Icon(
                        imageVector = Lucide.ArrowLeft,
                        contentDescription = "Back",
                        tint = if (isBackEnabled) CoachTheme.colors.textPrimary else CoachTheme.colors.textDisabled
                    )
                }
            }
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = CoachTheme.typography.labelMedium,
                color = CoachTheme.colors.textPrimary
            )
            Text(
                text = if (isDone) "$step of $stepCount done" else "Step $step of $stepCount",
                style = CoachTheme.typography.labelMedium,
                color = CoachTheme.colors.textSecondary
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = CoachTheme.spacing.medium),
            horizontalArrangement = Arrangement.spacedBy(CoachTheme.spacing.small)
        ) {
            repeat(stepCount) { index ->
                StepBar(
                    isDone = index < shownCount,
                    isCurrent = index == step - 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StepBar(isDone: Boolean, isCurrent: Boolean, modifier: Modifier = Modifier) {
    val colors = CoachTheme.colors
    val fill by animateFloatAsState(
        targetValue = if (isDone) 1f else 0f,
        animationSpec = tween(FILL_MILLIS, delayMillis = FILL_DELAY_MILLIS),
        label = "step_fill"
    )
    val track by animateColorAsState(
        targetValue = if (isCurrent) colors.brandPrimary else colors.divider,
        label = "step_track"
    )
    Box(modifier = modifier.height(6.dp).clip(CoachTheme.shapes.pill).background(track)) {
        Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(fill).background(colors.feedbackSuccess))
    }
}
