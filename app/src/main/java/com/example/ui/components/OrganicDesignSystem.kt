package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.HagglerTheme

/**
 * Shared edge-to-edge white-theme shell backdrop with cached soft lavender,
 * subtle blue, and warm peach atmospheric radial washes (Mind Space aesthetic).
 */
@Composable
fun SoftAmbientShell(
    modifier: Modifier = Modifier,
    showBottomWave: Boolean = false,
    glowStrength: Float = 1f,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = HagglerTheme.colors
    val alphaScale = glowStrength.coerceIn(0f, 1.25f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val baseBrush = Brush.verticalGradient(
                    colors = listOf(
                        colors.ambientBaseTop,
                        colors.ambientBaseTop,
                        colors.ambientBaseBottom,
                    ),
                )
                val lavenderGlow = Brush.radialGradient(
                    colors = listOf(
                        colors.ambientGlowLavender.copy(
                            alpha = (if (colors.isDark) 0.28f else 0.62f) * alphaScale,
                        ),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.16f, size.height * 0.18f),
                    radius = size.width * 0.90f,
                )
                val blueGlow = Brush.radialGradient(
                    colors = listOf(
                        colors.ambientGlowBlue.copy(
                            alpha = (if (colors.isDark) 0.22f else 0.52f) * alphaScale,
                        ),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.56f),
                    radius = size.width * 0.80f,
                )
                val peachGlow = Brush.radialGradient(
                    colors = listOf(
                        colors.ambientGlowPeach.copy(
                            alpha = (if (colors.isDark) 0.16f else 0.48f) * alphaScale,
                        ),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.86f, size.height * 0.22f),
                    radius = size.width * 0.72f,
                )
                onDrawBehind {
                    drawRect(brush = baseBrush)
                    drawRect(brush = lavenderGlow)
                    drawRect(brush = peachGlow)
                    drawRect(brush = blueGlow)
                }
            },
    ) {
        if (showBottomWave) {
            AmbientWaveBackdrop(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .align(Alignment.BottomCenter),
                topWaveAlpha = if (colors.isDark) 0.52f else 0.68f,
            )
        }
        content()
    }
}

/**
 * Reusable rounded organic card with subtle white-to-lavender inner wash,
 * delicate border hairline, and restrained Material 3 elevation.
 */
@Composable
fun OrganicGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tinted: Boolean = false,
    accentBorder: Color? = null,
    elevation: Dp? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = HagglerTheme.colors
    val resolvedElevation = elevation ?: if (colors.isDark) 2.dp else 3.dp
    val borderColor = accentBorder ?: if (tinted) colors.aiPurple.copy(alpha = 0.22f) else colors.cardBorder
    val gradientColors = if (tinted) {
        listOf(
            colors.softLavender.copy(alpha = if (colors.isDark) 0.78f else 0.72f),
            colors.cardGradientTop,
        )
    } else {
        listOf(
            colors.cardGradientTop,
            colors.cardGradientBottom,
        )
    }

    val clickableModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        modifier
    }

    Surface(
        modifier = clickableModifier,
        shape = shape,
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = resolvedElevation,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.background(
                brush = Brush.linearGradient(
                    colors = gradientColors,
                    start = Offset.Zero,
                    end = Offset(0f, 360f),
                ),
            ),
            content = content,
        )
    }
}

/**
 * Soft rounded squircle icon badge used inside organic cards and empty states.
 */
@Composable
fun OrganicIconMedallion(
    icon: ImageVector,
    tint: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    containerSize: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    cornerRadius: Dp = 14.dp,
) {
    Box(
        modifier = modifier
            .size(containerSize)
            .clip(RoundedCornerShape(cornerRadius))
            .background(backgroundColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Clean section header row with optional trailing micro-badge.
 */
@Composable
fun OrganicSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailingCaption: String? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (!trailingCaption.isNullOrBlank()) {
            Text(
                text = trailingCaption,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
