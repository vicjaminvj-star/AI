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
import com.example.brain.models.AiSentiment
import com.example.brain.models.ContextSnapshot
import com.example.brain.models.ProactiveSuggestion
import com.example.brain.models.SculptureState
import com.example.data.model.NeighbourhoodPlace
import com.example.data.repository.CommunityEventItem
import com.example.data.repository.LiveDealItem
import com.example.ui.components.CommunityBulletinCard
import com.example.ui.components.FloatingAiInput
import com.example.ui.components.HomeBrandHeader
import com.example.ui.components.LiveDealsTickerCard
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
    activeToolName: String? = null,
    aiSentiment: AiSentiment = AiSentiment.CALM,
    liveDeals: List<LiveDealItem> = emptyList(),
    redeemedVouchers: Map<String, String> = emptyMap(),
    onRedeemDeal: (LiveDealItem) -> Unit = {},
    onUnclaimDeal: (LiveDealItem) -> Unit = {},
    onOpenPlaceDetail: (NeighbourhoodPlace) -> Unit = {},
    onCopyVoucherCode: (String) -> Unit = {},
    communityEvents: List<CommunityEventItem> = emptyList(),
    rsvpedEventIds: Set<String> = emptySet(),
    onToggleEventRsvp: (CommunityEventItem) -> Unit = {},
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

                val quickIconTint = MaterialTheme.colorScheme.onSurface
                val quickActions = androidx.compose.runtime.remember(
                    contextSnapshot.timeOfDayLabel,
                    radiusLabel,
                    quickIconTint,
                ) {
                    when (contextSnapshot.timeOfDayLabel) {
                        "Morning" -> listOf(
                            ContextualAction(
                                label = "Quiet café\nwithin $radiusLabel",
                                prompt = "Find a quiet café to work within $radiusLabel",
                                icon = Icons.Outlined.LocalCafe,
                                tint = quickIconTint,
                                testTag = "quick_action_cafe",
                            ),
                            ContextualAction(
                                label = "Morning deals\nnearby",
                                prompt = "Show the best morning shopping deals nearby",
                                icon = Icons.Outlined.ShoppingBag,
                                tint = quickIconTint,
                                testTag = "quick_action_deals",
                            ),
                            ContextualAction(
                                label = "Plan a calm\ncafé hop",
                                prompt = "Plan a calm morning café hop within $radiusLabel",
                                icon = Icons.Outlined.CalendarToday,
                                tint = quickIconTint,
                                testTag = "quick_action_trip",
                            ),
                            ContextualAction(
                                label = "Local events\ntoday",
                                prompt = "What local neighbourhood events are happening today?",
                                icon = Icons.Outlined.LocationOn,
                                tint = quickIconTint,
                                testTag = "quick_action_events",
                            ),
                        )
                        "Afternoon" -> listOf(
                            ContextualAction(
                                label = "Quiet workspace\nfor 2 hours",
                                prompt = "Find a quiet café workspace open now within $radiusLabel",
                                icon = Icons.Outlined.LocalCafe,
                                tint = quickIconTint,
                                testTag = "quick_action_cafe",
                            ),
                            ContextualAction(
                                label = "Afternoon deals\nnearby",
                                prompt = "Find afternoon discounts and happy-hour deals nearby",
                                icon = Icons.Outlined.ShoppingBag,
                                tint = quickIconTint,
                                testTag = "quick_action_deals",
                            ),
                            ContextualAction(
                                label = "Walking route\naround town",
                                prompt = "Plan a relaxed multi-stop walking route within $radiusLabel",
                                icon = Icons.Outlined.CalendarToday,
                                tint = quickIconTint,
                                testTag = "quick_action_trip",
                            ),
                            ContextualAction(
                                label = "Weekend pop-ups\n& markets",
                                prompt = "Find weekend pop-ups and farmers markets nearby",
                                icon = Icons.Outlined.LocationOn,
                                tint = quickIconTint,
                                testTag = "quick_action_events",
                            ),
                        )
                        else -> listOf(
                            ContextualAction(
                                label = "Cosy café\nopen late",
                                prompt = "Find a cosy café or bakery open this evening within $radiusLabel",
                                icon = Icons.Outlined.LocalCafe,
                                tint = quickIconTint,
                                testTag = "quick_action_cafe",
                            ),
                            ContextualAction(
                                label = "Evening offers\nnearby",
                                prompt = "Show evening shopping deals and happy-hour offers nearby",
                                icon = Icons.Outlined.ShoppingBag,
                                tint = quickIconTint,
                                testTag = "quick_action_deals",
                            ),
                            ContextualAction(
                                label = "Evening stroll\n& dessert",
                                prompt = "Plan a relaxed evening walking route with dessert within $radiusLabel",
                                icon = Icons.Outlined.CalendarToday,
                                tint = quickIconTint,
                                testTag = "quick_action_trip",
                            ),
                            ContextualAction(
                                label = "Neighbourhood\nmeetups",
                                prompt = "What local community meetups and events are coming up?",
                                icon = Icons.Outlined.LocationOn,
                                tint = quickIconTint,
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
                        activeToolName = activeToolName,
                        sentiment = aiSentiment,
                        onTap = {},
                    )

                    // Quiet live status hairline instead of a generic pill badge
                    val stateDotColor = when {
                        effectiveSculptureState == SculptureState.ERROR || aiSentiment == AiSentiment.CAUTION -> Color(0xFFB45309)
                        effectiveSculptureState == SculptureState.COMPLETED || aiSentiment == AiSentiment.POSITIVE -> colors.verifiedGreen
                        activeToolName == "build_plan" || effectiveSculptureState == SculptureState.EXECUTING || effectiveSculptureState == SculptureState.PLANNING -> colors.aiPurple
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    }
                    val statusText = if (activeToolName != null) {
                        "$activeToolName · ${aiSentiment.label}"
                    } else {
                        "${effectiveSculptureState.label} · ${aiSentiment.label}"
                    }
                    Row(
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .testTag("home_sculpture_state"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(stateDotColor),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = statusText.uppercase(java.util.Locale.US),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 1.0.sp,
                                fontSize = 10.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Normal)) {
                                append(stringResource(R.string.home_heading_prefix))
                            }
                            withStyle(SpanStyle(color = colors.aiPurple, fontWeight = FontWeight.Medium)) {
                                append(stringResource(R.string.home_heading_brand))
                            }
                        },
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 37.sp,
                            letterSpacing = (-0.9).sp,
                        ),
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    Text(
                        text = "${contextSnapshot.greeting} · ${stringResource(R.string.home_subtitle)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = "${contextSnapshot.neighbourhoodLabel.replace("(Demo)", "").trim()} · within $radiusLabel",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            letterSpacing = 0.25.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Restrained utility links for Brain Memory and Active Plan
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.cardBackground,
                            border = BorderStroke(0.8.dp, colors.cardBorder),
                            modifier = Modifier.clickable(onClick = onOpenBrain),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Outlined.Psychology,
                                    null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Memory · $memoryCount saved",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        if (contextSnapshot.activePlanTitle != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.cardBackground,
                                border = BorderStroke(0.8.dp, colors.cardAccentBorder),
                                modifier = Modifier.clickable(onClick = onOpenActivePlan),
                            ) {
                                Text(
                                    text = "Resume plan",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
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

                    if (liveDeals.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        LiveDealsTickerCard(
                            deals = liveDeals,
                            redeemedVouchers = redeemedVouchers,
                            reducedMotion = reducedMotion,
                            onRedeemDeal = onRedeemDeal,
                            onUnclaimDeal = onUnclaimDeal,
                            onOpenPlace = onOpenPlaceDetail,
                            onCopyCode = onCopyVoucherCode,
                            neighbourhoodLabel = contextSnapshot.neighbourhoodLabel,
                            maxDistanceKm = contextSnapshot.maxDistanceKm,
                        )
                    }

                    if (communityEvents.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        CommunityBulletinCard(
                            events = communityEvents,
                            neighbourhoodLabel = contextSnapshot.neighbourhoodLabel,
                            maxDistanceKm = contextSnapshot.maxDistanceKm,
                            rsvpedEventIds = rsvpedEventIds,
                            reducedMotion = reducedMotion,
                            onToggleRsvp = onToggleEventRsvp,
                            onOpenPlace = onOpenPlaceDetail,
                        )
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
        shape = RoundedCornerShape(18.dp),
        accentBorder = colors.cardBorder,
        elevation = 0.dp,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OrganicIconMedallion(
                icon = icon,
                tint = iconTint,
                backgroundColor = colors.iconCircle,
                containerSize = 36.dp,
                iconSize = 18.dp,
                cornerRadius = 11.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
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
