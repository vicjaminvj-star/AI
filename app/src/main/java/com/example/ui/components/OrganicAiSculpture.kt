package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.brain.models.SculptureState
import com.example.ui.theme.HagglerTheme
import com.example.ui.theme.SculptureBlue
import com.example.ui.theme.SculptureLavender
import com.example.ui.theme.SculpturePeriwinkle
import com.example.ui.theme.SculptureViolet
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * Living 3D translucent organic AI sculpture inspired by Mind Space for Natural AI.
 *
 * Responds fluidly to all 9 real AI Brain states (IDLE, LISTENING, UNDERSTANDING,
 * PROCESSING, SEARCHING, PLANNING, EXECUTING, COMPLETED, ERROR) with breathing,
 * layered iridescent glass ribbons, specular rims, pulsing halo waves, and
 * orbiting caustic light motes during active intelligence workflows.
 *
 * Performance architecture:
 * - All [Path]s, [Brush]es, and [Stroke]s are allocated once inside [drawWithCache].
 * - Animated [State] floats are read strictly inside the Draw phase (zero 60/120 FPS recompositions).
 * - Isolated on its own [graphicsLayer] so sibling UI never re-renders.
 */
@Composable
fun OrganicAiSculpture(
    state: SculptureState,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    contentDesc: String = "Organic Ask Haggler AI intelligence visual",
    onTap: (() -> Unit)? = null,
) {
    val isDark = HagglerTheme.colors.isDark
    var tapPulseCount by remember { mutableIntStateOf(0) }
    var tapBoostTarget by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(tapPulseCount) {
        if (tapPulseCount > 0) {
            tapBoostTarget = 1f
            delay(180L)
            tapBoostTarget = 0f
        }
    }

    val tapBoostState: State<Float> = animateFloatAsState(
        targetValue = tapBoostTarget,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 280f),
        label = "sculptureTapBoost",
    )

    val targetScale = when (state) {
        SculptureState.IDLE -> 1.0f
        SculptureState.LISTENING -> 1.06f
        SculptureState.UNDERSTANDING -> 1.045f
        SculptureState.PROCESSING -> 1.075f
        SculptureState.SEARCHING -> 1.11f
        SculptureState.PLANNING -> 1.055f
        SculptureState.EXECUTING -> 1.085f
        SculptureState.COMPLETED -> 1.025f
        SculptureState.ERROR -> 0.94f
    }

    val reactiveScaleState: State<Float> = animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.66f, stiffness = 190f),
        label = "sculptureReactiveScale",
    )

    val isActiveWorkflow = state == SculptureState.PROCESSING ||
        state == SculptureState.SEARCHING ||
        state == SculptureState.PLANNING ||
        state == SculptureState.EXECUTING ||
        state == SculptureState.UNDERSTANDING ||
        state == SculptureState.LISTENING

    val phaseState: State<Float>
    val breathState: State<Float>
    val pulseRingState: State<Float>

    if (reducedMotion) {
        phaseState = remember { mutableFloatStateOf(0.35f) }
        breathState = remember { mutableFloatStateOf(0.5f) }
        pulseRingState = remember { mutableFloatStateOf(0f) }
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "sculptureMotion")
        val animDuration = when (state) {
            SculptureState.PROCESSING, SculptureState.EXECUTING -> 2800
            SculptureState.SEARCHING, SculptureState.PLANNING -> 4200
            SculptureState.LISTENING, SculptureState.UNDERSTANDING -> 5800
            SculptureState.ERROR -> 8600
            else -> 11500
        }
        phaseState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = animDuration, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "sculpturePhase",
        )
        breathState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (state) {
                        SculptureState.PROCESSING, SculptureState.SEARCHING -> 1650
                        SculptureState.EXECUTING, SculptureState.PLANNING -> 2100
                        SculptureState.LISTENING -> 2600
                        else -> 4400
                    },
                    easing = FastOutSlowInEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "sculptureBreath",
        )
        pulseRingState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isActiveWorkflow) 2100 else 5200,
                    easing = FastOutSlowInEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "sculpturePulseRing",
        )
    }

    val accentTint = when (state) {
        SculptureState.ERROR -> Color(0xFFDC2626)
        SculptureState.COMPLETED -> Color(0xFF16A34A)
        SculptureState.EXECUTING, SculptureState.PLANNING -> SculptureBlue
        SculptureState.LISTENING -> Color(0xFF8B5CF6)
        else -> SculptureViolet
    }
    val secondaryAccent = when (state) {
        SculptureState.ERROR -> Color(0xFFFCA5A5)
        SculptureState.COMPLETED -> Color(0xFF6EE7B7)
        SculptureState.PLANNING -> Color(0xFFA5B4FC)
        else -> SculpturePeriwinkle
    }

    val spread = when (state) {
        SculptureState.SEARCHING -> 1.12f
        SculptureState.EXECUTING -> 1.07f
        SculptureState.PLANNING -> 0.92f
        SculptureState.ERROR -> 0.90f
        else -> 1.0f
    }
    val rotAmp1 = when (state) {
        SculptureState.PLANNING -> 13f
        SculptureState.PROCESSING -> 10f
        else -> 6f
    }
    val rotAmp2 = when (state) {
        SculptureState.EXECUTING -> 16f
        SculptureState.SEARCHING -> 12f
        else -> 7f
    }
    val showOrbs = isActiveWorkflow || state == SculptureState.COMPLETED

    val tapModifier = if (onTap != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                tapPulseCount += 1
                onTap()
            },
        )
    } else {
        Modifier
    }

    Spacer(
        modifier = modifier
            .then(tapModifier)
            .semantics { contentDescription = "$contentDesc: ${state.label}" }
            .graphicsLayer { clip = false }
            .drawWithCache {
                val minDim = size.minDimension
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = minDim * 0.43f
                val center = Offset(cx, cy)

                // Five overlapping organic blown-glass ribbon geometries
                val p1 = buildPetalPath(cx, cy, r * 0.90f, r * 0.56f, -0.32f)
                val p2 = buildPetalPath(cx, cy, r * 0.80f, r * 0.50f, 0.28f)
                val p3 = buildPetalPath(cx, cy, r * 0.84f, r * 0.52f, -0.18f)
                val p4 = buildPetalPath(cx, cy, r * 0.78f, r * 0.42f, -0.36f)
                val p5 = buildPetalPath(cx, cy, r * 0.56f, r * 0.34f, 0.22f)

                val glowBrush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(
                            accentTint.copy(alpha = 0.42f),
                            SculptureBlue.copy(alpha = 0.16f),
                            Color.Transparent,
                        )
                    } else {
                        listOf(
                            (if (state == SculptureState.ERROR || state == SculptureState.COMPLETED) accentTint else SculptureLavender)
                                .copy(alpha = if (state == SculptureState.ERROR || state == SculptureState.COMPLETED) 0.24f else 0.50f),
                            secondaryAccent.copy(alpha = 0.18f),
                            Color.Transparent,
                        )
                    },
                    center = center,
                    radius = r * 1.38f,
                )

                val fill1 = petalFillBrush(
                    cx, cy, r * 0.90f, r * 0.56f,
                    listOf(
                        SculptureLavender.copy(alpha = if (isDark) 0.32f else 0.56f),
                        accentTint.copy(alpha = if (isDark) 0.22f else 0.30f),
                        SculptureBlue.copy(alpha = if (isDark) 0.16f else 0.20f),
                    ),
                )
                val rim1 = petalRimBrush(cx, cy, r * 0.90f, r * 0.56f, Color.White.copy(alpha = if (isDark) 0.48f else 0.88f))
                val stroke1 = Stroke(width = minDim * 0.008f, cap = StrokeCap.Round)

                val fill2 = petalFillBrush(
                    cx, cy, r * 0.80f, r * 0.50f,
                    listOf(
                        secondaryAccent.copy(alpha = if (isDark) 0.32f else 0.56f),
                        SculptureViolet.copy(alpha = if (isDark) 0.42f else 0.44f),
                        SculptureBlue.copy(alpha = if (isDark) 0.28f else 0.24f),
                    ),
                )
                val rim2 = petalRimBrush(cx, cy, r * 0.80f, r * 0.50f, Color.White.copy(alpha = if (isDark) 0.58f else 0.92f))
                val stroke2 = Stroke(width = minDim * 0.009f, cap = StrokeCap.Round)

                val fill3 = petalFillBrush(
                    cx, cy, r * 0.84f, r * 0.52f,
                    listOf(
                        Color(0xFFE9D5FF).copy(alpha = if (isDark) 0.28f else 0.54f),
                        accentTint.copy(alpha = if (isDark) 0.56f else 0.60f),
                        SculptureBlue.copy(alpha = if (isDark) 0.44f else 0.34f),
                    ),
                )
                val rim3 = petalRimBrush(cx, cy, r * 0.84f, r * 0.52f, Color.White.copy(alpha = if (isDark) 0.72f else 0.96f))
                val stroke3 = Stroke(width = minDim * 0.011f, cap = StrokeCap.Round)

                val fill4 = petalFillBrush(
                    cx, cy, r * 0.78f, r * 0.42f,
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.30f else 0.78f),
                        SculptureLavender.copy(alpha = if (isDark) 0.38f else 0.52f),
                        SculptureViolet.copy(alpha = if (isDark) 0.40f else 0.42f),
                    ),
                )
                val rim4 = petalRimBrush(cx, cy, r * 0.78f, r * 0.42f, Color.White.copy(alpha = if (isDark) 0.82f else 0.99f))
                val stroke4 = Stroke(width = minDim * 0.010f, cap = StrokeCap.Round)

                val fill5 = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.44f else 0.82f),
                        secondaryAccent.copy(alpha = if (isDark) 0.34f else 0.42f),
                        Color.Transparent,
                    ),
                    center = Offset(cx - r * 0.14f, cy - r * 0.10f),
                    radius = r * 0.58f,
                )

                val coreCenter = Offset(cx - r * 0.12f, cy - r * 0.09f)
                val coreBrush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.62f else 0.86f),
                        SculptureLavender.copy(alpha = if (isDark) 0.24f else 0.28f),
                        Color.Transparent,
                    ),
                    center = coreCenter,
                    radius = r * 0.46f,
                )

                val specularBrush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.45f else 0.90f),
                        Color.Transparent,
                    ),
                    center = Offset(cx - r * 0.28f, cy - r * 0.22f),
                    radius = r * 0.26f,
                )

                val ringStroke = Stroke(width = minDim * 0.008f, cap = StrokeCap.Round)
                val orbGlowColor = if (isDark) Color.White else accentTint

                onDrawBehind {
                    val phase = phaseState.value
                    val breath = breathState.value
                    val pulseProgress = pulseRingState.value
                    val tapBoost = tapBoostState.value
                    val totalScale = reactiveScaleState.value * (0.962f + breath * 0.058f + tapBoost * 0.065f)
                    val s = sin(phase)
                    val c = cos(phase)

                    // Soft ambient volumetric glow
                    drawCircle(brush = glowBrush, radius = r * (1.28f + breath * 0.10f), center = center)

                    // Expanding state-reactive translucent aura ring
                    if (!reducedMotion && (isActiveWorkflow || tapBoost > 0.02f)) {
                        val ringRadius = r * (0.76f + pulseProgress * 0.54f)
                        val ringAlpha = (1f - pulseProgress) * if (isDark) 0.34f else 0.26f
                        drawCircle(
                            color = accentTint.copy(alpha = ringAlpha),
                            radius = ringRadius,
                            center = center,
                            style = ringStroke,
                        )
                    }

                    scale(scaleX = totalScale, scaleY = totalScale, pivot = center) {
                        // Layer 1: deep rear violet veil
                        rotate(degrees = -18f + s * rotAmp1, pivot = center) {
                            translate(
                                left = -r * 0.13f * spread + c * r * 0.045f,
                                top = -r * 0.10f * spread + s * r * 0.032f,
                            ) {
                                drawPath(path = p1, brush = fill1)
                                drawPath(path = p1, brush = rim1, style = stroke1)
                            }
                        }
                        // Layer 2: counter-drifting periwinkle wing
                        rotate(degrees = 26f + cos(phase * 1.15f) * rotAmp2, pivot = center) {
                            translate(
                                left = r * 0.24f * spread + s * r * 0.045f,
                                top = r * 0.06f * spread,
                            ) {
                                drawPath(path = p2, brush = fill2)
                                drawPath(path = p2, brush = rim2, style = stroke2)
                            }
                        }
                        // Layer 3: hero chromatic glass ribbon
                        rotate(degrees = -34f + sin(phase * 0.9f + 1.2f) * 7f, pivot = center) {
                            translate(
                                left = -r * 0.02f,
                                top = -r * 0.04f + c * r * 0.042f,
                            ) {
                                drawPath(path = p3, brush = fill3)
                                drawPath(path = p3, brush = rim3, style = stroke3)
                            }
                        }
                        // Layer 4: crisp translucent white-lavender sheen ribbon
                        rotate(degrees = 12f - sin(phase * 1.3f) * 7.5f, pivot = center) {
                            translate(
                                left = -r * 0.14f + sin(phase * 0.8f) * r * 0.032f,
                                top = r * 0.14f,
                            ) {
                                drawPath(path = p4, brush = fill4)
                                drawPath(path = p4, brush = rim4, style = stroke4)
                            }
                        }
                        // Layer 5: suspended inner glass core facet
                        rotate(degrees = -8f + cos(phase * 1.4f) * 9f, pivot = center) {
                            translate(left = r * 0.04f * s, top = -r * 0.03f * c) {
                                drawPath(path = p5, brush = fill5)
                            }
                        }

                        // Soft internal luminosity & top-left 3D specular highlight
                        drawCircle(brush = coreBrush, radius = r * 0.46f, center = coreCenter)
                        drawCircle(
                            brush = specularBrush,
                            radius = r * 0.26f,
                            center = Offset(cx - r * 0.28f + s * r * 0.02f, cy - r * 0.22f + c * r * 0.02f),
                        )

                        // Orbiting caustic light motes when Brain is actively thinking/listening/completed
                        if (showOrbs && !reducedMotion) {
                            val orbRadius = r * (0.86f + breath * 0.08f)
                            val moteAlpha = if (state == SculptureState.COMPLETED) 0.50f else 0.72f
                            for (i in 0..2) {
                                val angle = phase * (1f + i * 0.25f) + i * 2.094f
                                val ox = cx + cos(angle) * orbRadius
                                val oy = cy + sin(angle) * orbRadius * 0.68f
                                val dotSize = minDim * (0.016f + if (i == 0) 0.008f else 0f)
                                drawCircle(
                                    color = orbGlowColor.copy(alpha = moteAlpha * 0.26f),
                                    radius = dotSize * 2.4f,
                                    center = Offset(ox, oy),
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = moteAlpha),
                                    radius = dotSize,
                                    center = Offset(ox, oy),
                                )
                            }
                        }
                    }
                }
            },
    )
}

