package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class HagglerSemanticColors(
    val isDark: Boolean,
    val primaryBlue: Color,
    val aiPurple: Color,
    val aiPurpleSoft: Color,
    val softLavender: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val glassPillBackground: Color,
    val glassPillBorder: Color,
    val queryBubble: Color,
    val queryBubbleText: Color,
    val iconCircle: Color,
    val rewardsGold: Color,
    val rewardsGoldBg: Color,
    val rewardsGoldText: Color,
    val verifiedGreen: Color,
    val verifiedGreenBg: Color,
    val offerPurpleBg: Color,
    val wavePrimary: Color,
    val waveSecondary: Color,
    val subtleDivider: Color,
    val photoOverlayPill: Color,
    val ambientGlowLavender: Color,
    val ambientGlowBlue: Color,
    val ambientGlowPeach: Color,
    val ambientBaseTop: Color,
    val ambientBaseBottom: Color,
    val cardGradientTop: Color,
    val cardGradientBottom: Color,
    val cardAccentBorder: Color,
)

private val LightSemanticColors = HagglerSemanticColors(
    isDark = false,
    primaryBlue = PrimaryBlue,
    aiPurple = AiPurple,
    aiPurpleSoft = AiPurpleSoft,
    softLavender = SoftLavender,
    cardBackground = PureWhite,
    cardBorder = OrganicCardBorderLight,
    glassPillBackground = PureWhite.copy(alpha = 0.92f),
    glassPillBorder = SoftLavenderBorder,
    queryBubble = SoftBlueBubble,
    queryBubbleText = TextPrimaryLight,
    iconCircle = IconCircleLight,
    rewardsGold = RewardsGold,
    rewardsGoldBg = RewardsGoldBgLight,
    rewardsGoldText = TextPrimaryLight,
    verifiedGreen = VerifiedGreen,
    verifiedGreenBg = VerifiedGreenBgLight,
    offerPurpleBg = OfferPurpleBgLight,
    wavePrimary = Color(0xFFE7DEFF),
    waveSecondary = Color(0xFFDCE7FF),
    subtleDivider = Color(0xFFEEEEF6),
    photoOverlayPill = PureWhite.copy(alpha = 0.92f),
    ambientGlowLavender = AmbientLavenderWashLight,
    ambientGlowBlue = AmbientBlueWashLight,
    ambientGlowPeach = AmbientPeachWashLight,
    ambientBaseTop = PureWhite,
    ambientBaseBottom = AmbientBaseBottomLight,
    cardGradientTop = PureWhite,
    cardGradientBottom = OrganicCardGradientEndLight,
    cardAccentBorder = OrganicCardHighlightLight,
)

private val DarkSemanticColors = HagglerSemanticColors(
    isDark = true,
    primaryBlue = PrimaryBlue,
    aiPurple = AiPurpleLight,
    aiPurpleSoft = AiPurpleSoft,
    softLavender = Color(0xFF2D245A),
    cardBackground = DarkSurfaceCard.copy(alpha = 0.88f),
    cardBorder = DarkBorderGlass.copy(alpha = 0.65f),
    glassPillBackground = DarkSurfaceGlass.copy(alpha = 0.84f),
    glassPillBorder = Color(0xFF6B5CC2).copy(alpha = 0.55f),
    queryBubble = DarkQueryBubble.copy(alpha = 0.88f),
    queryBubbleText = TextPrimaryDark,
    iconCircle = DarkIconCircle.copy(alpha = 0.85f),
    rewardsGold = RewardsGold,
    rewardsGoldBg = RewardsGoldBgDark,
    rewardsGoldText = TextPrimaryDark,
    verifiedGreen = Color(0xFF4ADE80),
    verifiedGreenBg = VerifiedGreenBgDark,
    offerPurpleBg = OfferPurpleBgDark,
    wavePrimary = Color(0xFF4A369C),
    waveSecondary = Color(0xFF332D87),
    subtleDivider = Color(0xFF3D3470),
    photoOverlayPill = Color(0xFF191338).copy(alpha = 0.78f),
    ambientGlowLavender = AmbientLavenderWashDark,
    ambientGlowBlue = AmbientBlueWashDark,
    ambientGlowPeach = AmbientPeachWashDark,
    ambientBaseTop = Color(0xFF1A143A),
    ambientBaseBottom = Color(0xFF171232),
    cardGradientTop = DarkSurfaceCard.copy(alpha = 0.92f),
    cardGradientBottom = OrganicCardGradientEndDark.copy(alpha = 0.90f),
    cardAccentBorder = Color(0xFF6B5CC2).copy(alpha = 0.42f),
)

val LocalHagglerColors = staticCompositionLocalOf { LightSemanticColors }

private val HagglerLightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = PureWhite,
    primaryContainer = SoftBlueBubble,
    onPrimaryContainer = PrimaryBlue,
    secondary = AiPurple,
    onSecondary = PureWhite,
    secondaryContainer = SoftLavender,
    onSecondaryContainer = AiPurple,
    tertiary = RewardsGold,
    onTertiary = TextPrimaryLight,
    background = PureWhite,
    onBackground = TextPrimaryLight,
    surface = PureWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = SoftSurfaceLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = SubtleBorderLight,
    outlineVariant = SoftLavenderBorder,
)

private val HagglerDarkColorScheme = darkColorScheme(
    primary = PrimaryBlue,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFF233569),
    onPrimaryContainer = TextPrimaryDark,
    secondary = AiPurpleLight,
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFF372C6E),
    onSecondaryContainer = TextPrimaryDark,
    tertiary = RewardsGold,
    onTertiary = TextPrimaryLight,
    background = DarkBgDeep,
    onBackground = TextPrimaryDark,
    surface = DarkBgElevated,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceGlass,
    onSurfaceVariant = TextSecondaryDark,
    outline = DarkBorderGlass,
    outlineVariant = Color(0xFF3D3470),
)

val HagglerShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun AskHagglerTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) HagglerDarkColorScheme else HagglerLightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalHagglerColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AskHagglerTypography,
            shapes = HagglerShapes,
            content = content,
        )
    }
}

object HagglerTheme {
    val colors: HagglerSemanticColors
        @Composable
        get() = LocalHagglerColors.current
}
