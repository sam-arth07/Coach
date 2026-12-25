package com.example.coach.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.theme.CoachTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

private const val CONFETTI_MILLIS = 2_600
private const val CONFETTI_COUNT = 70
private const val TICK_MILLIS = 350

/**
 * Confetti that falls once over whatever is behind it, for a step someone just finished. It takes
 * no touches, and shows nothing when animations are turned off on the phone.
 */
@Composable
fun CoachConfetti(modifier: Modifier = Modifier) {
    val colors = CoachTheme.colors
    val palette = remember(colors) {
        listOf(colors.feedbackSuccess, colors.feedbackWarning, colors.feedbackInfo, colors.brandPrimary)
    }
    val pieces = remember { List(CONFETTI_COUNT) { ConfettiPiece(Random) } }
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) { time.animateTo(1f, tween(CONFETTI_MILLIS, easing = LinearEasing)) }

    Canvas(modifier) {
        if (time.value < 1f) {
            pieces.forEachIndexed { index, piece ->
                val color = palette[index % palette.size]
                with(piece) { draw(time.value, color) }
            }
        }
    }
}

private class ConfettiPiece(random: Random) {
    private val x = random.nextFloat()
    private val startY = -0.5f * random.nextFloat()
    private val fall = 1.3f + 0.7f * random.nextFloat()
    private val sway = 0.02f + 0.04f * random.nextFloat()
    private val phase = random.nextFloat()
    private val turns = 1f + 3f * random.nextFloat()
    private val width = (6 + random.nextInt(5)).dp
    private val height = (8 + random.nextInt(7)).dp

    fun DrawScope.draw(time: Float, color: Color) {
        val angle = 2 * PI.toFloat() * (phase + turns * time)
        val center = Offset(
            x = size.width * (x + sway * sin(angle)),
            y = size.height * (startY + fall * time)
        )
        // Seen from the side now and then, the way paper flutters.
        val paper = Size(width.toPx() * (0.3f + 0.7f * abs(cos(angle))), height.toPx())
        val alpha = ((1f - time) / FADE).coerceIn(0f, 1f)
        rotate(degrees = 360f * (phase + turns * time) / 2, pivot = center) {
            drawRect(color, center - Offset(paper.width / 2, paper.height / 2), paper, alpha)
        }
    }

    private companion object {
        const val FADE = 0.25f
    }
}

/** A tick that pops up and draws itself. [description] is read out by screen readers. */
@Composable
fun CoachSuccessTick(description: String, modifier: Modifier = Modifier, size: Dp = 88.dp) {
    val background = CoachTheme.colors.feedbackSuccess
    val tint = CoachTheme.colors.surfacePrimary
    val pop = remember { Animatable(0.3f) }
    val drawn = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)) }
        drawn.animateTo(1f, tween(TICK_MILLIS, delayMillis = TICK_MILLIS / 3))
    }

    Canvas(modifier.size(size).semantics { contentDescription = description }) {
        scale(pop.value) {
            drawCircle(background)
            drawTick(tint, drawn.value)
        }
    }
}

private fun DrawScope.drawTick(color: Color, fraction: Float) {
    val tick = Path().apply {
        moveTo(size.width * 0.30f, size.height * 0.52f)
        lineTo(size.width * 0.44f, size.height * 0.66f)
        lineTo(size.width * 0.71f, size.height * 0.37f)
    }
    drawPath(
        path = tick.firstPart(fraction),
        color = color,
        style = Stroke(width = size.width * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/** The path from its start up to [fraction] of its length. */
internal fun Path.firstPart(fraction: Float): Path {
    val whole = PathMeasure().also { it.setPath(this, forceClosed = false) }
    return Path().also { whole.getSegment(0f, whole.length * fraction, it, startWithMoveTo = true) }
}
