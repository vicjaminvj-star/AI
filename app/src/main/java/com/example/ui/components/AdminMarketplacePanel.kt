package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.haggler.HagglerBrainEngineId
import com.example.haggler.MarketplaceAuditEvent
import com.example.haggler.MarketplaceNorthStarMetrics
import com.example.haggler.VerifiedReview
import com.example.ui.theme.HagglerTheme

/**
 * Embedded Admin Oversight & Haggler Brain summary panel inside the existing Mission Control/Admin tab.
 * Highlights the north-star metric (Verified Deal Redemptions), 8 Haggler Brain engines,
 * verified review moderation, marketplace audit events, and Haggler Coins inactive gate.
 */
@Composable
fun AdminMarketplaceOverview(
    metrics: MarketplaceNorthStarMetrics,
    auditEvents: List<MarketplaceAuditEvent>,
    reviews: List<VerifiedReview>,
    onFlagReview: (String) -> Unit,
    onOpenBrain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // North-star KPI Card
        OrganicGlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = colors.verifiedGreen,
            tinted = true,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                OrganicSectionHeader(
                    title = "North-star marketplace metric",
                    trailingCaption = "Demo pilot",
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column {
                        Text(
                            text = "${metrics.verifiedDealRedemptions}",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.verifiedGreen,
                        )
                        Text(
                            text = "Verified deal redemptions",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Confirmed value",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "₹${metrics.confirmedPurchaseValueInr}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.rewardsGold,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MiniMetric("Response", "${metrics.merchantResponseRatePct}%", Modifier.weight(1f))
                    MiniMetric("Accepted", "${metrics.requestToAcceptanceRatePct}%", Modifier.weight(1f))
                    MiniMetric("Redeemed", "${metrics.acceptanceToRedemptionRatePct}%", Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.rewardsGoldBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Shield, null, tint = colors.rewardsGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Haggler Coins remain inactive until separately approved. No live billing or cloud deployment.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // 8 Haggler Brain Engines
        OrganicGlassCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = onOpenBrain,
            accentBorder = colors.aiPurple,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Psychology, null, tint = colors.aiPurple, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        OrganicSectionHeader(
                            title = "Haggler Brain engines",
                            trailingCaption = "Tap to inspect",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                HagglerBrainEngineId.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { engine ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.glassPillBackground,
                                border = BorderStroke(0.8.dp, glassBorderBrush(colors)),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = engine.title,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = engine.phaseTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.rewardsGold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Verified Reviews Moderation (HAG-07)
        if (reviews.isNotEmpty()) {
            OrganicGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OrganicSectionHeader(
                        title = "Verified review moderation",
                        trailingCaption = "${reviews.size} reviews",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    reviews.take(4).forEach { rev ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${rev.merchantName} · ${rev.rating}★ (${if (rev.isVerifiedPurchase) "Verified purchase" else "Verified redemption"})",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                )
                                Text(
                                    text = rev.comment,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                )
                            }
                            IconButton(onClick = { onFlagReview(rev.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Flag,
                                    contentDescription = "Flag review",
                                    tint = if (rev.isFlagged) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Immutable Marketplace Audit Trail
        OrganicGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                OrganicSectionHeader(
                    title = "Marketplace audit trail",
                    trailingCaption = "${auditEvents.size} events",
                )
                Spacer(modifier = Modifier.height(8.dp))
                auditEvents.take(6).forEach { ev ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${ev.actorRole.label} · ${ev.action}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = ev.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.glassPillBackground,
        border = BorderStroke(0.8.dp, colors.cardBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
