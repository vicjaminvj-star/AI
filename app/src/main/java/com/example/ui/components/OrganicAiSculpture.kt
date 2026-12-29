package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.example.brain.models.AiSentiment
import com.example.brain.models.SculptureState
import com.example.ui.theme.HagglerTheme
import com.example.ui.theme.SculptureBlue
import com.example.ui.theme.SculptureLavender
import com.example.ui.theme.SculpturePeriwinkle
import com.example.ui.theme.SculptureViolet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Living 3D translucent organic AI sculpture that breathes, dynamically morphs
 * its silhouette aspect ratios, and smoothly shifts translucent color gradients
 * in response to real AI Brain states, streaming tool calls, and sentiment.
 */
@Composable
fun OrganicAiSculpture(
    state: SculptureState,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    contentDesc: String = "Organic Ask Haggler AI intelligence visual",
    activeToolName: String? = null,
    sentiment: AiSentiment = AiSentiment.CALM,
    onTap: (() -> Unit)? = null,
) {
    val isDark = HagglerTheme.colors.isDark
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()

    var tapPulseCount by remember { mutableIntStateOf(0) }
    var tapBoostTarget by remember { mutableFloatStateOf(0f) }
    var tapSpinKickTarget by remember { mutableFloatStateOf(0f) }
    val activeRipples = remember { mutableStateListOf<SculptureTapRipple>() }
    val harmonicWavePath = remember { Path() }

    LaunchedEffect(tapPulseCount) {
        if (tapPulseCount > 0) {
            tapBoostTarget = 1f
            tapSpinKickTarget = if (tapPulseCount % 2 == 0) 10f else -10f
            delay(175L)
            tapBoostTarget = 0f
            tapSpinKickTarget = 0f
        }
    }

    val tapBoostState: State<Float> = animateFloatAsState(
        targetValue = tapBoostTarget,
        animationSpec = spring(dampingRatio = 0.46f, stiffness = 310f),
        label = "sculptureTapBoost",
    )
    val tapSpinKickState: State<Float> = animateFloatAsState(
        targetValue = tapSpinKickTarget,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 180f),
        label = "sculptureTapSpinKick",
    )

    // Tool- & sentiment-driven frosted glass palette (refined mineral tones)
    val targetPrimaryColor = when {
        state == SculptureState.ERROR || sentiment == AiSentiment.CAUTION -> Color(0xFFB45309)
        activeToolName == "memory_retrieval" || activeToolName == "save_memory" -> Color(0xFF9E7B38)
        activeToolName == "build_plan" || activeToolName == "refine_plan" -> Color(0xFF3E4A6D)
        activeToolName == "search_catalogue" -> Color(0xFF537089)
        activeToolName == "verify_listing_ids" || state == SculptureState.COMPLETED || sentiment == AiSentiment.POSITIVE -> Color(0xFF2D6A4F)
        activeToolName == "schedule_reminder_preview" -> Color(0xFF57534E)
        state == SculptureState.EXECUTING || state == SculptureState.PLANNING -> SculptureBlue
        state == SculptureState.LISTENING -> Color(0xFF5D6B8E)
        else -> SculptureViolet
    }
    val targetSecondaryColor = when {
        state == SculptureState.ERROR || sentiment == AiSentiment.CAUTION -> Color(0xFFD6B485)
        activeToolName == "memory_retrieval" || activeToolName == "save_memory" -> Color(0xFFD8C6A3)
        activeToolName == "build_plan" || activeToolName == "refine_plan" -> Color(0xFF9FB0CC)
        activeToolName == "search_catalogue" -> Color(0xFFAABCCB)
        activeToolName == "verify_listing_ids" || state == SculptureState.COMPLETED || sentiment == AiSentiment.POSITIVE -> Color(0xFF9AC0AD)
        else -> SculpturePeriwinkle
    }

    val accentTint by animateColorAsState(
        targetValue = targetPrimaryColor,
        animationSpec = tween(durationMillis = if (reducedMotion) 120 else 420),
        label = "sculpturePrimaryColor",
    )
    val secondaryAccent by animateColorAsState(
        targetValue = targetSecondaryColor,
        animationSpec = tween(durationMillis = if (reducedMotion) 120 else 420),
        label = "sculptureSecondaryColor",
    )

    // Tool- & sentiment-driven silhouette morph ratios (smooth spring morphing!)
    val targetStretchX = when {
        activeToolName == "search_catalogue" -> 1.13f
        activeToolName == "build_plan" || activeToolName == "refine_plan" -> 1.09f
        activeToolName == "memory_retrieval" || activeToolName == "save_memory" -> 0.89f
        activeToolName == "verify_listing_ids" -> 1.02f
        sentiment == AiSentiment.POSITIVE -> 1.07f
        state == SculptureState.ERROR || sentiment == AiSentiment.CAUTION -> 0.91f
        else -> 1.0f
    }
    val targetStretchY = when {
        activeToolName == "search_catalogue" -> 0.90f
        activeToolName == "build_plan" || activeToolName == "refine_plan" -> 0.94f
        activeToolName == "memory_retrieval" || activeToolName == "save_memory" -> 1.10f
        activeToolName == "verify_listing_ids" -> 1.02f
        sentiment == AiSentiment.POSITIVE -> 1.05f
        state == SculptureState.ERROR || sentiment == AiSentiment.CAUTION -> 0.93f
        else -> 1.0f
    }
    val targetTwistBias = when {
        activeToolName == "build_plan" || activeToolName == "refine_plan" -> 16f
        activeToolName == "search_catalogue" -> -12f
        activeToolName == "memory_retrieval" || activeToolName == "save_memory" -> 24f
        activeToolName == "verify_listing_ids" -> 0f
        sentiment == AiSentiment.CAUTION -> -18f
        else -> 0f
    }

    val morphXState: State<Float> = animateFloatAsState(
        targetValue = targetStretchX,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 140f),
        label = "sculptureMorphX",
    )
    val morphYState: State<Float> = animateFloatAsState(
        targetValue = targetStretchY,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 140f),
        label = "sculptureMorphY",
    )
    val twistBiasState: State<Float> = animateFloatAsState(
        targetValue = targetTwistBias,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 120f),
        label = "sculptureTwistBias",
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
        state == SculptureState.LISTENING ||
        activeToolName != null

    val phaseState: State<Float>
    val breathState: State<Float>
    val pulseRingState: State<Float>

    if (reducedMotion) {
        phaseState = remember { mutableFloatStateOf(0.35f) }
        breathState = remember { mutableFloatStateOf(0.5f) }
        pulseRingState = remember { mutableFloatStateOf(0f) }
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "sculptureMotion")
        val animDuration = when {
            activeToolName != null -> 2600
            state == SculptureState.PROCESSING || state == SculptureState.EXECUTING -> 2800
            state == SculptureState.SEARCHING || state == SculptureState.PLANNING -> 4200
            state == SculptureState.LISTENING || state == SculptureState.UNDERSTANDING -> 5800
            state == SculptureState.ERROR -> 8600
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
                    durationMillis = if (isActiveWorkflow) 1900 else 5200,
                    easing = FastOutSlowInEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "sculpturePulseRing",
        )
    }

    val spread = when {
        activeToolName == "search_catalogue" || state == SculptureState.SEARCHING -> 1.13f
        activeToolName == "memory_retrieval" || activeToolName == "save_memory" -> 0.88f
        state == SculptureState.EXECUTING -> 1.07f
        state == SculptureState.PLANNING -> 0.94f
        state == SculptureState.ERROR -> 0.90f
        else -> 1.0f
    }
    val rotAmp1 = if (activeToolName != null || state == SculptureState.PLANNING) 13f else 6f
    val rotAmp2 = if (state == SculptureState.EXECUTING || state == SculptureState.SEARCHING) 16f else 7f
    val showOrbs = isActiveWorkflow || state == SculptureState.COMPLETED

    val triggerTap: (Offset?) -> Unit = { tapOriginFraction ->
        val nextCount = tapPulseCount + 1
        tapPulseCount = nextCount

        // Subtle tactile double-pulse haptic feedback respecting system haptic settings
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        if (!reducedMotion) {
            coroutineScope.launch {
                delay(78L)
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
        }

        // Soft crystalline harmonic chime matching the current AI sentiment
        coroutineScope.launch(Dispatchers.IO) {
            SculptureChimeSynthesizer.playSoftChime(appContext, sentiment, nextCount)
        }

        // Spawn multi-ring audio-visual ripple from the exact tap point
        val origin = tapOriginFraction ?: Offset(0.5f, 0.5f)
        val ripple = SculptureTapRipple(
            id = nextCount,
            originXFraction = origin.x.coerceIn(0.15f, 0.85f),
            originYFraction = origin.y.coerceIn(0.15f, 0.85f),
            primaryColor = accentTint,
            secondaryColor = secondaryAccent,
            progress = Animatable(0f),
        )
        if (activeRipples.size >= 4) {
            activeRipples.removeAt(0)
        }
        activeRipples.add(ripple)
        coroutineScope.launch {
            ripple.progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = if (reducedMotion) 420 else 960,
                    easing = LinearEasing,
                ),
            )
            activeRipples.remove(ripple)
        }

        onTap?.invoke()
    }

    val currentTriggerTap by rememberUpdatedState(triggerTap)

    Spacer(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fx = if (size.width > 0) offset.x / size.width else 0.5f
                    val fy = if (size.height > 0) offset.y / size.height else 0.5f
                    currentTriggerTap(Offset(fx, fy))
                }
            }
            .semantics {
                val toolDesc = activeToolName?.let { ", tool $it" }.orEmpty()
                contentDescription = "$contentDesc: ${state.label}, ${sentiment.label}$toolDesc"
                role = Role.Button
                onClick(label = "Pulse AI sculpture") {
                    currentTriggerTap(null)
                    true
                }
            }
            .graphicsLayer { clip = false }
            .drawWithCache {
                val minDim = size.minDimension
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = minDim * 0.43f
                val center = Offset(cx, cy)

                val p1 = buildPetalPath(cx, cy, r * 0.90f, r * 0.56f, -0.32f)
                val p2 = buildPetalPath(cx, cy, r * 0.80f, r * 0.50f, 0.28f)
                val p3 = buildPetalPath(cx, cy, r * 0.84f, r * 0.52f, -0.18f)
                val p4 = buildPetalPath(cx, cy, r * 0.78f, r * 0.42f, -0.36f)
                val p5 = buildPetalPath(cx, cy, r * 0.56f, r * 0.34f, 0.22f)

                val glowBrush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(
                            accentTint.copy(alpha = 0.44f),
                            secondaryAccent.copy(alpha = 0.18f),
                            Color.Transparent,
                        )
                    } else {
                        listOf(
                            accentTint.copy(alpha = if (state == SculptureState.IDLE && activeToolName == null) 0.22f else 0.30f),
                            secondaryAccent.copy(alpha = 0.22f),
                            Color.Transparent,
                        )
                    },
                    center = center,
                    radius = r * 1.40f,
                )

                val fill1 = petalFillBrush(
                    cx, cy, r * 0.90f, r * 0.56f,
                    listOf(
                        SculptureLavender.copy(alpha = if (isDark) 0.30f else 0.54f),
                        accentTint.copy(alpha = if (isDark) 0.28f else 0.34f),
                        secondaryAccent.copy(alpha = if (isDark) 0.18f else 0.24f),
                    ),
                )
                val rim1 = petalRimBrush(cx, cy, r * 0.90f, r * 0.56f, Color.White.copy(alpha = if (isDark) 0.48f else 0.88f))
                val stroke1 = Stroke(width = minDim * 0.008f, cap = StrokeCap.Round)

                val fill2 = petalFillBrush(
                    cx, cy, r * 0.80f, r * 0.50f,
                    listOf(
                        secondaryAccent.copy(alpha = if (isDark) 0.34f else 0.56f),
                        accentTint.copy(alpha = if (isDark) 0.44f else 0.44f),
                        SculptureBlue.copy(alpha = if (isDark) 0.26f else 0.22f),
                    ),
                )
                val rim2 = petalRimBrush(cx, cy, r * 0.80f, r * 0.50f, Color.White.copy(alpha = if (isDark) 0.58f else 0.92f))
                val stroke2 = Stroke(width = minDim * 0.009f, cap = StrokeCap.Round)

                val fill3 = petalFillBrush(
                    cx, cy, r * 0.84f, r * 0.52f,
                    listOf(
                        Color(0xFFECE9E2).copy(alpha = if (isDark) 0.24f else 0.56f),
                        accentTint.copy(alpha = if (isDark) 0.52f else 0.50f),
                        secondaryAccent.copy(alpha = if (isDark) 0.40f else 0.36f),
                    ),
                )
                val rim3 = petalRimBrush(cx, cy, r * 0.84f, r * 0.52f, Color.White.copy(alpha = if (isDark) 0.72f else 0.96f))
                val stroke3 = Stroke(width = minDim * 0.011f, cap = StrokeCap.Round)

                val fill4 = petalFillBrush(
                    cx, cy, r * 0.78f, r * 0.42f,
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.30f else 0.78f),
                        secondaryAccent.copy(alpha = if (isDark) 0.38f else 0.50f),
                        accentTint.copy(alpha = if (isDark) 0.42f else 0.40f),
                    ),
                )
                val rim4 = petalRimBrush(cx, cy, r * 0.78f, r * 0.42f, Color.White.copy(alpha = if (isDark) 0.82f else 0.99f))
                val stroke4 = Stroke(width = minDim * 0.010f, cap = StrokeCap.Round)

                val fill5 = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.46f else 0.84f),
                        secondaryAccent.copy(alpha = if (isDark) 0.34f else 0.44f),
                        Color.Transparent,
                    ),
                    center = Offset(cx - r * 0.14f, cy - r * 0.10f),
                    radius = r * 0.58f,
                )

                val coreCenter = Offset(cx - r * 0.12f, cy - r * 0.09f)
                val coreBrush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.62f else 0.86f),
                        accentTint.copy(alpha = if (isDark) 0.24f else 0.26f),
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
                    val tapSpin = tapSpinKickState.value
                    val baseScale = reactiveScaleState.value * (0.962f + breath * 0.058f + tapBoost * 0.075f)
                    // Subtle elastic liquid-glass squash-and-stretch on tap impulse
                    val sx = baseScale * morphXState.value * (1f + tapBoost * 0.03f)
                    val sy = baseScale * morphYState.value * (1f - tapBoost * 0.02f)
                    val twist = twistBiasState.value + tapSpin
                    val s = sin(phase)
                    val c = cos(phase)

                    drawCircle(brush = glowBrush, radius = r * (1.28f + breath * 0.10f + tapBoost * 0.12f), center = center)

                    if (!reducedMotion && (isActiveWorkflow || tapBoost > 0.02f)) {
                        val ringRadius = r * (0.76f + pulseProgress * 0.54f)
                        val ringAlpha = (1f - pulseProgress) * if (isDark) 0.36f else 0.28f
                        drawCircle(
                            color = accentTint.copy(alpha = ringAlpha),
                            radius = ringRadius,
                            center = center,
                            style = ringStroke,
                        )
                    }

                    scale(scaleX = sx, scaleY = sy, pivot = center) {
                        rotate(degrees = -18f + twist * 0.6f + s * rotAmp1, pivot = center) {
                            translate(
                                left = -r * 0.13f * spread + c * r * 0.045f,
                                top = -r * 0.10f * spread + s * r * 0.032f,
                            ) {
                                drawPath(path = p1, brush = fill1)
                                drawPath(path = p1, brush = rim1, style = stroke1)
                            }
                        }
                        rotate(degrees = 26f - twist * 0.5f + cos(phase * 1.15f) * rotAmp2, pivot = center) {
                            translate(
                                left = r * 0.24f * spread + s * r * 0.045f,
                                top = r * 0.06f * spread,
                            ) {
                                drawPath(path = p2, brush = fill2)
                                drawPath(path = p2, brush = rim2, style = stroke2)
                            }
                        }
                        rotate(degrees = -34f + twist + sin(phase * 0.9f + 1.2f) * 7f, pivot = center) {
                            translate(
                                left = -r * 0.02f,
                                top = -r * 0.04f + c * r * 0.042f,
                            ) {
                                drawPath(path = p3, brush = fill3)
                                drawPath(path = p3, brush = rim3, style = stroke3)
                            }
                        }
                        rotate(degrees = 12f - twist * 0.4f - sin(phase * 1.3f) * 7.5f, pivot = center) {
                            translate(
                                left = -r * 0.14f + sin(phase * 0.8f) * r * 0.032f,
                                top = r * 0.14f,
                            ) {
                                drawPath(path = p4, brush = fill4)
                                drawPath(path = p4, brush = rim4, style = stroke4)
                            }
                        }
                        rotate(degrees = -8f + twist * 0.7f + cos(phase * 1.4f) * 9f, pivot = center) {
                            translate(left = r * 0.04f * s, top = -r * 0.03f * c) {
                                drawPath(path = p5, brush = fill5)
                            }
                        }

                        drawCircle(brush = coreBrush, radius = r * 0.46f, center = coreCenter)
                        drawCircle(
                            brush = specularBrush,
                            radius = r * 0.26f,
                            center = Offset(cx - r * 0.28f + s * r * 0.02f, cy - r * 0.22f + c * r * 0.02f),
                        )

                        if (showOrbs && !reducedMotion) {
                            val orbRadius = r * (0.86f + breath * 0.08f)
                            val moteAlpha = if (state == SculptureState.COMPLETED) 0.50f else 0.76f
                            for (i in 0..2) {
                                val angle = phase * (1f + i * 0.25f) + i * 2.094f
                                val ox = cx + cos(angle) * orbRadius
                                val oy = cy + sin(angle) * orbRadius * 0.68f
                                val dotSize = minDim * (0.016f + if (i == 0) 0.008f else 0f)
                                drawCircle(
                                    color = orbGlowColor.copy(alpha = moteAlpha * 0.28f),
                                    radius = dotSize * 2.5f,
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

                    // Draw interactive audio-visual ripples above the sculpture glass petals
                    activeRipples.forEach { ripple ->
                        val t = ripple.progress.value
                        val origin = Offset(
                            x = size.width * ripple.originXFraction,
                            y = size.height * ripple.originYFraction,
                        )
                        val eased = 1f - (1f - t) * (1f - t)
                        val maxRadius = r * 1.48f

                        if (reducedMotion) {
                            val haloAlpha = (1f - t) * if (isDark) 0.36f else 0.26f
                            drawCircle(
                                color = ripple.primaryColor.copy(alpha = haloAlpha),
                                radius = r * (0.45f + eased * 0.65f),
                                center = origin,
                            )
                        } else {
                            // 1) Soft luminous impact bloom at tap origin
                            if (t < 0.45f) {
                                val flashT = t / 0.45f
                                val flashAlpha = (1f - flashT) * (1f - flashT) * if (isDark) 0.42f else 0.34f
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = flashAlpha),
                                            ripple.primaryColor.copy(alpha = flashAlpha * 0.65f),
                                            Color.Transparent,
                                        ),
                                        center = origin,
                                        radius = r * (0.28f + flashT * 0.48f),
                                    ),
                                    radius = r * (0.28f + flashT * 0.48f),
                                    center = origin,
                                )
                            }

                            // 2) Primary harmonic audio-wave ring echoing the crystalline chime
                            val waveAlpha = (1f - t) * (1f - t) * if (isDark) 0.72f else 0.56f
                            val waveRadius = r * 0.14f + maxRadius * eased
                            val waveAmp = minDim * 0.022f * (1f - t) * sin(t * PI.toFloat()).coerceAtLeast(0f)
                            buildHarmonicWavePath(
                                path = harmonicWavePath,
                                cx = origin.x,
                                cy = origin.y,
                                baseRadius = waveRadius,
                                amplitude = waveAmp,
                                phase = phase * 3f + ripple.id * 1.1f,
                                lobes = 8,
                            )
                            drawPath(
                                path = harmonicWavePath,
                                color = ripple.primaryColor.copy(alpha = waveAlpha),
                                style = Stroke(
                                    width = minDim * (0.015f - t * 0.008f).coerceAtLeast(0.003f),
                                    cap = StrokeCap.Round,
                                ),
                            )
                            drawPath(
                                path = harmonicWavePath,
                                color = Color.White.copy(alpha = waveAlpha * 0.7f),
                                style = Stroke(
                                    width = minDim * 0.004f,
                                    cap = StrokeCap.Round,
                                ),
                            )

                            // 3) Two staggered concentric glass echo rings
                            for (ringIdx in 1..2) {
                                val delayFrac = ringIdx * 0.16f
                                if (t > delayFrac) {
                                    val rt = ((t - delayFrac) / (1f - delayFrac)).coerceIn(0f, 1f)
                                    val rEased = 1f - (1f - rt) * (1f - rt)
                                    val rAlpha = (1f - rt) * (1f - rt) * if (ringIdx == 1) 0.46f else 0.30f
                                    val ringColor = if (ringIdx == 1) ripple.secondaryColor else Color.White
                                    drawCircle(
                                        color = ringColor.copy(alpha = rAlpha),
                                        radius = r * 0.10f + maxRadius * (0.88f - ringIdx * 0.12f) * rEased,
                                        center = origin,
                                        style = Stroke(width = minDim * (0.010f - rt * 0.006f).coerceAtLeast(0.002f)),
                                    )
                                }
                            }

                            // 4) Six subtle radiating sparkle motes
                            val spokeDist = r * (0.18f + eased * 1.12f)
                            val sparkAlpha = (1f - t) * (1f - t) * 0.85f
                            for (sIdx in 0 until 6) {
                                val angle = (sIdx * (PI / 3.0) + ripple.id * 0.45).toFloat()
                                val sxDot = origin.x + cos(angle) * spokeDist
                                val syDot = origin.y + sin(angle) * spokeDist
                                val dotRadius = minDim * (0.013f * (1f - t * 0.65f))
                                drawCircle(
                                    color = ripple.secondaryColor.copy(alpha = sparkAlpha * 0.45f),
                                    radius = dotRadius * 2.1f,
                                    center = Offset(sxDot, syDot),
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = sparkAlpha),
                                    radius = dotRadius,
                                    center = Offset(sxDot, syDot),
                                )
                            }
                        }
                    }
                }
            },
    )
}

private class SculptureTapRipple(
    val id: Int,
    val originXFraction: Float,
    val originYFraction: Float,
    val primaryColor: Color,
    val secondaryColor: Color,
    val progress: Animatable<Float, *>,
)

private fun buildHarmonicWavePath(
    path: Path,
    cx: Float,
    cy: Float,
    baseRadius: Float,
    amplitude: Float,
    phase: Float,
    lobes: Int,
    segments: Int = 64,
) {
    path.reset()
    val twoPi = (PI * 2.0).toFloat()
    for (i in 0..segments) {
        val theta = (i.toFloat() / segments) * twoPi
        val rMod = baseRadius + amplitude * sin(theta * lobes + phase)
        val x = cx + cos(theta) * rMod
        val y = cy + sin(theta) * rMod
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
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
