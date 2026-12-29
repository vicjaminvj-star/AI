package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.R
import com.example.brain.engines.WalkingRoutePlanner
import com.example.data.model.ConciergePlan
import com.example.data.model.NeighbourhoodPlace
import com.example.data.model.PlanStop
import com.example.data.model.WalkingPace
import com.example.ui.components.AmbientWaveBackdrop
import com.example.ui.components.ConciergeSubHeader
import com.example.ui.components.DemoAiNoticeBanner
import com.example.ui.components.FloatingAiInput
import com.example.ui.components.OfferRewardPill
import com.example.ui.components.OrganicGlassCard
import com.example.ui.components.PlacePhoto
import com.example.ui.theme.HagglerTheme
import kotlinx.coroutines.delay

@Composable
fun PlanScreen(
    plan: ConciergePlan,
    refineInput: String,
    onRefineInputChange: (String) -> Unit,
    onSubmitRefine: () -> Unit,
    onBack: () -> Unit,
    onStartPlan: () -> Unit,
    onToggleSavePlan: () -> Unit,
    onToggleExpandStop: (String) -> Unit,
    onMoveStopUp: (Int) -> Unit,
    onMoveStopDown: (Int) -> Unit,
    onRemoveStop: (String) -> Unit,
    onOpenPlaceDetail: (NeighbourhoodPlace) -> Unit,
    onShowOnMap: () -> Unit,
    onOpenProfile: () -> Unit,
    onToggleDarkMode: () -> Unit,
    isThinking: Boolean,
    onGenerateWalkingPlan: (WalkingPace, Int, Boolean) -> Unit = { _, _, _ -> },
    onChangePace: (WalkingPace) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val colors = HagglerTheme.colors
    var selectedPace by remember(plan.pace) { mutableStateOf(plan.pace) }
    var selectedMinutes by remember { mutableIntStateOf(90) }
    var includeCafes by remember { mutableStateOf(true) }
    var builderExpanded by remember { mutableStateOf(false) }

    // Keep live ETA display ticking smoothly every 30 seconds
    var etaRefreshTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            etaRefreshTick += 1
        }
    }
    val livePlan = remember(plan, selectedPace, etaRefreshTick) {
        WalkingRoutePlanner.recomputeSchedule(plan, pace = selectedPace)
    }

    val backgroundBrush = if (colors.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1A143A),
                Color(0xFF281F5B),
                Color(0xFF1C1542),
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFF6F3FF),
                Color(0xFFFFFFFF),
                Color(0xFFFAF8FF),
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush),
    ) {
        AmbientWaveBackdrop(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .align(Alignment.BottomCenter),
            topWaveAlpha = if (colors.isDark) 0.56f else 0.70f,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ConciergeSubHeader(
                onBackClick = onBack,
                onOpenMap = onShowOnMap,
                onOpenProfile = onOpenProfile,
                onToggleDarkMode = onToggleDarkMode,
                isDark = colors.isDark,
                modifier = Modifier.widthIn(max = 620.dp),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // Title section with purple calendar icon
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.softLavender),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = if (colors.isDark) Color(0xFFE1D6FF) else colors.aiPurple,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = plan.title,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = plan.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                DemoAiNoticeBanner()
                Spacer(modifier = Modifier.height(12.dp))

                // Personalised Walking Route Builder toggle & options card
                OrganicGlassCard(
                    shape = RoundedCornerShape(22.dp),
                    tinted = true,
                    accentBorder = colors.aiPurple.copy(alpha = 0.24f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { builderExpanded = !builderExpanded }
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Personalised Walking Route",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${selectedPace.label} pace · ${livePlan.totalWalkingMinutes} min walking · Live ETAs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.aiPurple,
                                )
                            }
                            TextButton(
                                onClick = { builderExpanded = !builderExpanded },
                                modifier = Modifier.testTag("plan_builder_toggle"),
                            ) {
                                Text(if (builderExpanded) "Hide" else "Customize", color = colors.primaryBlue)
                            }
                        }
                        AnimatedVisibility(visible = builderExpanded) {
                            Column(modifier = Modifier.padding(top = 8.dp)) {
                                Text("Pace", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WalkingPace.entries.forEach { pace ->
                                        val active = pace == selectedPace
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (active) colors.primaryBlue else colors.cardBackground,
                                            border = BorderStroke(0.8.dp, if (active) colors.primaryBlue else colors.cardBorder),
                                            modifier = Modifier
                                                .clickable {
                                                    selectedPace = pace
                                                    onChangePace(pace)
                                                }
                                                .testTag("pace_pill_${pace.name.lowercase()}"),
                                        ) {
                                            Text(
                                                text = pace.label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Target duration", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(60, 90, 120).forEach { mins ->
                                        val active = mins == selectedMinutes
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (active) colors.aiPurple else colors.cardBackground,
                                            border = BorderStroke(0.8.dp, if (active) colors.aiPurple else colors.cardBorder),
                                            modifier = Modifier.clickable { selectedMinutes = mins },
                                        ) {
                                            Text(
                                                text = "${mins} min",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Include café stops", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                                    Switch(
                                        checked = includeCafes,
                                        onCheckedChange = { includeCafes = it },
                                        colors = SwitchDefaults.colors(checkedTrackColor = colors.aiPurple),
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = {
                                        onGenerateWalkingPlan(selectedPace, selectedMinutes, includeCafes)
                                        builderExpanded = false
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue, contentColor = MaterialTheme.colorScheme.onPrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("generate_walking_route_button"),
                                ) {
                                    Text("Generate Personalised Walking Route")
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))

                // Route stops card with numbered vertical dashed connector
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (colors.isDark) colors.cardBorder else Color(0xFFEBE8F5),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = if (colors.isDark) 8.dp else 10.dp,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = colors.aiPurple.copy(alpha = 0.10f),
                            spotColor = colors.aiPurple.copy(alpha = 0.10f),
                        ),
                ) {
                    if (plan.stops.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "All stops removed. Go back or ask below to rebuild your plan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                        ) {
                            livePlan.stops.forEachIndexed { index, stop ->
                                val isLast = index == livePlan.stops.lastIndex
                                PlanStopRow(
                                    index = index,
                                    totalStops = livePlan.stops.size,
                                    stop = stop,
                                    isLast = isLast,
                                    onToggleExpand = { onToggleExpandStop(stop.stopId) },
                                    onMoveUp = { onMoveStopUp(index) },
                                    onMoveDown = { onMoveStopDown(index) },
                                    onRemove = { onRemoveStop(stop.stopId) },
                                    onOpenDetails = { onOpenPlaceDetail(stop.place) },
                                )
                                if (!isLast) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 52.dp, end = 16.dp),
                                        thickness = 0.6.dp,
                                        color = colors.subtleDivider,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Summary bar: Total distance & Estimated time
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Route,
                            contentDescription = null,
                            tint = if (colors.isDark) Color(0xFFD5C8FF) else colors.primaryBlue,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Total distance: ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = livePlan.totalDistanceLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "  ·  ${livePlan.totalWalkingMinutes}m walk  |  ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = livePlan.totalDurationLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Natural-language plan refinement bar
                FloatingAiInput(
                    value = refineInput,
                    onValueChange = onRefineInputChange,
                    onSubmit = onSubmitRefine,
                    placeholder = stringResource(R.string.input_placeholder_refine),
                    isThinking = isThinking,
                    inputTestTag = "plan_refine_input",
                    submitTestTag = "plan_refine_submit",
                )

                Spacer(modifier = Modifier.height(14.dp))
            }

            // Bottom Action Bar: Start Plan (Blue Pill) + Save Bookmark Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onStartPlan,
                    enabled = plan.stops.isNotEmpty(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryBlue,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .shadow(
                            elevation = 10.dp,
                            shape = RoundedCornerShape(50),
                            ambientColor = colors.primaryBlue.copy(alpha = 0.35f),
                            spotColor = colors.primaryBlue.copy(alpha = 0.38f),
                        )
                        .testTag("start_plan_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NearMe,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_start_plan),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(54.dp),
                ) {
                    IconButton(
                        onClick = onToggleSavePlan,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("save_plan_button"),
                    ) {
                        Icon(
                            imageVector = if (plan.isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = stringResource(
                                if (plan.isSaved) R.string.action_saved_plan else R.string.action_save_plan,
                            ),
                            tint = if (plan.isSaved) colors.aiPurple else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanStopRow(
    index: Int,
    totalStops: Int,
    stop: PlanStop,
    isLast: Boolean,
    onToggleExpand: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onOpenDetails: () -> Unit,
) {
    val colors = HagglerTheme.colors
    val dashColor = colors.aiPurple.copy(alpha = 0.45f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
                .testTag("plan_stop_row_${stop.place.id}"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Numbered Purple Circle + Vertical Dashed Route Connector
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(30.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (colors.isDark) Color(0xFFDDD2FF) else colors.aiPurple),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = (index + 1).toString(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (colors.isDark) Color(0xFF281B5A) else Color.White,
                    )
                }
                if (!isLast) {
                    Canvas(
                        modifier = Modifier
                            .width(2.dp)
                            .height(42.dp)
                            .padding(top = 4.dp),
                    ) {
                        drawLine(
                            color = dashColor,
                            start = Offset(size.width / 2f, 0f),
                            end = Offset(size.width / 2f, size.height),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Thumbnail photo
            PlacePhoto(
                resId = stop.place.imageResId,
                contentDescription = "${stop.place.name} thumbnail",
                modifier = Modifier
                    .size(width = 72.dp, height = 64.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Title, distance + duration, offer pill
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stop.place.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${String.format(java.util.Locale.US, "%.1f km", stop.estimatedLegKm)} · ${stop.walkingLegMinutes}m walk · Stay ${stop.stayLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                stop.arrivalEtaLabel?.let { eta ->
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "ETA $eta${stop.departureEtaLabel?.let { " – $it" }.orEmpty()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.verifiedGreen,
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                OfferRewardPill(offer = stop.place.offer, compact = true)
            }

            IconButton(onClick = onToggleExpand) {
                Icon(
                    imageVector = if (stop.isExpanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.cd_expand_stop),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Expandable details + Reorder & Remove controls
        AnimatedVisibility(
            visible = stop.isExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 54.dp, end = 16.dp, bottom = 12.dp),
            ) {
                Text(
                    text = stop.travelTip,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.aiPurple,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stop.place.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${stop.place.address} · ${stop.place.noiseLevel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onMoveUp,
                            enabled = index > 0,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = stringResource(R.string.cd_move_up),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = onMoveDown,
                            enabled = index < totalStops - 1,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = stringResource(R.string.cd_move_down),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onRemove) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_remove_stop),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    TextButton(onClick = onOpenDetails) {
                        Text(
                            text = "Full profile",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.primaryBlue,
                        )
                    }
                }
            }
        }
    }
}
