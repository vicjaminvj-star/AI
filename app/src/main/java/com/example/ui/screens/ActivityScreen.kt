package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.brain.models.ApprovalRequest
import com.example.brain.models.AuthorizedReminder
import com.example.brain.models.BrainLifecycleStage
import com.example.brain.models.ExecutionState
import com.example.brain.models.ModelGatewayMetrics
import com.example.data.local.ActivityLogEntity
import com.example.haggler.MarketplaceAuditEvent
import com.example.haggler.MarketplaceNorthStarMetrics
import com.example.haggler.VerifiedReview
import com.example.ui.components.AdminMarketplaceOverview
import com.example.ui.components.OrganicGlassCard
import com.example.ui.components.OrganicSectionHeader
import com.example.ui.theme.HagglerTheme

/**
 * Screen 5 — Transparent Intelligence Activity Centre showing running operations,
 * pending approval gates, gateway usage metrics, and verified audit history.
 */
@Composable
fun ActivityScreen(
    isRunning: Boolean,
    lifecycleStage: BrainLifecycleStage,
    metrics: ModelGatewayMetrics,
    pendingApprovals: List<ApprovalRequest>,
    authorizedReminders: List<AuthorizedReminder> = emptyList(),
    logs: List<ActivityLogEntity>,
    onCancelRunning: () -> Unit,
    onApproveAction: (ApprovalRequest) -> Unit,
    onRejectAction: (ApprovalRequest) -> Unit,
    onRemoveReminder: (String) -> Unit = {},
    onClearLogs: () -> Unit,
    marketplaceMetrics: MarketplaceNorthStarMetrics? = null,
    marketplaceAuditEvents: List<MarketplaceAuditEvent> = emptyList(),
    verifiedReviews: List<VerifiedReview> = emptyList(),
    onFlagReview: (String) -> Unit = {},
    onOpenBrain: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Mission Control",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Active workflows, approvals, reminders & audit evidence",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (logs.isNotEmpty()) {
                    IconButton(onClick = onClearLogs) {
                        Icon(Icons.Outlined.DeleteOutline, "Clear activity log", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (marketplaceMetrics != null) {
                AdminMarketplaceOverview(
                    metrics = marketplaceMetrics,
                    auditEvents = marketplaceAuditEvents,
                    reviews = verifiedReviews,
                    onFlagReview = onFlagReview,
                    onOpenBrain = onOpenBrain,
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Active operation status card
            if (isRunning) {
                OrganicGlassCard(
                    shape = RoundedCornerShape(22.dp),
                    tinted = true,
                    accentBorder = colors.aiPurple.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Running workflow", style = MaterialTheme.typography.labelLarge, color = colors.aiPurple)
                            Text("Stage: ${lifecycleStage.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                        OutlinedButton(onClick = onCancelRunning, shape = RoundedCornerShape(50)) {
                            Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stop")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Gateway usage metrics card
            OrganicGlassCard(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MetricItem("Calls", "${metrics.totalRequests}")
                    MetricItem("Cached", "${metrics.cacheHits}")
                    MetricItem("Failovers", "${metrics.fallbackCount}")
                    MetricItem("Latency", if (metrics.lastLatencyMs > 0L) "${metrics.lastLatencyMs}ms" else "—")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Pending Approval Gates
            if (pendingApprovals.isNotEmpty()) {
                Text("Awaiting Your Approval", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.aiPurple)
                Spacer(modifier = Modifier.height(8.dp))
                pendingApprovals.forEach { req ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.softLavender.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, colors.aiPurple.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Shield, null, tint = colors.aiPurple, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(req.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(req.payloadValue, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { onRejectAction(req) }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f)) {
                                    Text("Decline")
                                }
                                Button(
                                    onClick = { onApproveAction(req) },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue, contentColor = MaterialTheme.colorScheme.onPrimary),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Approve")
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (authorizedReminders.isNotEmpty()) {
                Text(
                    text = "Authorised Reminders (Internal Preview)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(8.dp))
                authorizedReminders.forEach { reminder ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.cardBackground,
                        border = BorderStroke(1.dp, colors.verifiedGreen.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsNone,
                                contentDescription = null,
                                tint = colors.verifiedGreen,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(reminder.text, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                                Text(
                                    text = "Approved · Local workspace note only",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.verifiedGreen,
                                )
                            }
                            IconButton(onClick = { onRemoveReminder(reminder.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, "Remove reminder", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            OrganicSectionHeader(title = "Execution Audit Trail")
            Spacer(modifier = Modifier.height(8.dp))

            if (logs.isEmpty()) {
                OrganicGlassCard(
                    shape = RoundedCornerShape(22.dp),
                    tinted = true,
                    elevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No activity recorded yet. Submit a query in Home or Workspace to inspect agent routing and verification logs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            } else {
                logs.forEach { log ->
                    val state = runCatching { ExecutionState.valueOf(log.stateName) }.getOrDefault(ExecutionState.COMPLETED)
                    val badgeColor = when (state) {
                        ExecutionState.VERIFIED, ExecutionState.COMPLETED -> colors.verifiedGreen
                        ExecutionState.AWAITING_APPROVAL -> colors.aiPurple
                        ExecutionState.FAILED, ExecutionState.CANCELLED -> Color(0xFFDC2626)
                        else -> colors.primaryBlue
                    }
                    OrganicGlassCard(
                        shape = RoundedCornerShape(20.dp),
                        elevation = if (colors.isDark) 1.dp else 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(badgeColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = when (state) {
                                        ExecutionState.FAILED, ExecutionState.CANCELLED -> Icons.Outlined.ErrorOutline
                                        ExecutionState.AWAITING_APPROVAL -> Icons.Outlined.Shield
                                        else -> Icons.Outlined.CheckCircle
                                    },
                                    contentDescription = state.label,
                                    tint = badgeColor,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(log.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                                    Text(state.label, style = MaterialTheme.typography.labelSmall, color = badgeColor)
                                }
                                Text(log.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${log.agentName}${log.modelUsed?.let { " · $it" } ?: ""} · ${log.durationMs}ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                )
                                log.evidence?.let { ev ->
                                    Text(
                                        text = "Evidence: $ev",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.verifiedGreen,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MetricItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
