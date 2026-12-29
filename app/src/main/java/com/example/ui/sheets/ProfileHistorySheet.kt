package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ConversationEntity
import com.example.data.local.SavedPlanEntity
import com.example.data.model.NeighbourhoodPlace
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import com.example.data.repository.DemoCatalogue
import com.example.ui.components.PlacePhoto
import com.example.ui.theme.HagglerTheme
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileHistorySheet(
    preferences: UserPreferences,
    savedPlaceIds: Set<String>,
    savedPlans: List<SavedPlanEntity>,
    conversations: List<ConversationEntity>,
    onThemeModeChange: (ThemeMode) -> Unit,
    onMaxDistanceChange: (Float) -> Unit,
    onQuietWorkChange: (Boolean) -> Unit,
    onPrioritiseRewardsChange: (Boolean) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onOpenSavedPlace: (NeighbourhoodPlace) -> Unit,
    onRemoveSavedPlace: (String) -> Unit,
    onOpenSavedPlan: (SavedPlanEntity) -> Unit,
    onDeleteSavedPlan: (String) -> Unit,
    onReplayConversation: (ConversationEntity) -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = HagglerTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Preferences", "Saved", "History")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = colors.aiPurple,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Your Concierge Space",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, title ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = colors.softLavender,
                            activeContentColor = colors.aiPurple,
                        ),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (selectedTab) {
                0 -> PreferencesTabContent(
                    preferences = preferences,
                    onThemeModeChange = onThemeModeChange,
                    onMaxDistanceChange = onMaxDistanceChange,
                    onQuietWorkChange = onQuietWorkChange,
                    onPrioritiseRewardsChange = onPrioritiseRewardsChange,
                    onReducedMotionChange = onReducedMotionChange,
                )
                1 -> SavedTabContent(
                    savedPlaceIds = savedPlaceIds,
                    savedPlans = savedPlans,
                    onOpenPlace = onOpenSavedPlace,
                    onRemovePlace = onRemoveSavedPlace,
                    onOpenPlan = onOpenSavedPlan,
                    onDeletePlan = onDeleteSavedPlan,
                )
                2 -> HistoryTabContent(
                    conversations = conversations,
                    onReplayConversation = onReplayConversation,
                    onClearHistory = onClearHistory,
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@Composable
private fun PreferencesTabContent(
    preferences: UserPreferences,
    onThemeModeChange: (ThemeMode) -> Unit,
    onMaxDistanceChange: (Float) -> Unit,
    onQuietWorkChange: (Boolean) -> Unit,
    onPrioritiseRewardsChange: (Boolean) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
) {
    val colors = HagglerTheme.colors

    // Honest Firebase status notice
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.softLavender,
        border = BorderStroke(0.8.dp, colors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = colors.aiPurple,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Live Gemini AI is active via Firebase AI Logic. Neighbourhood places, ratings, offers, and rewards remain clearly labelled sample demonstration data.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    Text(
        text = "Appearance",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(modifier = Modifier.height(8.dp))
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        ThemeMode.entries.forEachIndexed { idx, mode ->
            SegmentedButton(
                selected = preferences.themeMode == mode,
                onClick = { onThemeModeChange(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = idx, count = ThemeMode.entries.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = colors.primaryBlue.copy(alpha = 0.14f),
                    activeContentColor = colors.primaryBlue,
                ),
            ) {
                Text(text = mode.label, style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    Spacer(modifier = Modifier.height(18.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Preferred radius",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = String.format(Locale.US, "%.1f km", preferences.maxDistanceKm),
            style = MaterialTheme.typography.labelLarge,
            color = colors.primaryBlue,
        )
    }
    Slider(
        value = preferences.maxDistanceKm,
        onValueChange = onMaxDistanceChange,
        valueRange = 0.8f..5.0f,
        colors = SliderDefaults.colors(
            thumbColor = colors.primaryBlue,
            activeTrackColor = colors.primaryBlue,
        ),
    )

    Spacer(modifier = Modifier.height(6.dp))

    PrefToggleRow(
        title = "Quiet workspaces first",
        subtitle = "Prioritise focus-friendly acoustics & seating",
        checked = preferences.preferQuietWorkspaces,
        onCheckedChange = onQuietWorkChange,
    )
    PrefToggleRow(
        title = "Prioritise rewards & offers",
        subtitle = "Highlight HC rewards and verified visits",
        checked = preferences.prioritiseRewards,
        onCheckedChange = onPrioritiseRewardsChange,
    )
    PrefToggleRow(
        title = "Reduce motion",
        subtitle = "Pause ambient AI sculpture animation",
        checked = preferences.reducedMotion,
        onCheckedChange = onReducedMotionChange,
    )
}

@Composable
private fun PrefToggleRow(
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
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.aiPurple,
            ),
        )
    }
}

@Composable
private fun SavedTabContent(
    savedPlaceIds: Set<String>,
    savedPlans: List<SavedPlanEntity>,
    onOpenPlace: (NeighbourhoodPlace) -> Unit,
    onRemovePlace: (String) -> Unit,
    onOpenPlan: (SavedPlanEntity) -> Unit,
    onDeletePlan: (String) -> Unit,
) {
    val colors = HagglerTheme.colors
    val places = savedPlaceIds.mapNotNull { DemoCatalogue.byId(it) }

    if (places.isEmpty() && savedPlans.isEmpty()) {
        EmptyStateCard(
            icon = Icons.Outlined.BookmarkBorder,
            title = "Nothing saved yet",
            subtitle = "Tap the heart on any recommendation or bookmark an itinerary to find it here.",
        )
        return
    }

    if (savedPlans.isNotEmpty()) {
        Text(
            text = "Saved Plans",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        savedPlans.forEach { plan ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.cardBackground,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clickable { onOpenPlan(plan) },
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.softLavender),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Route,
                            contentDescription = null,
                            tint = colors.aiPurple,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = plan.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.1f km", plan.totalDistanceKm)} · ${plan.totalDurationLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onDeletePlan(plan.planId) }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete saved plan",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }

    if (places.isNotEmpty()) {
        Text(
            text = "Saved Places",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        places.forEach { place ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.cardBackground,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clickable { onOpenPlace(place) },
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlacePhoto(
                        resId = place.imageResId,
                        contentDescription = place.name,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = place.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${place.distanceLabel} · ${place.category.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onRemovePlace(place.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove saved place",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryTabContent(
    conversations: List<ConversationEntity>,
    onReplayConversation: (ConversationEntity) -> Unit,
    onClearHistory: () -> Unit,
) {
    val colors = HagglerTheme.colors

    if (conversations.isEmpty()) {
        EmptyStateCard(
            icon = Icons.Outlined.History,
            title = "No conversations yet",
            subtitle = "Your neighbourhood searches and follow-ups will appear here locally.",
        )
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Recent Requests",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onClearHistory) {
            Text("Clear", color = MaterialTheme.colorScheme.error)
        }
    }

    conversations.forEach { convo ->
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.cardBackground,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .clickable { onReplayConversation(convo) },
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = convo.query,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = convo.responseSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun EmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    val colors = HagglerTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.softLavender.copy(alpha = 0.55f),
        border = BorderStroke(0.6.dp, colors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.aiPurple,
                modifier = Modifier.size(32.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
