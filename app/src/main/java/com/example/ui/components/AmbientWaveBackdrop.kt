package com.example.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.example.ui.theme.HagglerTheme

/**
 * Soft translucent lavender-blue organic wave backdrop anchored along the bottom
 * of Home and Plan screens. Cached inside [drawWithCache] to avoid per-frame allocations.
 */
@Composable
fun AmbientWaveBackdrop(
    modifier: Modifier = Modifier,
    topWaveAlpha: Float = 0.65f,
) {
    val colors = HagglerTheme.colors

    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height

            val wave1 = Path().apply {
                moveTo(0f, h * 0.36f)
                cubicTo(w * 0.22f, h * 0.04f, w * 0.48f, h * 0.64f, w * 0.76f, h * 0.28f)
                cubicTo(w * 0.88f, h * 0.14f, w * 0.96f, h * 0.24f, w, h * 0.20f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            val wave1Brush = Brush.verticalGradient(
                colors = listOf(
                    colors.wavePrimary.copy(alpha = topWaveAlpha),
                    colors.waveSecondary.copy(alpha = topWaveAlpha * 0.55f),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = h,
            )

            val wave2 = Path().apply {
                moveTo(0f, h * 0.58f)
                cubicTo(w * 0.28f, h * 0.34f, w * 0.58f, h * 0.84f, w, h * 0.42f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            val wave2Brush = Brush.linearGradient(
                colors = listOf(
                    colors.waveSecondary.copy(alpha = if (colors.isDark) 0.58f else 0.72f),
                    colors.wavePrimary.copy(alpha = if (colors.isDark) 0.48f else 0.45f),
                ),
                start = Offset(0f, h * 0.4f),
                end = Offset(w, h),
            )

            onDrawBehind {
                drawPath(path = wave1, brush = wave1Brush)
                drawPath(path = wave2, brush = wave2Brush)
            }
        },
    )
}
