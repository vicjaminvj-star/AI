package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.brain.models.AiSentiment
import com.example.brain.models.ApprovalRequest
import com.example.brain.models.BrainLifecycleStage
import com.example.brain.models.BrainTurnResponse
import com.example.brain.models.ProvenanceItem
import com.example.brain.models.SculptureState
import com.example.data.model.NeighbourhoodPlace
import com.example.ui.components.AdaptiveBlockRenderer
import com.example.ui.components.ConciergeSubHeader
import com.example.ui.components.FloatingAiInput
import com.example.ui.components.OrganicAiSculpture
import com.example.ui.components.OrganicGlassCard
import com.example.ui.theme.HagglerTheme

@Composable
fun WorkspaceScreen(
    turn: BrainTurnResponse?,
    lifecycleStage: BrainLifecycleStage,
    sculptureState: SculptureState,
    isThinking: Boolean,
    reducedMotion: Boolean,
    savedPlaceIds: Set<String>,
    approvalsById: Map<String, ApprovalRequest>,
    inputText: String,
    onInputChange: (String) -> Unit,
    onSubmitQuery: () -> Unit,
    onCancelRunning: () -> Unit,
    onBack: () -> Unit,
    onPlaceClick: (NeighbourhoodPlace) -> Unit,
    onToggleSavePlace: (NeighbourhoodPlace) -> Unit,
    onOpenPlan: () -> Unit,
    onChipClick: (String) -> Unit,
    onApproveAction: (ApprovalRequest) -> Unit,
    onRejectAction: (ApprovalRequest) -> Unit,
    onRateResponse: (String, Int) -> Unit,
    onShowOnMap: () -> Unit,
    onOpenBrain: () -> Unit,
    onToggleDarkMode: () -> Unit,
    recentQueries: List<String> = emptyList(),
    activeToolName: String? = null,
    aiSentiment: AiSentiment = AiSentiment.CALM,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val colors = HagglerTheme.colors

    val transitionKey = when {
        isThinking && turn == null -> "thinking"
        turn == null -> "empty"
        else -> turn.id
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ConciergeSubHeader(
            onBackClick = onBack,
            onOpenMap = onShowOnMap,
            onOpenProfile = onOpenBrain,
            onToggleDarkMode = onToggleDarkMode,
            isDark = colors.isDark,
            modifier = Modifier.widthIn(max = 640.dp),
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            if (recentQueries.isNotEmpty() && turn != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = "Recent prompts",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    recentQueries.distinct().take(4).forEach { q ->
                        val active = q.equals(turn.userQuery, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) colors.softLavender else colors.glassPillBackground,
                            border = BorderStroke(
                                0.8.dp,
                                if (active) colors.aiPurple.copy(alpha = 0.35f) else colors.cardBorder,
                            ),
                            modifier = Modifier.clickable { onChipClick(q) },
                        ) {
                            Text(
                                text = q,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = if (active) colors.aiPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .widthIn(max = 170.dp)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            AnimatedContent(
                targetState = transitionKey,
                transitionSpec = {
                    val dur = if (reducedMotion) 80 else 240
                    (fadeIn(tween(dur)) + slideInVertically(tween(dur)) { it / 16 }) togetherWith
                        fadeOut(tween(if (reducedMotion) 60 else 150))
                },
                label = "workspaceContentTransition",
            ) { key ->
                when {
                    key == "thinking" -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            OrganicAiSculpture(
                                state = sculptureState,
                                reducedMotion = reducedMotion,
                                activeToolName = activeToolName,
                                sentiment = aiSentiment,
                                modifier = Modifier.size(164.dp),
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = lifecycleStage.label + "…",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.aiPurple,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = sculptureState.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            TextButton(onClick = onCancelRunning) {
                                Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Stop workflow")
                            }
                        }
                    }

                    key == "empty" || turn == null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            OrganicAiSculpture(
                                state = if (inputText.isNotBlank()) SculptureState.LISTENING else SculptureState.IDLE,
                                reducedMotion = reducedMotion,
                                activeToolName = activeToolName,
                                sentiment = aiSentiment,
                                modifier = Modifier.size(156.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Natural AI Workspace",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Ask naturally to get conversational answers, verified source references, and visual recommendation cards.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            val starters = listOf(
                                "Find a quiet café near me",
                                "Compare best shopping deals",
                                "Plan a 2-hour afternoon hop",
                            )
                            starters.forEachIndexed { idx, prompt ->
                                OrganicGlassCard(
                                    shape = RoundedCornerShape(18.dp),
                                    elevation = if (colors.isDark) 1.dp else 2.dp,
                                    onClick = { onChipClick(prompt) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 360.dp)
                                        .padding(bottom = 8.dp)
                                        .testTag("workspace_starter_$idx"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = prompt,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = colors.aiPurple,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (isThinking) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = colors.softLavender,
                                    border = BorderStroke(0.8.dp, colors.aiPurple.copy(alpha = 0.30f)),
                                    modifier = Modifier
                                        .padding(horizontal = 20.dp, vertical = 4.dp)
                                        .fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "${lifecycleStage.label}…",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.aiPurple,
                                        )
                                        TextButton(onClick = onCancelRunning) {
                                            Text("Stop", color = colors.aiPurple, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }

                            // User Query Bubble
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(
                                        topStart = 22.dp,
                                        topEnd = 22.dp,
                                        bottomStart = 22.dp,
                                        bottomEnd = 6.dp,
                                    ),
                                    color = colors.queryBubble,
                                    shadowElevation = if (colors.isDark) 2.dp else 1.dp,
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (colors.isDark) colors.cardBorder else colors.primaryBlue.copy(alpha = 0.14f),
                                    ),
                                    modifier = Modifier.widthIn(max = 295.dp),
                                ) {
                                    Text(
                                        text = turn.userQuery,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp),
                                        color = colors.queryBubbleText,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // AI Response header + conversational reply + metadata
                            var traceExpanded by remember(turn.id) { mutableStateOf(false) }
                            var selectedSource by remember(turn.id) { mutableStateOf<ProvenanceItem?>(null) }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(colors.aiPurple, colors.primaryBlue.copy(alpha = 0.85f)),
                                            ),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(19.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = turn.summary,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontSize = 15.sp,
                                            lineHeight = 22.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Visible Source References strip (tap any chip to inspect reliability)
                                    if (turn.provenance.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .horizontalScroll(rememberScrollState())
                                                .testTag("workspace_sources_strip"),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            turn.provenance.forEach { src ->
                                                val isSelected = selectedSource == src
                                                val isVerified = src.reliability.contains("Verified", ignoreCase = true) ||
                                                    src.reliability.contains("Live", ignoreCase = true)
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = if (isSelected) colors.softLavender else colors.glassPillBackground,
                                                    border = BorderStroke(
                                                        0.8.dp,
                                                        if (isSelected) colors.aiPurple.copy(alpha = 0.45f) else colors.cardBorder,
                                                    ),
                                                    modifier = Modifier.clickable {
                                                        selectedSource = if (isSelected) null else src
                                                    },
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isVerified) Icons.Outlined.Verified else Icons.Outlined.Description,
                                                            contentDescription = null,
                                                            tint = if (isVerified) colors.verifiedGreen else colors.aiPurple,
                                                            modifier = Modifier.size(12.dp),
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = src.label,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 10.5.sp,
                                                                fontWeight = FontWeight.Medium,
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        AnimatedVisibility(visible = selectedSource != null) {
                                            selectedSource?.let { src ->
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = colors.cardBackground,
                                                    border = BorderStroke(0.8.dp, colors.cardBorder),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(top = 6.dp)
                                                        .testTag("workspace_source_detail"),
                                                ) {
                                                    Column(modifier = Modifier.padding(10.dp)) {
                                                        Text(
                                                            text = "${src.sourceType} · ${src.label}",
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                        )
                                                        Text(
                                                            text = "Status: ${src.reliability}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colors.verifiedGreen,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }

                                    // Metadata pills: tap to inspect live Brain execution trace & provenance
                                    Row(
                                        modifier = Modifier
                                            .horizontalScroll(rememberScrollState())
                                            .clickable { traceExpanded = !traceExpanded }
                                            .testTag("workspace_trace_toggle"),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        MetaChip(label = turn.intent.category.label, isPurple = true)
                                        MetaChip(
                                            label = "${turn.modelLabel}${if (turn.usedFallbackModel) " (failover)" else ""}",
                                            isPurple = false,
                                        )
                                        MetaChip(
                                            label = "${turn.agentsInvoked.size} agents · ${if (traceExpanded) "Hide trace" else "Trace"}",
                                            isPurple = false,
                                        )
                                    }
                                    AnimatedVisibility(visible = traceExpanded) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = colors.softLavender.copy(alpha = if (colors.isDark) 0.45f else 0.72f),
                                            border = BorderStroke(0.8.dp, colors.aiPurple.copy(alpha = 0.25f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 8.dp)
                                                .testTag("workspace_trace_panel"),
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(
                                                    text = "Brain Execution Evidence",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = colors.aiPurple,
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "Agents: ${turn.agentsInvoked.joinToString(" · ") { it.displayName }}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = "Lifecycle: ${turn.lifecycleTrace.joinToString(" → ") { it.label }}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                if (turn.provenance.isNotEmpty()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = "Sources: ${turn.provenance.joinToString(" · ") { "${it.sourceType} (${it.reliability})" }}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.verifiedGreen,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Seamless transition into allowlisted visual Adaptive UI blocks
                            turn.blocks.forEach { block ->
                                AdaptiveBlockRenderer(
                                    block = block,
                                    savedPlaceIds = savedPlaceIds,
                                    approvalsById = approvalsById,
                                    onPlaceClick = onPlaceClick,
                                    onToggleSavePlace = onToggleSavePlace,
                                    onOpenPlan = onOpenPlan,
                                    onChipClick = onChipClick,
                                    onApproveAction = onApproveAction,
                                    onRejectAction = onRejectAction,
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                            }

                            // Explicit feedback controls feeding the Learning & Adaptation loop
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Psychology, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (turn.isLiveModel) "Live Gemini · Sample listings" else "Local policy gate",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onRateResponse(turn.id, 1) }) {
                                        Icon(
                                            imageVector = if (turn.userRating == 1) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                                            contentDescription = "Mark response helpful",
                                            tint = if (turn.userRating == 1) colors.verifiedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(onClick = { onRateResponse(turn.id, -1) }) {
                                        Icon(
                                            imageVector = if (turn.userRating == -1) Icons.Rounded.ThumbDown else Icons.Outlined.ThumbDown,
                                            contentDescription = "Mark response unhelpful",
                                            tint = if (turn.userRating == -1) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .padding(horizontal = 18.dp, vertical = 6.dp),
        ) {
            FloatingAiInput(
                value = inputText,
                onValueChange = onInputChange,
                onSubmit = onSubmitQuery,
                placeholder = "Ask a follow-up or give an instruction…",
                isThinking = isThinking,
                inputTestTag = "workspace_input",
                submitTestTag = "workspace_submit",
            )
        }
    }
}

@Composable
private fun MetaChip(label: String, isPurple: Boolean) {
    val colors = HagglerTheme.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isPurple) colors.softLavender else colors.iconCircle,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = if (isPurple) colors.aiPurple else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
