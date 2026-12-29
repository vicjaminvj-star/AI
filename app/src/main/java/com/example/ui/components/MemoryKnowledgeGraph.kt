package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.brain.models.MemoryRecord
import com.example.brain.models.MemoryType
import com.example.ui.theme.HagglerTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class GraphNode(
    val id: String,
    val label: String,
    val normX: Float,
    val normY: Float,
    val importance: Float, // 0..1
    val isHub: Boolean = false,
    val isConfirmed: Boolean = true,
    val memory: MemoryRecord? = null,
    val clusterName: String = "Core Brain",
)

private data class GraphEdge(
    val from: GraphNode,
    val to: GraphNode,
    val dashed: Boolean = false,
)

/**
 * Interactive, zero-lag Memory Knowledge Graph inspired by the white-theme Mind Space graph reference.
 * Computes deterministic cluster coordinates once per memory change (no physics loop or frame churn).
 */
@Composable
fun MemoryKnowledgeGraph(
    memories: List<MemoryRecord>,
    activePlanTitle: String?,
    onConfirmMemory: (MemoryRecord) -> Unit,
    onToggleMemory: (String, Boolean) -> Unit,
    onDeleteMemory: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors
    var highlightUnconfirmedOnly by remember { mutableStateOf(false) }

    val nodes = remember(memories, activePlanTitle) {
        val list = mutableListOf<GraphNode>()
        val hub = GraphNode(
            id = "hub_brain",
            label = "AI Brain",
            normX = 0.50f,
            normY = 0.50f,
            importance = 1.0f,
            isHub = true,
            isConfirmed = true,
            clusterName = "Central Orchestrator",
        )
        list += hub

        // Place memory nodes around harmonious radial positions grouped by cluster
        val count = memories.size.coerceAtLeast(1)
        memories.forEachIndexed { idx, mem ->
            val angleOffset = when (mem.type) {
                MemoryType.PREFERENCE -> -0.6f
                MemoryType.GOAL -> 1.1f
                MemoryType.PROJECT -> 2.4f
                else -> -2.0f
            }
            val angle = angleOffset + (idx * (2.0 * PI / count))
            val radius = when {
                !mem.isEnabled -> 0.37f
                mem.isConfirmed -> 0.28f + (idx % 2) * 0.06f
                else -> 0.34f
            }
            val x = (0.50f + cos(angle).toFloat() * radius).coerceIn(0.14f, 0.86f)
            val y = (0.50f + sin(angle).toFloat() * radius * 0.92f).coerceIn(0.16f, 0.84f)
            list += GraphNode(
                id = mem.id,
                label = mem.title,
                normX = x,
                normY = y,
                importance = mem.confidence.coerceIn(0.45f, 1.0f),
                isConfirmed = mem.isConfirmed,
                memory = mem,
                clusterName = mem.type.label,
            )
        }

        if (activePlanTitle != null) {
            list += GraphNode(
                id = "active_plan_node",
                label = activePlanTitle,
                normX = 0.78f,
                normY = 0.78f,
                importance = 0.82f,
                isConfirmed = true,
                clusterName = "Active Plan",
            )
        }
        list
    }

    val edges = remember(nodes) {
        val hub = nodes.firstOrNull { it.isHub } ?: return@remember emptyList()
        buildList {
            nodes.filter { !it.isHub }.forEach { node ->
                add(GraphEdge(from = hub, to = node, dashed = !node.isConfirmed))
            }
            // Connect sibling memories of the same type for concept clustering
            val byType = nodes.filter { it.memory != null }.groupBy { it.memory!!.type }
            byType.values.forEach { group ->
                for (i in 0 until group.size - 1) {
                    add(GraphEdge(from = group[i], to = group[i + 1], dashed = true))
                }
            }
        }
    }

    var selectedNodeId by remember(memories) {
        mutableStateOf(nodes.firstOrNull { it.memory != null }?.id ?: "hub_brain")
    }
    val selectedNode = nodes.find { it.id == selectedNodeId } ?: nodes.firstOrNull()
    val unconfirmedCount = memories.count { !it.isConfirmed }

    Column(modifier = modifier.fillMaxWidth()) {
        // Header summary & cleanup toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Hub, null, tint = colors.aiPurple, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${nodes.size} nodes · ${edges.size} links",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            TextButton(
                onClick = { highlightUnconfirmedOnly = !highlightUnconfirmedOnly },
                colors = ButtonDefaults.textButtonColors(
                    contentColor = if (highlightUnconfirmedOnly) colors.aiPurple else colors.primaryBlue,
                ),
            ) {
                Text(
                    text = if (highlightUnconfirmedOnly) "Show all" else "Scan unconfirmed ($unconfirmedCount)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Interactive Graph Canvas
        val density = LocalDensity.current
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (colors.isDark) Color(0xFF1B1638) else Color(0xFFFAF9FE),
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(264.dp)
                .testTag("memory_knowledge_graph"),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val widthPx = with(density) { maxWidth.toPx() }
                val heightPx = with(density) { maxHeight.toPx() }
                val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(nodes, widthPx, heightPx) {
                            detectTapGestures { tapOffset ->
                                val hitRadius = 46f
                                val hit = nodes
                                    .minByOrNull { n ->
                                        hypot(n.normX * widthPx - tapOffset.x, n.normY * heightPx - tapOffset.y)
                                    }
                                if (hit != null &&
                                    hypot(hit.normX * widthPx - tapOffset.x, hit.normY * heightPx - tapOffset.y) <= hitRadius * 2f
                                ) {
                                    selectedNodeId = hit.id
                                }
                            }
                        },
                ) {
                    val w = size.width
                    val h = size.height

                    // Soft cluster halo backdrops (Attachment #1 style)
                    drawCircle(
                        color = colors.aiPurple.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                        radius = w * 0.24f,
                        center = Offset(w * 0.34f, h * 0.42f),
                    )
                    drawCircle(
                        color = colors.primaryBlue.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                        radius = w * 0.22f,
                        center = Offset(w * 0.68f, h * 0.54f),
                    )
                    drawCircle(
                        color = colors.verifiedGreen.copy(alpha = if (colors.isDark) 0.10f else 0.07f),
                        radius = w * 0.16f,
                        center = Offset(w * 0.50f, h * 0.72f),
                    )

                    // Connecting edges
                    edges.forEach { edge ->
                        val start = Offset(edge.from.normX * w, edge.from.normY * h)
                        val end = Offset(edge.to.normX * w, edge.to.normY * h)
                        val dimmed = highlightUnconfirmedOnly && edge.to.isConfirmed
                        drawLine(
                            color = (if (edge.to.isConfirmed) colors.primaryBlue else colors.aiPurple)
                                .copy(alpha = if (dimmed) 0.10f else 0.35f),
                            start = start,
                            end = end,
                            strokeWidth = 2.4f,
                            pathEffect = if (edge.dashed) dashEffect else null,
                        )
                    }

                    // Nodes
                    nodes.forEach { node ->
                        val center = Offset(node.normX * w, node.normY * h)
                        val isSelected = node.id == selectedNodeId
                        val isDisabled = node.memory?.isEnabled == false
                        val dimmed = highlightUnconfirmedOnly && !node.isHub && node.isConfirmed
                        val nodeColor = when {
                            node.isHub -> colors.primaryBlue
                            isDisabled -> Color.Gray
                            node.isConfirmed -> colors.verifiedGreen
                            else -> colors.aiPurple
                        }
                        val baseRadius = if (node.isHub) 28f else 14f + node.importance * 12f
                        if (isSelected) {
                            drawCircle(
                                color = nodeColor.copy(alpha = 0.22f),
                                radius = baseRadius + 12f,
                                center = center,
                            )
                        }
                        drawCircle(
                            color = nodeColor.copy(alpha = if (dimmed) 0.24f else 0.92f),
                            radius = baseRadius,
                            center = center,
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = if (dimmed) 0.3f else 0.92f),
                            radius = baseRadius * 0.38f,
                            center = center,
                        )
                    }
                }

                // Legend overlay inside bottom-left
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GraphLegendDot(color = colors.primaryBlue, label = "Brain")
                    GraphLegendDot(color = colors.verifiedGreen, label = "Confirmed")
                    GraphLegendDot(color = colors.aiPurple, label = "Unconfirmed")
                }

                Text(
                    text = "Tap any node to inspect",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Floating Node Inspector Card (Attachment #1 style)
        if (selectedNode != null) {
            val mem = selectedNode.memory
            val badgeColor = when {
                selectedNode.isHub -> colors.primaryBlue
                selectedNode.isConfirmed -> colors.verifiedGreen
                else -> colors.aiPurple
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.cardBackground,
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.32f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("graph_node_inspector"),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Psychology,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = selectedNode.label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(shape = RoundedCornerShape(50), color = badgeColor.copy(alpha = 0.14f)) {
                            Text(
                                text = selectedNode.clusterName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Importance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${(selectedNode.importance * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.rewardsGold,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { selectedNode.importance },
                        color = badgeColor,
                        trackColor = colors.cardBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                    )

                    if (mem != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(mem.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Source: ${mem.source} · ${mem.retentionPolicy}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = mem.isEnabled,
                                    onCheckedChange = { onToggleMemory(mem.id, it) },
                                    colors = SwitchDefaults.colors(checkedTrackColor = colors.aiPurple, checkedThumbColor = Color.White),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (mem.isEnabled) "Active" else "Paused",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!mem.isConfirmed) {
                                    TextButton(onClick = { onConfirmMemory(mem) }) {
                                        Icon(Icons.Outlined.CheckCircle, null, tint = colors.verifiedGreen, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Confirm", color = colors.verifiedGreen)
                                    }
                                }
                                IconButton(onClick = { onDeleteMemory(mem.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, "Delete memory", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (selectedNode.isHub) {
                                "Central orchestrator connecting ${memories.count { it.isEnabled }} active memories to live planning and discovery."
                            } else {
                                "Currently active draft plan linked to your neighbourhood context."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GraphLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
