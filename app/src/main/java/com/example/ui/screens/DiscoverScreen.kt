package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.brain.engines.KnowledgeDiscoveryEngine
import com.example.data.model.NeighbourhoodPlace
import com.example.data.model.PlaceCategory
import com.example.data.model.UserPreferences
import com.example.ui.components.OfferRewardPill
import com.example.ui.components.OrganicGlassCard
import com.example.ui.components.PlacePhoto
import com.example.ui.theme.HagglerTheme

/**
 * Screen 3 — Curated, finite Discover feed (no engagement-driven infinite scroll).
 * Ranked deterministically by user preferences, radius, and feedback signals.
 */
@Composable
fun DiscoverScreen(
    preferences: UserPreferences,
    savedPlaceIds: Set<String>,
    feedbackBoosts: Map<String, Int>,
    onPlaceClick: (NeighbourhoodPlace) -> Unit,
    onToggleSavePlace: (NeighbourhoodPlace) -> Unit,
    onAddToPlan: (NeighbourhoodPlace) -> Unit,
    onOpenMap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors
    var selectedCategory by remember { mutableStateOf<PlaceCategory?>(null) }

    val ranked = remember(preferences, feedbackBoosts, selectedCategory) {
        KnowledgeDiscoveryEngine.rankPlaces(
            query = selectedCategory?.label ?: "quiet café shopping deals events",
            preferences = preferences,
            feedbackBoosts = feedbackBoosts,
        ).filter { selectedCategory == null || it.first.category == selectedCategory }
    }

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
                        text = "Discover",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${preferences.neighbourhoodLabel} · Finite curated guide",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onOpenMap) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.iconCircle),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.Map, "Open discovery map", tint = colors.primaryBlue, modifier = Modifier.size(20.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Category filter pills
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterPill(label = "All Picks", selected = selectedCategory == null) { selectedCategory = null }
                PlaceCategory.entries.filter { it != PlaceCategory.WELLNESS }.forEach { cat ->
                    FilterPill(label = cat.label, selected = selectedCategory == cat) { selectedCategory = cat }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            ranked.forEach { (place, rationale) ->
                val isSaved = place.id in savedPlaceIds
                OrganicGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(24.dp),
                    elevation = if (colors.isDark) 2.dp else 3.dp,
                    onClick = { onPlaceClick(place) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlacePhoto(
                            resId = place.imageResId,
                            contentDescription = place.name,
                            modifier = Modifier
                                .size(width = 86.dp, height = 86.dp)
                                .clip(RoundedCornerShape(16.dp)),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = place.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Star, null, tint = colors.rewardsGold, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${place.rating} · ${place.distanceLabel} · ${place.category.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = rationale,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.aiPurple,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OfferRewardPill(offer = place.offer, compact = true)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(onClick = { onToggleSavePlace(place) }) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = stringResource(if (isSaved) R.string.cd_unfavourite else R.string.cd_favourite),
                                    tint = if (isSaved) Color(0xFFFF6B8A) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(onClick = { onAddToPlan(place) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add ${place.name} to plan",
                                    tint = colors.primaryBlue,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = HagglerTheme.colors
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) colors.softLavender else colors.cardBackground,
        border = BorderStroke(1.dp, if (selected) colors.aiPurple.copy(alpha = 0.45f) else colors.cardBorder),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) colors.aiPurple else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}
