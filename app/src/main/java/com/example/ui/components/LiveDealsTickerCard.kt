package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.NeighbourhoodPlace
import com.example.data.repository.DealFilterCategory
import com.example.data.repository.LiveDealItem
import com.example.data.repository.LiveDealsCatalogue
import com.example.ui.theme.HagglerTheme
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Editorial localized deals & happy-hour aggregator card for Home.
 * Clean typographic hierarchy, hairline dividers, slim countdown progress bars,
 * and compact obsidian coupon claim actions without pill-badge clutter.
 */
@Composable
fun LiveDealsTickerCard(
    deals: List<LiveDealItem>,
    redeemedVouchers: Map<String, String>,
    reducedMotion: Boolean,
    onRedeemDeal: (LiveDealItem) -> Unit,
    onOpenPlace: (NeighbourhoodPlace) -> Unit,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier,
    neighbourhoodLabel: String = "Central District (Demo)",
    maxDistanceKm: Float = 2.5f,
    onUnclaimDeal: (LiveDealItem) -> Unit = {},
) {
    if (deals.isEmpty()) return
    val colors = HagglerTheme.colors
    val clipboard = LocalClipboardManager.current

    var spotlightIndex by remember { mutableIntStateOf(0) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedCategory by remember { mutableStateOf(DealFilterCategory.ALL) }
    var showAll by remember { mutableStateOf(false) }

    LaunchedEffect(deals.size, reducedMotion) {
        var elapsedSeconds = 0
        while (true) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
            elapsedSeconds += 1
            if (!reducedMotion && elapsedSeconds % 6 == 0) {
                spotlightIndex = (spotlightIndex + 1) % deals.size
            }
        }
    }

    val cleanArea = remember(neighbourhoodLabel) {
        neighbourhoodLabel.replace("(Demo)", "", ignoreCase = true).trim().ifEmpty { "Local Area" }
    }
    val claimedIds = redeemedVouchers.keys
    val filteredDeals = remember(deals, selectedCategory, claimedIds, maxDistanceKm) {
        LiveDealsCatalogue.filterDeals(deals, selectedCategory, claimedIds, maxDistanceKm)
    }
    val visibleDeals = if (showAll) filteredDeals else filteredDeals.take(3)
    val safeSpotlightIndex = spotlightIndex.coerceIn(0, deals.lastIndex)
    val spotlight = deals[safeSpotlightIndex]
    val claimedCount = remember(deals, claimedIds) { deals.count { it.id in claimedIds } }

    OrganicGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_deals_ticker_card"),
        shape = RoundedCornerShape(20.dp),
        accentBorder = colors.cardBorder,
        elevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
            // Editorial Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DEALS & HAPPY HOUR",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.1.sp,
                            fontSize = 10.sp,
                        ),
                        color = colors.rewardsGold,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Nearby offers",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "$cleanArea · Illustrative sample coupons",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (claimedCount > 0) {
                    Text(
                        text = "$claimedCount claimed",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.3.sp,
                        ),
                        color = colors.verifiedGreen,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("deals_claimed_count_pill"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Subtle Rotating Spotlight Ticker
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.softLavender.copy(alpha = if (colors.isDark) 0.72f else 0.65f),
                border = BorderStroke(0.6.dp, colors.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedContent(
                        targetState = spotlight,
                        transitionSpec = {
                            val dur = if (reducedMotion) 60 else 220
                            (fadeIn(tween(dur)) + slideInVertically(tween(dur)) { it / 3 }) togetherWith
                                (fadeOut(tween(dur)) + slideOutVertically(tween(dur)) { -it / 3 })
                        },
                        label = "dealSpotlightSlide",
                        modifier = Modifier.weight(1f),
                    ) { item ->
                        val remMs = (item.expiresAtMillis - nowMillis).coerceAtLeast(0L)
                        val isSoon = LiveDealsCatalogue.isExpiringSoon(item, nowMillis)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPlace(item.place) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (isSoon) Color(0xFFB45309) else colors.verifiedGreen),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.discountTag.ifEmpty { item.badgeLabel }} · ${item.place.name}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${item.headline} · Ends ${LiveDealsCatalogue.formatCountdown(remMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("deal_ticker_countdown"),
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            spotlightIndex = if (safeSpotlightIndex == 0) deals.lastIndex else safeSpotlightIndex - 1
                        },
                        modifier = Modifier.testTag("deal_ticker_prev"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous spotlight deal",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = { spotlightIndex = (safeSpotlightIndex + 1) % deals.size },
                        modifier = Modifier.testTag("deal_ticker_next"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next spotlight deal",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Monochrome Category Filter Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DealFilterCategory.entries.forEach { category ->
                    val label = when (category) {
                        DealFilterCategory.ALL -> "All"
                        DealFilterCategory.CLAIMED -> if (claimedCount > 0) "Claimed ($claimedCount)" else "Claimed"
                        else -> category.label
                    }
                    DealFilterPill(
                        label = label,
                        selected = selectedCategory == category,
                        onClick = {
                            selectedCategory = category
                            showAll = false
                        },
                        testTag = "deal_filter_${category.name.lowercase(Locale.US)}",
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredDeals.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ConfirmationNumber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "No claimed coupons yet",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Select Claim on any local offer to save its code here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                AnimatedContent(
                    targetState = Triple(selectedCategory, showAll, visibleDeals.map { it.id }),
                    transitionSpec = {
                        val dur = if (reducedMotion) 60 else 180
                        fadeIn(tween(dur)) togetherWith fadeOut(tween(dur))
                    },
                    label = "dealsAggregatorTransition",
                ) { _ ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        visibleDeals.forEachIndexed { idx, item ->
                            DealCouponRow(
                                deal = item,
                                voucherCode = redeemedVouchers[item.id],
                                nowMillis = nowMillis,
                                onClaim = { onRedeemDeal(item) },
                                onUnclaim = { onUnclaimDeal(item) },
                                onOpenPlace = { onOpenPlace(item.place) },
                                onCopyCode = { code ->
                                    clipboard.setText(AnnotatedString(code))
                                    onCopyCode(code)
                                },
                            )
                            if (idx < visibleDeals.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    thickness = 0.7.dp,
                                    color = colors.subtleDivider,
                                )
                            }
                        }
                    }
                }
            }

            if (filteredDeals.size > 3) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = { showAll = !showAll },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("deals_toggle_expand"),
                ) {
                    Text(
                        text = if (showAll) "Show fewer" else "View all ${filteredDeals.size} offers",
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
private fun DealFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val colors = HagglerTheme.colors
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(160),
        label = "dealFilterBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(160),
        label = "dealFilterFg",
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
private fun DealCouponRow(
    deal: LiveDealItem,
    voucherCode: String?,
    nowMillis: Long,
    onClaim: () -> Unit,
    onUnclaim: () -> Unit,
    onOpenPlace: () -> Unit,
    onCopyCode: (String) -> Unit,
) {
    val colors = HagglerTheme.colors
    val isClaimed = voucherCode != null
    val remainingMs = (deal.expiresAtMillis - nowMillis).coerceAtLeast(0L)
    val countdownLabel = LiveDealsCatalogue.formatCountdown(remainingMs)
    val progress = LiveDealsCatalogue.remainingFraction(deal, nowMillis)
    val expiringSoon = LiveDealsCatalogue.isExpiringSoon(deal, nowMillis)

    val timerColor = when {
        remainingMs <= 0L -> MaterialTheme.colorScheme.onSurfaceVariant
        expiringSoon -> Color(0xFFB45309)
        else -> colors.verifiedGreen
    }
    val typeColor = if (deal.isHappyHour) colors.rewardsGold else colors.aiPurple

    Column(modifier = Modifier.fillMaxWidth().testTag("deal_row_${deal.id}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                        append(deal.badgeLabel)
                        if (deal.discountTag.isNotEmpty()) {
                            append("  ·  ")
                            append(deal.discountTag)
                        }
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.85.sp,
                    ),
                    color = typeColor,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = deal.headline,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${deal.place.name} · ${String.format(Locale.US, "%.1f km", deal.place.distanceKm)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            if (isClaimed) {
                OutlinedButton(
                    onClick = { onCopyCode(voucherCode) },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(0.9.dp, colors.verifiedGreen.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("deal_copy_code_${deal.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colors.verifiedGreen,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Copy",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.verifiedGreen,
                    )
                }
            } else {
                Button(
                    onClick = onClaim,
                    enabled = remainingMs > 0L,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("deal_redeem_button_${deal.id}"),
                ) {
                    Text(
                        text = if (remainingMs <= 0L) "Ended" else "Claim",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .weight(1f)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(50)),
                color = timerColor,
                trackColor = colors.subtleDivider,
            )
            Text(
                text = if (remainingMs <= 0L) "Expired" else countdownLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.5.sp,
                ),
                color = timerColor,
            )
        }

        if (isClaimed) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.verifiedGreenBg,
                border = BorderStroke(0.6.dp, colors.verifiedGreen.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deal_voucher_redeemed_${deal.id}"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onCopyCode(voucherCode) },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy code",
                            tint = colors.verifiedGreen,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Code $voucherCode · Show at counter",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.25.sp,
                            ),
                            color = colors.verifiedGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onUnclaim,
                        modifier = Modifier.testTag("deal_unclaim_${deal.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Release claimed coupon",
                            tint = colors.verifiedGreen.copy(alpha = 0.8f),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }
    }
}
