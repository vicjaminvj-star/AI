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
    val glassBorderStart: Color,
    val glassBorderMid: Color,
    val glassBorderEnd: Color,
    val glassSheenTop: Color,
    val glassGlowRim: Color,
)

private val LightSemanticColors = HagglerSemanticColors(
    isDark = false,
    primaryBlue = PrimaryBlue,
    aiPurple = AiPurple,
    aiPurpleSoft = AiPurpleSoft,
    softLavender = SoftLavender,
    cardBackground = Color(0xFFFFFEFC).copy(alpha = 0.92f),
    cardBorder = OrganicCardBorderLight,
    glassPillBackground = Color(0xFFFDFCFA).copy(alpha = 0.90f),
    glassPillBorder = SubtleBorderLight,
    queryBubble = SoftBlueBubble,
    queryBubbleText = TextPrimaryLight,
    iconCircle = IconCircleLight,
    rewardsGold = Color(0xFF9E7B38),
    rewardsGoldBg = RewardsGoldBgLight,
    rewardsGoldText = RewardsGoldDeep,
    verifiedGreen = VerifiedGreen,
    verifiedGreenBg = VerifiedGreenBgLight,
    offerPurpleBg = OfferPurpleBgLight,
    wavePrimary = Color(0xFFEDE8DF),
    waveSecondary = Color(0xFFE7E9EE),
    subtleDivider = Color(0xFFEAE6DE),
    photoOverlayPill = Color(0xFFFFFEFC).copy(alpha = 0.92f),
    ambientGlowLavender = AmbientLavenderWashLight,
    ambientGlowBlue = AmbientBlueWashLight,
    ambientGlowPeach = AmbientPeachWashLight,
    ambientBaseTop = Color(0xFFFAF9F6),
    ambientBaseBottom = AmbientBaseBottomLight,
    cardGradientTop = Color(0xFFFFFEFC).copy(alpha = 0.96f),
    cardGradientBottom = OrganicCardGradientEndLight.copy(alpha = 0.90f),
    cardAccentBorder = OrganicCardHighlightLight,
    glassBorderStart = Color.White.copy(alpha = 0.95f),
    glassBorderMid = Color(0xFFD8D3C8).copy(alpha = 0.72f),
    glassBorderEnd = Color(0xFFCBBBA0).copy(alpha = 0.45f),
    glassSheenTop = Color.White.copy(alpha = 0.75f),
    glassGlowRim = Color(0xFF8B99B8).copy(alpha = 0.16f),
)

private val DarkSemanticColors = HagglerSemanticColors(
    isDark = true,
    primaryBlue = Color(0xFFF4F1EA),
    aiPurple = Color(0xFF9EB4DF),
    aiPurpleSoft = Color(0xFF7D93BD),
    softLavender = Color(0xFF1A2233).copy(alpha = 0.68f),
    cardBackground = DarkSurfaceCard.copy(alpha = 0.56f),
    cardBorder = Color(0xFF90A7D1).copy(alpha = 0.24f),
    glassPillBackground = DarkSurfaceGlass.copy(alpha = 0.62f),
    glassPillBorder = Color(0xFFB8C9E8).copy(alpha = 0.28f),
    queryBubble = DarkQueryBubble.copy(alpha = 0.80f),
    queryBubbleText = TextPrimaryDark,
    iconCircle = DarkIconCircle.copy(alpha = 0.78f),
    rewardsGold = RewardsGold,
    rewardsGoldBg = RewardsGoldBgDark.copy(alpha = 0.82f),
    rewardsGoldText = Color(0xFFE7CE9B),
    verifiedGreen = VerifiedGreenDark,
    verifiedGreenBg = VerifiedGreenBgDark.copy(alpha = 0.84f),
    offerPurpleBg = OfferPurpleBgDark.copy(alpha = 0.80f),
    wavePrimary = Color(0xFF161E2E),
    waveSecondary = Color(0xFF121B24),
    subtleDivider = Color(0xFF9EB4DF).copy(alpha = 0.14f),
    photoOverlayPill = Color(0xFF0A0E17).copy(alpha = 0.82f),
    ambientGlowLavender = AmbientLavenderWashDark,
    ambientGlowBlue = AmbientBlueWashDark,
    ambientGlowPeach = AmbientPeachWashDark,
    ambientBaseTop = DarkBgDeep,
    ambientBaseBottom = Color(0xFF0C101A),
    cardGradientTop = Color(0xFF1A2234).copy(alpha = 0.58f),
    cardGradientBottom = OrganicCardGradientEndDark.copy(alpha = 0.70f),
    cardAccentBorder = Color(0xFFB7CBEB).copy(alpha = 0.34f),
    glassBorderStart = Color(0xFFE8F0FF).copy(alpha = 0.42f),
    glassBorderMid = Color(0xFF8AA7D9).copy(alpha = 0.20f),
    glassBorderEnd = Color(0xFFD8B774).copy(alpha = 0.28f),
    glassSheenTop = Color.White.copy(alpha = 0.22f),
    glassGlowRim = Color(0xFF9EB4DF).copy(alpha = 0.20f),
)

val LocalHagglerColors = staticCompositionLocalOf { DarkSemanticColors }

private val HagglerLightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color(0xFFFAF9F6),
    primaryContainer = SoftBlueBubble,
    onPrimaryContainer = TextPrimaryLight,
    secondary = AiPurple,
    onSecondary = Color(0xFFFAF9F6),
    secondaryContainer = SoftLavender,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = Color(0xFF9E7B38),
    onTertiary = Color(0xFFFAF9F6),
    background = Color(0xFFFAF9F6),
    onBackground = TextPrimaryLight,
    surface = Color(0xFFFFFEFC),
    onSurface = TextPrimaryLight,
    surfaceVariant = SoftSurfaceLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = SubtleBorderLight,
    outlineVariant = SoftLavenderBorder,
)

private val HagglerDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF4F1EA),
    onPrimary = Color(0xFF0C0E14),
    primaryContainer = Color(0xFF1E273B),
    onPrimaryContainer = TextPrimaryDark,
    secondary = Color(0xFF9EB4DF),
    onSecondary = Color(0xFF0C0E14),
    secondaryContainer = Color(0xFF1A2233),
    onSecondaryContainer = TextPrimaryDark,
    tertiary = RewardsGold,
    onTertiary = Color(0xFF0C0E14),
    background = DarkBgDeep,
    onBackground = TextPrimaryDark,
    surface = DarkBgElevated,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceGlass,
    onSurfaceVariant = TextSecondaryDark,
    outline = DarkBorderGlass.copy(alpha = 0.26f),
    outlineVariant = Color(0xFF283246),
)

val HagglerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AskHagglerTheme(
    darkTheme: Boolean = true,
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
