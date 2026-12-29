package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.brain.models.AdaptiveBlock
import com.example.brain.models.ApprovalRequest
import com.example.brain.models.ExecutionState
import com.example.data.model.NeighbourhoodPlace
import com.example.ui.theme.HagglerTheme

/**
 * Renders only allowlisted prebuilt UI components emitted by the Central AI Brain.
 */
@Composable
fun AdaptiveBlockRenderer(
    block: AdaptiveBlock,
    savedPlaceIds: Set<String>,
    approvalsById: Map<String, ApprovalRequest>,
    onPlaceClick: (NeighbourhoodPlace) -> Unit,
    onToggleSavePlace: (NeighbourhoodPlace) -> Unit,
    onOpenPlan: () -> Unit,
    onChipClick: (String) -> Unit,
    onApproveAction: (ApprovalRequest) -> Unit,
    onRejectAction: (ApprovalRequest) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (block) {
        is AdaptiveBlock.RecommendationCardsBlock -> {
            RecommendationCarouselBlock(
                places = block.places,
                rationaleByPlaceId = block.rationaleByPlaceId,
                savedPlaceIds = savedPlaceIds,
                onPlaceClick = onPlaceClick,
                onToggleSavePlace = onToggleSavePlace,
                modifier = modifier,
            )
        }
        is AdaptiveBlock.ComparisonTableBlock -> {
            ComparisonCardBlock(
                block = block,
                onPlaceClick = onPlaceClick,
                modifier = modifier.padding(horizontal = 20.dp),
            )
        }
        is AdaptiveBlock.PlanPreviewBlock -> {
            PlanPreviewCardBlock(
                block = block,
                onOpenPlan = onOpenPlan,
                modifier = modifier.padding(horizontal = 20.dp),
            )
        }
        is AdaptiveBlock.ResearchSummaryBlock -> {
            ResearchSummaryCardBlock(
                block = block,
                modifier = modifier.padding(horizontal = 20.dp),
            )
        }
        is AdaptiveBlock.ApprovalCardBlock -> {
            val liveReq = approvalsById[block.request.id] ?: block.request
            ApprovalActionCard(
                request = liveReq,
                onApprove = { onApproveAction(liveReq) },
                onReject = { onRejectAction(liveReq) },
                modifier = modifier.padding(horizontal = 20.dp),
            )
        }
        is AdaptiveBlock.TaskChecklistBlock -> {
            ChecklistCardBlock(
                block = block,
                modifier = modifier.padding(horizontal = 20.dp),
            )
        }
        is AdaptiveBlock.FollowUpChipsBlock -> {
            FollowUpChipsRow(
                chips = block.chips,
                onChipClick = onChipClick,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun RecommendationCarouselBlock(
    places: List<NeighbourhoodPlace>,
    rationaleByPlaceId: Map<String, String>,
    savedPlaceIds: Set<String>,
    onPlaceClick: (NeighbourhoodPlace) -> Unit,
    onToggleSavePlace: (NeighbourhoodPlace) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (places.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { places.size })
    val colors = HagglerTheme.colors

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val cardWidth = (maxWidth * 0.78f).coerceIn(260.dp, 320.dp)
            HorizontalPager(
                state = pagerState,
                pageSize = PageSize.Fixed(cardWidth),
                contentPadding = PaddingValues(horizontal = 20.dp),
                pageSpacing = 14.dp,
            ) { idx ->
                val place = places[idx]
                val isSaved = place.id in savedPlaceIds
                val isTopMatch = idx == 0
                val shape = RoundedCornerShape(24.dp)
                OrganicGlassCard(
                    shape = shape,
                    accentBorder = if (isTopMatch) colors.aiPurple.copy(alpha = 0.30f) else colors.cardBorder,
                    elevation = if (colors.isDark) 3.dp else 4.dp,
                    onClick = { onPlaceClick(place) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recommendation_card_${place.id}"),
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .padding(start = 6.dp, end = 6.dp, top = 6.dp)
                                .clip(RoundedCornerShape(18.dp)),
                        ) {
                            PlacePhoto(
                                resId = place.imageResId,
                                contentDescription = "${place.name} photo",
                                modifier = Modifier.fillMaxSize(),
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DistancePill(distanceLabel = place.distanceLabel)
                                if (isTopMatch) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = colors.aiPurple.copy(alpha = 0.90f),
                                    ) {
                                        Text(
                                            text = "Top match",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { onToggleSavePlace(place) },
                                modifier = Modifier.align(Alignment.TopEnd).padding(2.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.30f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = stringResource(if (isSaved) R.string.cd_unfavourite else R.string.cd_favourite),
                                        tint = if (isSaved) Color(0xFFFF6B8A) else Color.White,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Text(
                                text = place.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Star, null, tint = colors.rewardsGold, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${place.rating} (${place.reviewCount}) · ${place.category.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            rationaleByPlaceId[place.id]?.let { why ->
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = why,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.aiPurple,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OfferRewardPill(offer = place.offer)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(places.size) { index ->
                val active = pagerState.currentPage == index
                val color by animateColorAsState(
                    if (active) colors.aiPurple else MaterialTheme.colorScheme.outline,
                    label = "adaptivePagerDot",
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (active) 9.dp else 7.dp)
                        .clip(CircleShape)
                        .background(color),
                )
            }
        }
    }
}

@Composable
private fun ComparisonCardBlock(
    block: AdaptiveBlock.ComparisonTableBlock,
    onPlaceClick: (NeighbourhoodPlace) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors
    OrganicGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = if (colors.isDark) 2.dp else 3.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Option Comparison",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = block.summaryNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            block.places.forEachIndexed { idx, p ->
                val isBest = p.id == block.bestMatchId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isBest) colors.softLavender.copy(alpha = 0.65f) else Color.Transparent)
                        .clickable { onPlaceClick(p) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1.3f)) {
                        Text(
                            text = p.name + if (isBest) " ★" else "",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isBest) colors.aiPurple else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = p.noiseLevel.substringBefore(" ·"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = p.distanceLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(0.6f),
                    )
                    Text(
                        text = "${p.rating}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.rewardsGold,
                    )
                }
                if (idx < block.places.lastIndex) {
                    HorizontalDivider(thickness = 0.5.dp, color = colors.subtleDivider)
                }
            }
        }
    }
}

@Composable
private fun PlanPreviewCardBlock(
    block: AdaptiveBlock.PlanPreviewBlock,
    onOpenPlan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors
    OrganicGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        tinted = true,
        accentBorder = colors.aiPurple.copy(alpha = 0.28f),
        onClick = onOpenPlan,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.softLavender),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Route, null, tint = colors.aiPurple, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = block.plan.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${block.plan.stops.size} stops · ${block.plan.totalDistanceLabel} · ${block.plan.totalDurationLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            block.plan.stops.forEachIndexed { idx, stop ->
                Text(
                    text = "${idx + 1}. ${stop.place.name} (${stop.stayLabel})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onOpenPlan,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue, contentColor = MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Open & Edit Plan")
            }
        }
    }
}

@Composable
private fun ResearchSummaryCardBlock(
    block: AdaptiveBlock.ResearchSummaryBlock,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors
    OrganicGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = if (colors.isDark) 2.dp else 2.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = colors.aiPurple, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = block.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = block.body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (block.keyPoints.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                block.keyPoints.forEach { pt ->
                    Row(modifier = Modifier.padding(vertical = 2.dp)) {
                        Text("•  ", color = colors.aiPurple, style = MaterialTheme.typography.bodySmall)
                        Text(pt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            if (block.provenance.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    block.provenance.forEach { p ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.softLavender.copy(alpha = 0.7f),
                        ) {
                            Text(
                                text = "${p.sourceType}: ${p.label}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = colors.aiPurple,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApprovalActionCard(
    request: ApprovalRequest,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.softLavender.copy(alpha = if (colors.isDark) 0.52f else 0.72f),
        border = BorderStroke(1.dp, colors.aiPurple.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Shield, null, tint = colors.aiPurple, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = request.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(request.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.cardBackground,
                border = BorderStroke(0.5.dp, colors.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "${request.payloadKey}: ${request.payloadValue}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(request.sideEffectNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(12.dp))
            when (request.state) {
                ExecutionState.AWAITING_APPROVAL -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onReject,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Decline")
                        }
                        Button(
                            onClick = onApprove,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue, contentColor = MaterialTheme.colorScheme.onPrimary),
                            modifier = Modifier.weight(1.2f),
                        ) {
                            Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Approve")
                        }
                    }
                }
                ExecutionState.COMPLETED, ExecutionState.VERIFIED -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CheckCircle, null, tint = colors.verifiedGreen, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Approved & completed", color = colors.verifiedGreen, style = MaterialTheme.typography.labelMedium)
                    }
                }
                else -> {
                    Text(request.state.label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun ChecklistCardBlock(
    block: AdaptiveBlock.TaskChecklistBlock,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors
    val checkedStates = remember(block.blockId) { mutableStateListOf(*Array(block.items.size) { false }) }

    OrganicGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = if (colors.isDark) 2.dp else 2.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = block.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            block.items.forEachIndexed { idx, label ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { checkedStates[idx] = !checkedStates[idx] },
                ) {
                    Checkbox(
                        checked = checkedStates.getOrElse(idx) { false },
                        onCheckedChange = { checkedStates[idx] = it },
                        colors = CheckboxDefaults.colors(checkedColor = colors.primaryBlue),
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun FollowUpChipsRow(
    chips: List<String>,
    onChipClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        chips.forEachIndexed { idx, label ->
            val icon = when {
                label.contains("map", ignoreCase = true) -> Icons.Outlined.LocationOn
                label.contains("plan", ignoreCase = true) -> Icons.Rounded.Route
                else -> Icons.Outlined.Tune
            }
            Surface(
                modifier = Modifier
                    .clickable { onChipClick(label) }
                    .testTag("adaptive_chip_$idx"),
                shape = RoundedCornerShape(50),
                color = colors.cardBackground,
                border = BorderStroke(
                    1.dp,
                    if (idx == 0) colors.aiPurple.copy(alpha = 0.42f) else colors.cardBorder,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon, null, tint = colors.aiPurple, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
