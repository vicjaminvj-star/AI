package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.NeighbourhoodPlace
import com.example.data.repository.CommunityEventItem
import com.example.data.repository.CommunityEventType
import com.example.data.repository.CommunityEventsCatalogue
import com.example.ui.theme.HagglerTheme
import java.util.Locale

/**
 * Editorial localized community bulletin board card featuring weekend pop-ups,
 * farmers markets, and casual meetups with crisp right-aligned RSVP actions.
 */
@Composable
fun CommunityBulletinCard(
    events: List<CommunityEventItem>,
    neighbourhoodLabel: String,
    maxDistanceKm: Float,
    rsvpedEventIds: Set<String>,
    reducedMotion: Boolean,
    onToggleRsvp: (CommunityEventItem) -> Unit,
    onOpenPlace: (NeighbourhoodPlace) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (events.isEmpty()) return
    val colors = HagglerTheme.colors

    var selectedType by remember { mutableStateOf<CommunityEventType?>(null) }
    var showAll by remember { mutableStateOf(false) }

    val filtered = remember(events, selectedType, maxDistanceKm) {
        CommunityEventsCatalogue.filterEvents(events, selectedType, maxDistanceKm)
    }
    val visibleEvents = if (showAll) filtered else filtered.take(3)
    val cleanArea = remember(neighbourhoodLabel) {
        neighbourhoodLabel.replace("(Demo)", "", ignoreCase = true).trim().ifEmpty { "Local Area" }
    }
    val rsvpCount = remember(events, rsvpedEventIds) {
        events.count { it.id in rsvpedEventIds }
    }

    OrganicGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("community_bulletin_card"),
        shape = RoundedCornerShape(20.dp),
        accentBorder = colors.cardBorder,
        elevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "COMMUNITY BULLETIN",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.1.sp,
                            fontSize = 10.sp,
                        ),
                        color = colors.aiPurple,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "This weekend nearby",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "$cleanArea · Illustrative sample board",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (rsvpCount > 0) {
                    Text(
                        text = "$rsvpCount going",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.3.sp,
                        ),
                        color = colors.verifiedGreen,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("community_rsvp_count_pill"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BulletinFilterPill(
                    label = "All",
                    selected = selectedType == null,
                    onClick = {
                        selectedType = null
                        showAll = false
                    },
                    testTag = "community_filter_all",
                )
                CommunityEventType.entries.forEach { type ->
                    BulletinFilterPill(
                        label = type.filterLabel,
                        selected = selectedType == type,
                        onClick = {
                            selectedType = if (selectedType == type) null else type
                            showAll = false
                        },
                        testTag = "community_filter_${type.name.lowercase(Locale.US)}",
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedContent(
                targetState = Triple(selectedType, showAll, visibleEvents.map { it.id }),
                transitionSpec = {
                    val dur = if (reducedMotion) 60 else 180
                    fadeIn(tween(dur)) togetherWith fadeOut(tween(dur))
                },
                label = "communityBulletinTransition",
            ) { _ ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    visibleEvents.forEachIndexed { idx, event ->
                        BulletinEventRow(
                            event = event,
                            isRsvped = event.id in rsvpedEventIds,
                            onToggleRsvp = { onToggleRsvp(event) },
                            onOpenPlace = { onOpenPlace(event.place) },
                        )
                        if (idx < visibleEvents.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                thickness = 0.7.dp,
                                color = colors.subtleDivider,
                            )
                        }
                    }
                }
            }

            if (filtered.size > 3) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = { showAll = !showAll },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("community_toggle_expand"),
                ) {
                    Text(
                        text = if (showAll) "Show fewer" else "View all ${filtered.size} notices",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (showAll) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BulletinFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val colors = HagglerTheme.colors
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(160),
        label = "filterPillBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(160),
        label = "filterPillFg",
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(0.8.dp, if (selected) MaterialTheme.colorScheme.primary else colors.cardBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 11.5.sp,
            ),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun BulletinEventRow(
    event: CommunityEventItem,
    isRsvped: Boolean,
    onToggleRsvp: () -> Unit,
    onOpenPlace: () -> Unit,
) {
    val colors = HagglerTheme.colors
    val accent = when (event.type) {
        CommunityEventType.FARMERS_MARKET -> colors.verifiedGreen
        CommunityEventType.POP_UP -> colors.rewardsGold
        CommunityEventType.MEETUP -> colors.aiPurple
    }
    val goingCount = CommunityEventsCatalogue.displayGoingCount(event, isRsvped)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("community_event_${event.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenPlace)
                .padding(vertical = 2.dp),
        ) {
            Text(
                text = buildString {
                    append(event.type.badgeLabel)
                    append("  ·  ")
                    append(event.dateTimeLabel.uppercase(Locale.US))
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.75.sp,
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = event.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${event.place.name} · ${String.format(Locale.US, "%.1f km", event.distanceKm)} · $goingCount going",
                style = MaterialTheme.typography.labelSmall,
                color = if (isRsvped) colors.verifiedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("community_going_${event.id}"),
            )
            if (isRsvped) {
                Text(
                    text = "Pass ${CommunityEventsCatalogue.rsvpReferenceCode(event)} · ${event.capacityLabel}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = colors.verifiedGreen.copy(alpha = 0.85f),
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        if (isRsvped) {
            OutlinedButton(
                onClick = onToggleRsvp,
                shape = RoundedCornerShape(50),
                border = BorderStroke(0.9.dp, colors.verifiedGreen.copy(alpha = 0.45f)),
                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("community_rsvp_${event.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colors.verifiedGreen,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Going",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.verifiedGreen,
                )
            }
        } else {
            Button(
                onClick = onToggleRsvp,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("community_rsvp_${event.id}"),
            ) {
                Text(
                    text = "RSVP",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }
}
