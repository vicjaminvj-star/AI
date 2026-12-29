package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.example.ui.theme.HagglerSemanticColors
import com.example.ui.theme.HagglerTheme
import java.util.Locale

/**
 * Diagonal luminous border brush evoking polished dark smoked glass catching studio light.
 */
fun glassBorderBrush(
    colors: HagglerSemanticColors,
    accent: Color? = null,
): Brush {
    if (accent != null && accent != colors.cardBorder) {
        return Brush.linearGradient(
            colors = listOf(
                accent.copy(alpha = if (colors.isDark) 0.62f else 0.55f),
                colors.glassBorderMid.copy(alpha = if (colors.isDark) 0.24f else 0.35f),
                colors.glassBorderEnd.copy(alpha = if (colors.isDark) 0.34f else 0.40f),
            ),
            start = Offset(0f, 0f),
            end = Offset(600f, 500f),
        )
    }
    return Brush.linearGradient(
        colors = listOf(
            colors.glassBorderStart,
            colors.glassBorderMid,
            colors.glassBorderEnd,
        ),
        start = Offset(0f, 0f),
        end = Offset(600f, 500f),
    )
}

fun glassFillBrush(
    colors: HagglerSemanticColors,
    tinted: Boolean = false,
): Brush {
    return if (tinted) {
        Brush.verticalGradient(
            colors = listOf(
                colors.softLavender.copy(alpha = if (colors.isDark) 0.78f else 0.75f),
                colors.cardGradientBottom.copy(alpha = if (colors.isDark) 0.80f else 0.82f),
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                colors.cardGradientTop,
                colors.cardGradientBottom,
            ),
        )
    }
}

/**
 * Smoked-obsidian atmospheric canvas with deep sapphire, muted emerald-slate,
 * and smoked-champagne refraction pools behind translucent glass cards.
 */
@Composable
fun SoftAmbientShell(
    modifier: Modifier = Modifier,
    showBottomWave: Boolean = false,
    glowStrength: Float = 1f,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = HagglerTheme.colors
    val alphaScale = glowStrength.coerceIn(0f, 1.2f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val baseBrush = Brush.verticalGradient(
                    colors = listOf(
                        colors.ambientBaseTop,
                        colors.ambientBaseBottom,
                    ),
                )
                val sapphirePool = Brush.radialGradient(
                    colors = listOf(
                        colors.ambientGlowBlue.copy(
                            alpha = (if (colors.isDark) 0.44f else 0.30f) * alphaScale,
                        ),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.14f, size.height * 0.10f),
                    radius = size.width * 0.92f,
                )
                val champagnePool = Brush.radialGradient(
                    colors = listOf(
                        colors.ambientGlowPeach.copy(
                            alpha = (if (colors.isDark) 0.36f else 0.34f) * alphaScale,
                        ),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.92f, size.height * 0.36f),
                    radius = size.width * 0.88f,
                )
                val emeraldPool = Brush.radialGradient(
                    colors = listOf(
                        colors.ambientGlowLavender.copy(
                            alpha = (if (colors.isDark) 0.30f else 0.28f) * alphaScale,
                        ),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.45f, size.height * 0.86f),
                    radius = size.width * 0.96f,
                )
                onDrawBehind {
                    drawRect(brush = baseBrush)
                    drawRect(brush = sapphirePool)
                    drawRect(brush = champagnePool)
                    drawRect(brush = emeraldPool)
                }
            },
    ) {
        if (showBottomWave) {
            AmbientWaveBackdrop(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .align(Alignment.BottomCenter),
                topWaveAlpha = if (colors.isDark) 0.28f else 0.42f,
            )
        }
        content()
    }
}

/**
 * Translucent glassmorphic surface with diagonal fill, glowing gradient border,
 * soft ambient shadow, and crisp top-edge optical specular sheen.
 */
@Composable
fun OrganicGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    tinted: Boolean = false,
    accentBorder: Color? = null,
    elevation: Dp? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = HagglerTheme.colors
    val resolvedElevation = elevation ?: if (colors.isDark) 6.dp else 2.dp
    val borderBrush = glassBorderBrush(
        colors = colors,
        accent = if (accentBorder == colors.cardBorder) null else accentBorder,
    )
    val fillBrush = glassFillBrush(colors = colors, tinted = tinted)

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
        border = BorderStroke(1.dp, borderBrush),
    ) {
        Column(
            modifier = Modifier
                .background(fillBrush)
                .drawWithCache {
                    val sheen = Brush.verticalGradient(
                        colors = listOf(colors.glassSheenTop, Color.Transparent),
                        startY = 0f,
                        endY = 2.dp.toPx(),
                    )
                    onDrawBehind {
                        drawRect(brush = sheen)
                    }
                },
            content = content,
        )
    }
}

@Composable
fun OrganicIconMedallion(
    icon: ImageVector,
    tint: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    containerSize: Dp = 38.dp,
    iconSize: Dp = 18.dp,
    cornerRadius: Dp = 11.dp,
) {
    val colors = HagglerTheme.colors
    Box(
        modifier = modifier
            .size(containerSize)
            .clip(RoundedCornerShape(cornerRadius))
            .background(backgroundColor)
            .border(0.8.dp, glassBorderBrush(colors), RoundedCornerShape(cornerRadius)),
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
            text = title.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.0.sp,
                fontSize = 10.5.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!trailingCaption.isNullOrBlank()) {
            Text(
                text = trailingCaption,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
            )
        }
    }
}
