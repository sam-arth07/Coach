package com.example.coach.designsystem.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.CircleX
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TriangleAlert
import com.example.coach.designsystem.theme.CoachTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Semantic variants for global snackbars/toasts.
 */
enum class CoachSnackbarType {
    Success,
    Info,
    Warning,
    Error
}

/**
 * Custom visuals so the snackbar type survives the trip through [SnackbarHostState].
 */
private data class CoachSnackbarVisuals(
    override val message: String,
    override val actionLabel: String?,
    val type: CoachSnackbarType,
    override val duration: SnackbarDuration = SnackbarDuration.Short,
    override val withDismissAction: Boolean = false
) : SnackbarVisuals

/**
 * A centralized manager for handling Snackbars globally.
 */
object CoachSnackbarManager {
    val hostState = SnackbarHostState()

    // Own scope so a snackbar outlives the screen that requested it (a snackbar
    // launched from a screen's effect collector would be dismissed mid-display
    // when navigation disposes that screen's LaunchedEffect).
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /**
     * Fire-and-forget: shows the snackbar without suspending the caller, so
     * effect collectors are never blocked waiting for dismissal.
     */
    fun show(
        message: String,
        type: CoachSnackbarType = CoachSnackbarType.Info,
        actionLabel: String? = null
    ) {
        scope.launch { showMessage(message, type, actionLabel) }
    }

    suspend fun showMessage(
        message: String,
        type: CoachSnackbarType = CoachSnackbarType.Info,
        actionLabel: String? = null
    ) {
        hostState.showSnackbar(
            CoachSnackbarVisuals(
                message = message,
                actionLabel = actionLabel,
                type = type
            )
        )
    }
}

/**
 * The standard snackbar component for the Coach project.
 * A content-hugging card (not edge-to-edge) with a type icon, meant to be
 * hosted at the top of the screen by [CoachBaseScreen].
 */
@Composable
fun CoachSnackbar(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier,
        snackbar = { data ->
            val type = (data.visuals as? CoachSnackbarVisuals)?.type ?: CoachSnackbarType.Info
            val colors = CoachTheme.colors
            val containerColor = when (type) {
                CoachSnackbarType.Success -> colors.feedbackSuccess
                CoachSnackbarType.Info -> colors.feedbackInfo
                CoachSnackbarType.Warning -> colors.feedbackWarning
                CoachSnackbarType.Error -> colors.feedbackError
            }
            val icon: ImageVector = when (type) {
                CoachSnackbarType.Success -> Lucide.CircleCheck
                CoachSnackbarType.Info -> Lucide.Info
                CoachSnackbarType.Warning -> Lucide.TriangleAlert
                CoachSnackbarType.Error -> Lucide.CircleX
            }

            Surface(
                modifier = Modifier
                    .padding(horizontal = CoachTheme.spacing.large)
                    .wrapContentWidth()
                    .widthIn(max = 480.dp),
                shape = CoachTheme.shapes.large,
                color = containerColor,
                contentColor = Color.White,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = CoachTheme.spacing.medium,
                        vertical = CoachTheme.spacing.small
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = rememberVectorPainter(icon),
                        contentDescription = type.name,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(CoachTheme.spacing.small))
                    Text(
                        text = data.visuals.message,
                        style = CoachTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    data.visuals.actionLabel?.let { label ->
                        Spacer(Modifier.width(CoachTheme.spacing.small))
                        TextButton(onClick = { data.performAction() }) {
                            Text(
                                text = label,
                                color = Color.White,
                                style = CoachTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    )
}
