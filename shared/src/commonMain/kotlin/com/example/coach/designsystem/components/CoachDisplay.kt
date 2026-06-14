package com.example.coach.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.coach.designsystem.theme.CoachTheme

enum class CoachCardVariant {
    Elevated,
    Outlined,
    Filled
}

@Composable
fun CoachCard(
    modifier: Modifier = Modifier,
    variant: CoachCardVariant = CoachCardVariant.Filled,
    content: @Composable () -> Unit
) {
    val colors = CoachTheme.colors
    when (variant) {
        CoachCardVariant.Elevated -> {
            Card(
                modifier = modifier,
                colors = CardDefaults.cardColors(containerColor = colors.surfacePrimary),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                content = { content() }
            )
        }
        CoachCardVariant.Outlined -> {
            OutlinedCard(
                modifier = modifier,
                colors = CardDefaults.cardColors(containerColor = colors.surfacePrimary),
                border = borderStroke(1.dp, colors.inputBorder),
                content = { content() }
            )
        }
        CoachCardVariant.Filled -> {
            Card(
                modifier = modifier,
                colors = CardDefaults.cardColors(containerColor = colors.surfaceSecondary),
                content = { content() }
            )
        }
    }
}

@Composable
fun CoachAvatar(
    imagePainter: Painter? = null,
    modifier: Modifier = Modifier,
    size: Dp = 80.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(CoachTheme.colors.surfaceSecondary)
            .border(2.dp, CoachTheme.colors.brandPrimary, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (imagePainter != null) {
            Image(
                painter = imagePainter,
                contentDescription = "Avatar",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
fun CoachDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = 1.dp,
    color: Color = CoachTheme.colors.inputBorder
) {
    HorizontalDivider(
        modifier = modifier,
        thickness = thickness,
        color = color
    )
}

// Helper for border stroke
@Composable
private fun borderStroke(width: Dp, color: Color) = androidx.compose.foundation.BorderStroke(width, color)
