package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.HagglerTheme

/**
 * Home header: crisp blue "haggler" wordmark with golden smile curve arrow on left
 * and circular profile/settings trigger on right.
 */
@Composable
fun HomeBrandHeader(
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.brand_wordmark),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    letterSpacing = (-0.9).sp,
                ),
                color = if (colors.isDark) Color.White else colors.primaryBlue,
            )
            // Signature golden smile curve cached inside drawWithCache
            Spacer(
                modifier = Modifier
                    .width(48.dp)
                    .height(8.dp)
                    .drawWithCache {
                        val path = Path().apply {
                            moveTo(size.width * 0.08f, size.height * 0.15f)
                            quadraticTo(
                                size.width * 0.50f, size.height * 1.15f,
                                size.width * 0.90f, size.height * 0.28f,
                            )
                        }
                        val curveStroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        val tickStart = Offset(size.width * 0.78f, size.height * 0.15f)
                        val tickEnd = Offset(size.width * 0.92f, size.height * 0.26f)
                        val tickWidth = 2.2.dp.toPx()
                        onDrawBehind {
                            drawPath(path = path, color = colors.rewardsGold, style = curveStroke)
                            drawLine(
                                color = colors.rewardsGold,
                                start = tickStart,
                                end = tickEnd,
                                strokeWidth = tickWidth,
                                cap = StrokeCap.Round,
                            )
                        }
                    },
            )
        }

        IconButton(
            onClick = onProfileClick,
            modifier = Modifier.testTag("home_profile_button"),
        ) {
            Surface(
                shape = CircleShape,
                color = colors.glassPillBackground,
                shadowElevation = if (colors.isDark) 3.dp else 2.dp,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PersonOutline,
                        contentDescription = stringResource(R.string.cd_profile),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/**
 * Minimal navigation header for Recommendations and Plan screens.
 */
@Composable
fun ConciergeSubHeader(
    onBackClick: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenProfile: () -> Unit,
    onToggleDarkMode: () -> Unit,
    isDark: Boolean,
    onOpenCompare: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("header_back_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(24.dp),
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = colors.aiPurple,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.testTag("header_menu_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = stringResource(R.string.cd_more_options),
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(24.dp),
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text("Show on map") },
                    onClick = {
                        menuExpanded = false
                        onOpenMap()
                    },
                )
                if (onOpenCompare != null) {
                    DropdownMenuItem(
                        text = { Text("Compare options") },
                        onClick = {
                            menuExpanded = false
                            onOpenCompare()
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text("Saved & history") },
                    onClick = {
                        menuExpanded = false
                        onOpenProfile()
                    },
                )
                DropdownMenuItem(
                    text = { Text(if (isDark) "Switch to Light Mode" else "Switch to Dark Mode") },
                    onClick = {
                        menuExpanded = false
                        onToggleDarkMode()
                    },
                )
            }
        }
    }
}
