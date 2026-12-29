package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.brain.models.ContextSnapshot
import com.example.brain.models.ProactiveSuggestion
import com.example.brain.models.SculptureState
import com.example.ui.components.FloatingAiInput
import com.example.ui.components.HomeBrandHeader
import com.example.ui.components.OrganicAiSculpture
import com.example.ui.components.OrganicGlassCard
import com.example.ui.components.OrganicIconMedallion
import com.example.ui.components.OrganicSectionHeader
import com.example.ui.components.SoftAmbientShell
import com.example.ui.theme.HagglerTheme

/**
 * Screen 1 — Intelligence Home featuring the living organic AI sculpture,
 * context-aware greeting, intelligent quick actions, ongoing plan cue,
 * quick access to My AI Brain, and floating natural-language input.
 */
@Composable
fun HomeScreen(
    queryInput: String,
    onQueryInputChange: (String) -> Unit,
    onSubmitQuery: () -> Unit,
    onQuickActionClick: (String) -> Unit,
    onOpenPersonalSpace: () -> Unit,
    onOpenBrain: () -> Unit,
    onOpenActivePlan: () -> Unit,
    contextSnapshot: ContextSnapshot,
    sculptureState: SculptureState,
    isThinking: Boolean,
    reducedMotion: Boolean,
    memoryCount: Int,
    proactiveSuggestions: List<ProactiveSuggestion> = emptyList(),
    onRunProactive: (ProactiveSuggestion) -> Unit = {},
    onDismissProactive: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors

    SoftAmbientShell(
        modifier = modifier.fillMaxSize(),
        showBottomWave = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HomeBrandHeader(
                onProfileClick = onOpenPersonalSpace,
                modifier = Modifier.widthIn(max = 600.dp),
            )

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
            ) {
                val sculptureSize = (maxHeight * 0.40f).coerceIn(160.dp, 250.dp)

                val effectiveSculptureState = if (sculptureState == SculptureState.IDLE && queryInput.isNotBlank()) {
                    SculptureState.LISTENING
                } else {
                    sculptureState
                }
                val radiusLabel = String.format(java.util.Locale.US, "%.1f km", contextSnapshot.maxDistanceKm)

                data class ContextualAction(
                    val label: String,
                    val prompt: String,
                    val icon: ImageVector,
                    val tint: Color,
                    val testTag: String,
                )

                val quickActions = androidx.compose.runtime.remember(
                    contextSnapshot.timeOfDayLabel,
                    radiusLabel,
                    colors.isDark,
                ) {
                    when (contextSnapshot.timeOfDayLabel) {
                        "Morning" -> listOf(
                            ContextualAction(
                                label = "Quiet morning café nearby",
                                prompt = "A good quiet café for focused morning work within $radiusLabel, with ongoing offers?",
                                icon = Icons.Outlined.LocalCafe,
                                tint = if (colors.isDark) Color(0xFFE5DEFF) else Color(0xFFEA7A36),
                                testTag = "quick_action_cafe",
                            ),
                            ContextualAction(
                                label = "Best local deals today",
                                prompt = "Compare the best shopping deals nearby today",
                                icon = Icons.Outlined.ShoppingBag,
                                tint = if (colors.isDark) Color(0xFFE5DEFF) else colors.aiPurple,
                                testTag = "quick_action_deals",
                            ),
                            ContextualAction(
                                label = "Plan my morning route",
                                prompt = "Plan a calm morning café and boutique hop within $radiusLabel",
                                icon = Icons.Outlined.LocationOn,
                                tint = if (colors.isDark) Color(0xFFE5DEFF) else colors.aiPurple,
                                testTag = "quick_action_trip",
                            ),
                            ContextualAction(
                                label = "What’s open nearby",
                                prompt = "What’s happening around me this morning?",
                                icon = Icons.Outlined.CalendarToday,
                                tint = if (colors.isDark) Color(0xFFF5D576) else colors.primaryBlue,
                                testTag = "quick_action_events",
                            ),
                        )
                        "Afternoon" -> listOf(
                            ContextualAction(
                                label = "Focus café with Wi-Fi",
                                prompt = "A good quiet café for afternoon work within $radiusLabel, with ongoing offers?",
                                icon = Icons.Outlined.LocalCafe,
                                tint = if (colors.isDark) Color(0xFFE5DEFF) else Color(0xFFEA7A36),
                                testTag = "quick_action_cafe",
                            ),
                            ContextualAction(
                                label = "Compare shopping offers",
                                prompt = "Compare the best shopping deals nearby today",
                                icon = Icons.Outlined.ShoppingBag,
                                tint = if (colors.isDark) Color(0xFFE5DEFF) else colors.aiPurple,
                                testTag = "quick_action_deals",
                            ),
                            ContextualAction(
                                label = "Plan an afternoon walk",
                                prompt = "Plan an afternoon shopping trip to independent boutiques within $radiusLabel",
                                icon = Icons.Outlined.LocationOn,
                                tint = if (colors.isDark) Color(0xFFE5DEFF) else colors.aiPurple,
                                testTag = "quick_action_trip",
                            ),
                            ContextualAction(
                                label = "Happening this afternoon",
                                prompt = "What’s happening around me today?",
                                icon = Icons.Outlined.CalendarToday,
                                tint = if (colors.isDark) Color(0xFFF5D576) else colors.primaryBlue,
                                testTag = "quick_action_events",
                            ),
                        )
                        else -> listOf(
                            ContextualAction(
                                label = "Calm evening café spots",
                                prompt = "Find a calm café or unwind spot within $radiusLabel, with current offers",
                                icon = Icons.Outlined.LocalCafe,
                                tint = if (colors.isDark) Color(0xFFE5DEFF) else Color(0xFFEA7A36),
                                testTag = "quick_action_cafe",
                            ),
                            ContextualAction(
                                label = "Top saved-value deals",
                                prompt = "Compare the best shopping deals nearby today",
                                icon = Icons.Outlined.ShoppingBag,
                                tint = if (colors.isDark) Color(0xFFE5DEFF) else colors.aiPurple,
                                testTag = "quick_action_deals",
                            ),
                            ContextualAction(
                                label = "Plan tomorrow’s loop",
                                prompt = "Plan a quiet café hop and boutique walk within $radiusLabel for tomorrow",
                                icon = Icons.Outlined.LocationOn,
                                tint = if (colors.isDark) Color(0xFFE5DEFF) else colors.aiPurple,
                                testTag = "quick_action_trip",
                            ),
                            ContextualAction(
                                label = "Evening local picks",
                                prompt = "What’s happening around me tonight?",
                                icon = Icons.Outlined.CalendarToday,
                                tint = if (colors.isDark) Color(0xFFF5D576) else colors.primaryBlue,
                                testTag = "quick_action_events",
                            ),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    OrganicAiSculpture(
                        state = effectiveSculptureState,
                        reducedMotion = reducedMotion,
                        modifier = Modifier.size(sculptureSize),
                        contentDesc = stringResource(R.string.cd_ai_sculpture),
                        onTap = {},
                    )

                    // Subtle live status pill reflecting the real AI Brain state
                    val stateDotColor = when (effectiveSculptureState) {
                        SculptureState.COMPLETED -> colors.verifiedGreen
                        SculptureState.ERROR -> Color(0xFFDC2626)
                        SculptureState.EXECUTING, SculptureState.PLANNING -> colors.primaryBlue
                        else -> colors.aiPurple
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.glassPillBackground,
                        border = BorderStroke(0.8.dp, colors.cardBorder),
                        modifier = Modifier.testTag("home_sculpture_state"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(stateDotColor),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = effectiveSculptureState.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)) {
                                    append(stringResource(R.string.home_heading_prefix))
                                }
                                withStyle(SpanStyle(color = if (colors.isDark) Color.White else colors.aiPurple, fontWeight = FontWeight.Bold)) {
                                    append(stringResource(R.string.home_heading_brand))
                                }
                            },
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 31.sp, letterSpacing = (-0.8).sp),
                            textAlign = TextAlign.Center,
                        )
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (colors.isDark) Color(0xFFD6C8FF) else colors.aiPurple,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 22.dp, y = (-4).dp)
                                .size(20.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "${contextSnapshot.greeting} · ${stringResource(R.string.home_subtitle)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = "${contextSnapshot.neighbourhoodLabel} · within $radiusLabel",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Subtle quick-access chips for My AI Brain and Active Plan
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.softLavender,
                            border = BorderStroke(0.8.dp, colors.aiPurple.copy(alpha = 0.25f)),
                            modifier = Modifier.clickable(onClick = onOpenBrain),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.Psychology, null, tint = colors.aiPurple, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Brain · $memoryCount memories",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.aiPurple,
                                )
                            }
                        }
                        if (contextSnapshot.activePlanTitle != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.cardBackground,
                                border = BorderStroke(0.8.dp, colors.primaryBlue.copy(alpha = 0.3f)),
                                modifier = Modifier.clickable(onClick = onOpenActivePlan),
                            ) {
                                Text(
                                    text = "Resume plan",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.primaryBlue,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // 2x2 Context-Aware Intelligent Quick Actions
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        quickActions.take(2).forEach { action ->
                            QuickActionCard(
                                label = action.label,
                                icon = action.icon,
                                iconTint = action.tint,
                                onClick = { onQuickActionClick(action.prompt) },
                                testTag = action.testTag,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        quickActions.drop(2).forEach { action ->
                            QuickActionCard(
                                label = action.label,
                                icon = action.icon,
                                iconTint = action.tint,
                                onClick = { onQuickActionClick(action.prompt) },
                                testTag = action.testTag,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    if (proactiveSuggestions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        OrganicSectionHeader(
                            title = "Proactive suggestions",
                            trailingCaption = "On-open · Needs permission",
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        proactiveSuggestions.forEach { item ->
                            ProactiveSuggestionCard(
                                suggestion = item,
                                onRun = { onRunProactive(item) },
                                onDismiss = { onDismissProactive(item.id) },
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .padding(horizontal = 18.dp, vertical = 6.dp),
            ) {
                FloatingAiInput(
                    value = queryInput,
                    onValueChange = onQueryInputChange,
                    onSubmit = onSubmitQuery,
                    placeholder = stringResource(R.string.input_placeholder_home),
                    isThinking = isThinking,
                )
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors
    OrganicGlassCard(
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(22.dp),
        accentBorder = if (colors.isDark) colors.cardBorder else colors.cardAccentBorder,
        elevation = if (colors.isDark) 2.dp else 3.dp,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OrganicIconMedallion(
                icon = icon,
                tint = iconTint,
                backgroundColor = iconTint.copy(alpha = if (colors.isDark) 0.16f else 0.11f),
                containerSize = 38.dp,
                iconSize = 20.dp,
                cornerRadius = 13.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.8.sp,
                    lineHeight = 16.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun ProactiveSuggestionCard(
    suggestion: ProactiveSuggestion,
    onRun: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = HagglerTheme.colors
    val basisColor = if (suggestion.isConfirmedBasis) colors.verifiedGreen else colors.aiPurple
    OrganicGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("proactive_card_${suggestion.id}"),
        shape = RoundedCornerShape(22.dp),
        tinted = !suggestion.isConfirmedBasis,
        accentBorder = if (suggestion.isConfirmedBasis) colors.primaryBlue.copy(alpha = 0.28f) else colors.cardBorder,
        elevation = if (colors.isDark) 2.dp else 2.dp,
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = basisColor.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = suggestion.basisLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = basisColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dismiss_${suggestion.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Dismiss suggestion",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = suggestion.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = suggestion.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = onRun,
                    modifier = Modifier.testTag("act_${suggestion.id}"),
                ) {
                    Text(
                        text = suggestion.actionLabel,
                        color = colors.primaryBlue,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }
    }
}
