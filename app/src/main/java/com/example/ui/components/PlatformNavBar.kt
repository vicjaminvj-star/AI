package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.brain.models.PlatformScreen
import com.example.ui.theme.HagglerTheme

private data class NavTab(
    val screen: PlatformScreen,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val primaryTabs = listOf(
    NavTab(PlatformScreen.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    NavTab(PlatformScreen.DEALS, "Offers", Icons.Rounded.Forum, Icons.Outlined.Forum),
    NavTab(PlatformScreen.MERCHANT, "Merchant", Icons.Rounded.Route, Icons.Outlined.Route),
    NavTab(PlatformScreen.DISCOVER, "Discover", Icons.Rounded.Explore, Icons.Outlined.Explore),
    NavTab(PlatformScreen.ACTIVITY, "Admin", Icons.Rounded.Insights, Icons.Outlined.Insights),
)

/**
 * Translucent glassmorphic floating navigation bar with glowing gradient border
 * and 48dp minimum touch targets.
 */
@Composable
fun PlatformFloatingNavBar(
    currentScreen: PlatformScreen,
    pendingApprovalsCount: Int,
    onSelectScreen: (PlatformScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors
    val shape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
            shape = shape,
            color = Color.Transparent,
            tonalElevation = 0.dp,
            shadowElevation = if (colors.isDark) 8.dp else 3.dp,
            border = BorderStroke(1.dp, glassBorderBrush(colors)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(glassFillBrush(colors))
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                primaryTabs.forEach { tab ->
                    val selected = currentScreen == tab.screen
                    val showBadge = tab.screen == PlatformScreen.ACTIVITY && pendingApprovalsCount > 0
                    val activeTint = MaterialTheme.colorScheme.onBackground
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onBackground.copy(alpha = if (colors.isDark) 0.12f else 0.065f)
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(180),
                        label = "navPillBg",
                    )
                    val contentTint by animateColorAsState(
                        targetValue = if (selected) activeTint else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "navItemTint",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(pillColor)
                            .clickable { onSelectScreen(tab.screen) }
                            .padding(vertical = 6.dp)
                            .testTag("nav_tab_${tab.screen.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = contentTint,
                                modifier = Modifier.size(20.dp),
                            )
                            if (showBadge) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(colors.rewardsGold),
                                )
                            }
                        }
                        if (selected) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.1.sp,
                                ),
                                color = activeTint,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
