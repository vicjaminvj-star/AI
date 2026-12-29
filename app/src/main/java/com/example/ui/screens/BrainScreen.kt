package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.brain.blueprint.BrainBlueprintRegistry
import com.example.brain.blueprint.ModuleStatus
import com.example.brain.models.ContextSnapshot
import com.example.brain.models.MemoryRecord
import com.example.brain.models.MemoryType
import com.example.brain.models.ModelGatewayMetrics
import com.example.brain.models.SensitivityLevel
import com.example.brain.registry.AgentRegistry
import com.example.brain.registry.ToolRegistry
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import com.example.ui.components.MemoryKnowledgeGraph
import com.example.ui.theme.HagglerTheme
import java.util.Locale

/**
 * Screen 6 — My AI Brain: inspect, toggle, add, and delete persistent memory records,
 * review all 11 specialised agents & 8 scoped tools, monitor the model-independent
 * gateway, and manage privacy & personalisation controls.
 */
@Composable
fun BrainScreen(
    memories: List<MemoryRecord>,
    preferences: UserPreferences,
    metrics: ModelGatewayMetrics,
    contextSnapshot: ContextSnapshot? = null,
    onBack: () -> Unit,
    onAddMemory: (String, String, MemoryType, SensitivityLevel) -> Unit,
    onConfirmMemory: (MemoryRecord) -> Unit = {},
    onToggleMemory: (String, Boolean) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onClearCache: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onMaxDistanceChange: (Float) -> Unit,
    onQuietWorkChange: (Boolean) -> Unit,
    onPrioritiseRewardsChange: (Boolean) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onProactiveSuggestionsChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val colors = HagglerTheme.colors
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Memory", "Graph", "Blueprint", "Controls")
    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = colors.aiPurple, modifier = Modifier.size(19.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("My Brain", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            IconButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Outlined.Add, "Add memory", tint = colors.primaryBlue)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { i, label ->
                    SegmentedButton(
                        selected = tab == i,
                        onClick = { tab = i },
                        shape = SegmentedButtonDefaults.itemShape(i, tabs.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = colors.softLavender,
                            activeContentColor = colors.aiPurple,
                        ),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (tab) {
                0 -> {
                    if (contextSnapshot != null) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.cardBackground,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Current Context Snapshot (${contextSnapshot.timeOfDayLabel})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Confirmed facts",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.verifiedGreen,
                                )
                                Text(
                                    text = contextSnapshot.confirmedFacts.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Inferred hints (never treated as confirmed)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.aiPurple,
                                )
                                Text(
                                    text = contextSnapshot.inferredHints.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.softLavender.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Memory, null, tint = colors.aiPurple, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Only enabled memories are retrieved when relevant. Toggle, confirm, or delete any entry anytime.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (memories.isEmpty()) {
                        Text(
                            text = "No stored memories yet. Tap + to add a preference or goal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        memories.forEach { m ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.cardBackground,
                                border = BorderStroke(1.dp, colors.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Surface(shape = RoundedCornerShape(50), color = colors.softLavender) {
                                            Text(
                                                text = "${m.type.label} · ${m.sensitivity.label}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.aiPurple,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Switch(
                                                checked = m.isEnabled,
                                                onCheckedChange = { onToggleMemory(m.id, it) },
                                                colors = SwitchDefaults.colors(checkedTrackColor = colors.aiPurple, checkedThumbColor = Color.White),
                                            )
                                            IconButton(onClick = { onDeleteMemory(m.id) }) {
                                                Icon(Icons.Outlined.DeleteOutline, "Delete memory", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                    Text(m.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(m.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (m.isConfirmed) {
                                                Icon(Icons.Outlined.CheckCircle, null, tint = colors.verifiedGreen, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Confirmed", style = MaterialTheme.typography.labelSmall, color = colors.verifiedGreen)
                                            } else {
                                                Text("Unconfirmed", style = MaterialTheme.typography.labelSmall, color = colors.aiPurple)
                                            }
                                        }
                                        if (!m.isConfirmed) {
                                            TextButton(onClick = { onConfirmMemory(m) }) {
                                                Text("Confirm", color = colors.primaryBlue, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                    Text(
                                        text = "Source: ${m.source} · Confidence ${(m.confidence * 100).toInt()}% · ${m.retentionPolicy}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    MemoryKnowledgeGraph(
                        memories = memories,
                        activePlanTitle = contextSnapshot?.activePlanTitle,
                        onConfirmMemory = onConfirmMemory,
                        onToggleMemory = onToggleMemory,
                        onDeleteMemory = onDeleteMemory,
                    )
                }
                2 -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.softLavender.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Principle: Own the intelligence architecture — memory, context, policies, and workflows stay independent of any single language model.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("5-Layer Core Architecture", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Spacer(modifier = Modifier.height(6.dp))
                    BrainBlueprintRegistry.layers.forEach { layer ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.cardBackground,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(10.dp), color = colors.softLavender) {
                                    Text(
                                        text = layer.number,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.aiPurple,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(layer.title, style = MaterialTheme.typography.labelLarge)
                                    Text(layer.responsibility, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("AI Brain v1.0 Modules (BRAIN-01 to 15)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Spacer(modifier = Modifier.height(6.dp))
                    BrainBlueprintRegistry.modules.forEach { mod ->
                        val statusColor = when (mod.status) {
                            ModuleStatus.IMPLEMENTED -> colors.verifiedGreen
                            ModuleStatus.LOCAL_DEMO -> colors.primaryBlue
                            ModuleStatus.PARTIAL -> colors.aiPurple
                            ModuleStatus.PLANNED -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.cardBackground,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text("${mod.id} · ${mod.name}", style = MaterialTheme.typography.labelLarge)
                                    Text("${mod.priority} · ${mod.note}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(shape = RoundedCornerShape(50), color = statusColor.copy(alpha = 0.14f)) {
                                    Text(
                                        text = mod.status.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Development Roadmap (M1–M8)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Spacer(modifier = Modifier.height(6.dp))
                    BrainBlueprintRegistry.milestones.forEach { ms ->
                        val msColor = when (ms.status) {
                            ModuleStatus.IMPLEMENTED -> colors.verifiedGreen
                            ModuleStatus.PARTIAL -> colors.aiPurple
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("${ms.code} · ${ms.title}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                            Text(ms.status.label, style = MaterialTheme.typography.labelSmall, color = msColor)
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Model-Independent AI Gateway", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.cardBackground,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Active: ${metrics.activeProvider}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = colors.aiPurple)
                            Text("Routing: ${metrics.primaryModel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (metrics.lastLatencyMs > 0L) {
                                Text("Last response latency: ${metrics.lastLatencyMs} ms · Calls: ${metrics.totalRequests} · Failovers: ${metrics.fallbackCount}", style = MaterialTheme.typography.labelSmall, color = colors.verifiedGreen)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            metrics.configuredProviders.forEach { prov ->
                                Text("• $prov", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                            TextButton(onClick = onClearCache) {
                                Text("Clear response cache (${metrics.cacheHits} hits)", color = colors.primaryBlue)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("11 Specialised Agents", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Spacer(modifier = Modifier.height(6.dp))
                    AgentRegistry.allSpecs.forEach { agent ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.cardBackground,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(agent.id.displayName, style = MaterialTheme.typography.labelLarge, color = colors.aiPurple)
                                    Text("Max ${agent.maxSteps} steps", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(agent.responsibility, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("8 Scoped Tools & Approval Gates", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Spacer(modifier = Modifier.height(6.dp))
                    ToolRegistry.allTools.forEach { tool ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.cardBackground,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(tool.name, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        text = if (tool.requiresApproval) "Approval Gate" else "Read-only",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (tool.requiresApproval) colors.aiPurple else colors.verifiedGreen,
                                    )
                                }
                                Text(tool.capability, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Permission: ${tool.requiredPermission} · Limit ${tool.executionLimitPerSession}/session", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                            }
                        }
                    }
                }
                3 -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.softLavender.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Outlined.Shield, null, tint = colors.aiPurple, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Live Gemini AI runs via Firebase AI Logic with App Check. The AI cannot bypass permissions or run unapproved state-changing tools.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Appearance", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = preferences.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                            ) { Text(mode.label) }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Discovery Radius", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                        Text(String.format(Locale.US, "%.1f km", preferences.maxDistanceKm), color = colors.primaryBlue, style = MaterialTheme.typography.labelLarge)
                    }
                    Slider(
                        value = preferences.maxDistanceKm,
                        onValueChange = onMaxDistanceChange,
                        valueRange = 0.8f..5.0f,
                        colors = SliderDefaults.colors(thumbColor = colors.primaryBlue, activeTrackColor = colors.primaryBlue),
                    )
                    ControlSwitch("Proactive suggestions", "Surface timely on-open cards requiring permission", preferences.proactiveSuggestionsEnabled, onProactiveSuggestionsChange)
                    ControlSwitch("Quiet workspaces first", "Rank focus-friendly venues higher", preferences.preferQuietWorkspaces, onQuietWorkChange)
                    ControlSwitch("Prioritise offers & rewards", "Highlight HC rewards and verified visits", preferences.prioritiseRewards, onPrioritiseRewardsChange)
                    ControlSwitch("Reduce motion", "Use calm static sculpture rendering", preferences.reducedMotion, onReducedMotionChange)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var selectedType by remember { mutableStateOf(MemoryType.PREFERENCE) }
        var selectedSensitivity by remember { mutableStateOf(SensitivityLevel.MEDIUM) }
        val selectableTypes = listOf(MemoryType.PREFERENCE, MemoryType.GOAL, MemoryType.PROJECT, MemoryType.DECISION, MemoryType.SEMANTIC)
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Personal Memory") },
            text = {
                Column {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Preference, goal, or note") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Memory Type", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        selectableTypes.forEach { t ->
                            FilterChip(
                                selected = selectedType == t,
                                onClick = { selectedType = t },
                                label = { Text(t.label, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Sensitivity", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SensitivityLevel.entries.forEach { s ->
                            FilterChip(
                                selected = selectedSensitivity == s,
                                onClick = { selectedSensitivity = s },
                                label = { Text(s.label, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (title.isNotBlank() && content.isNotBlank()) {
                            onAddMemory(title.trim(), content.trim(), selectedType, selectedSensitivity)
                            showAddDialog = false
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ControlSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = HagglerTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.aiPurple),
        )
    }
}