private fun buildPetalPath(cx: Float, cy: Float, rx: Float, ry: Float, tilt: Float): Path = Path().apply {
    val left = cx - rx
    val right = cx + rx
    val top = cy - ry
    val bottom = cy + ry
    moveTo(left, cy + ry * tilt * 0.4f)
    cubicTo(
        left + rx * 0.18f, top - ry * 0.36f,
        right - rx * 0.28f, top + ry * 0.08f,
        right, cy - ry * tilt * 0.45f,
    )
    cubicTo(
        right - rx * 0.14f, bottom + ry * 0.34f,
        left + rx * 0.26f, bottom - ry * 0.08f,
        left, cy + ry * tilt * 0.4f,
    )
    close()
}

private fun petalFillBrush(cx: Float, cy: Float, rx: Float, ry: Float, colors: List<Color>): Brush =
    Brush.linearGradient(
        colors = colors,
        start = Offset(cx - rx * 0.9f, cy - ry * 0.85f),
        end = Offset(cx + rx * 0.9f, cy + ry * 0.92f),
    )

private fun petalRimBrush(cx: Float, cy: Float, rx: Float, ry: Float, rimColor: Color): Brush =
    Brush.linearGradient(
        colors = listOf(rimColor, rimColor.copy(alpha = 0.22f), rimColor.copy(alpha = 0.78f)),
        start = Offset(cx - rx, cy - ry),
        end = Offset(cx + rx, cy + ry),
    )
