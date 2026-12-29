package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.NeighbourhoodPlace
import com.example.ui.components.OfferRewardPill
import com.example.ui.components.PlacePhoto
import com.example.ui.theme.HagglerTheme
import kotlin.math.roundToInt

/**
 * Interactive schematic neighbourhood map rendered purely with Compose Canvas so
 * users can inspect distances, pins, and plan route connectors with zero external API keys.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NeighbourhoodMapSheet(
    places: List<NeighbourhoodPlace>,
    drawRoute: Boolean,
    initialSelectedPlaceId: String? = null,
    onOpenPlaceDetail: (NeighbourhoodPlace) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = HagglerTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPlace by remember(places, initialSelectedPlaceId) {
        mutableStateOf(places.find { it.id == initialSelectedPlaceId } ?: places.firstOrNull())
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (drawRoute) "Plan Route Map" else "Nearby Discovery Map",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Interactive schematic preview · Central District (Demo)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(330.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (colors.isDark) Color(0xFF1A1538) else Color(0xFFF4F5FA)),
            ) {
                val density = LocalDensity.current
                val boxW = with(density) { maxWidth.toPx() }
                val boxH = with(density) { maxHeight.toPx() }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Soft park blocks
                    drawRoundRect(
                        color = if (colors.isDark) Color(0xFF1C3034) else Color(0xFFE3F2E8),
                        topLeft = Offset(w * 0.56f, h * 0.54f),
                        size = Size(w * 0.34f, h * 0.32f),
                        cornerRadius = CornerRadius(24f, 24f),
                    )
                    drawRoundRect(
                        color = if (colors.isDark) Color(0xFF212D48) else Color(0xFFE4ECF9),
                        topLeft = Offset(w * 0.08f, h * 0.14f),
                        size = Size(w * 0.28f, h * 0.20f),
                        cornerRadius = CornerRadius(22f, 22f),
                    )

                    // Schematic street grid
                    val streetColor = if (colors.isDark) Color(0xFF2D2558) else Color.White
                    listOf(0.22f, 0.45f, 0.68f).forEach { yFrac ->
                        drawLine(
                            color = streetColor,
                            start = Offset(0f, h * yFrac),
                            end = Offset(w, h * (yFrac + 0.03f)),
                            strokeWidth = 10.dp.toPx(),
                        )
                    }
                    listOf(0.25f, 0.50f, 0.75f).forEach { xFrac ->
                        drawLine(
                            color = streetColor,
                            start = Offset(w * xFrac, 0f),
                            end = Offset(w * (xFrac - 0.03f), h),
                            strokeWidth = 9.dp.toPx(),
                        )
                    }

                    // Distance rings around user (center-left)
                    val userCenter = Offset(w * 0.48f, h * 0.52f)
                    listOf(0.22f, 0.38f).forEach { rFrac ->
                        drawCircle(
                            color = colors.aiPurple.copy(alpha = 0.16f),
                            radius = size.minDimension * rFrac,
                            center = userCenter,
                            style = Stroke(
                                width = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f),
                            ),
                        )
                    }

                    // Dashed route polyline connecting plan stops
                    if (drawRoute && places.size >= 2) {
                        val routePath = Path().apply {
                            places.forEachIndexed { idx, p ->
                                val px = p.mapX * w
                                val py = p.mapY * h
                                if (idx == 0) moveTo(px, py) else lineTo(px, py)
                            }
                        }
                        drawPath(
                            path = routePath,
                            color = colors.aiPurple,
                            style = Stroke(
                                width = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                            ),
                        )
                    }

                    // User current location dot
                    drawCircle(
                        color = colors.primaryBlue.copy(alpha = 0.22f),
                        radius = 15.dp.toPx(),
                        center = userCenter,
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 7.dp.toPx(),
                        center = userCenter,
                    )
                    drawCircle(
                        color = colors.primaryBlue,
                        radius = 5.dp.toPx(),
                        center = userCenter,
                    )
                }

                // Tappable Place Pins
                places.forEachIndexed { index, place ->
                    val isSelected = selectedPlace?.id == place.id
                    val pinSizePx = with(density) { 48.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (place.mapX * boxW - pinSizePx / 2f).roundToInt(),
                                    y = (place.mapY * boxH - pinSizePx / 2f).roundToInt(),
                                )
                            }
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { selectedPlace = place },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 36.dp else 30.dp)
                                .shadow(
                                    elevation = if (isSelected) 8.dp else 4.dp,
                                    shape = CircleShape,
                                )
                                .clip(CircleShape)
                                .background(if (isSelected) colors.aiPurple else colors.primaryBlue),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = (index + 1).toString(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Selected Place Preview Card
            selectedPlace?.let { place ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPlaceDetail(place) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlacePhoto(
                            resId = place.imageResId,
                            contentDescription = place.name,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(14.dp)),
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
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = colors.rewardsGold,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${place.rating} · ${place.distanceLabel} · ${place.category.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OfferRewardPill(offer = place.offer, compact = true)
                        }
                        TextButton(onClick = { onOpenPlaceDetail(place) }) {
                            Text(
                                text = "View",
                                color = colors.primaryBlue,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
