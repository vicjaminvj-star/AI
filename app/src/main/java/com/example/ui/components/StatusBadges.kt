package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.OfferType
import com.example.data.model.PlaceOffer
import com.example.ui.theme.HagglerTheme

/**
 * Overlay distance badge placed at top-left of recommendation photographs.
 */
@Composable
fun DistancePill(
    distanceLabel: String,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = colors.photoOverlayPill,
        border = if (colors.isDark) BorderStroke(0.5.dp, colors.cardBorder) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = if (colors.isDark) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = distanceLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (colors.isDark) Color.White else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * Semantic pill for HC rewards (gold), discounts (purple), or verified visits (green).
 */
@Composable
fun OfferRewardPill(
    offer: PlaceOffer,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val colors = HagglerTheme.colors
    when (offer.type) {
        OfferType.REWARD_HC -> {
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(50),
                color = colors.rewardsGoldBg,
                border = BorderStroke(0.5.dp, colors.rewardsGold.copy(alpha = 0.25f)),
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = if (compact) 8.dp else 10.dp,
                        vertical = if (compact) 4.dp else 6.dp,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HcCoinBadge()
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = offer.badgeValue,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 11.sp else 12.sp,
                        ),
                        color = colors.rewardsGoldText,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = offer.badgeSuffix,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Normal,
                            fontSize = if (compact) 10.5.sp else 11.5.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        OfferType.DISCOUNT -> {
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(50),
                color = colors.offerPurpleBg,
                border = BorderStroke(0.5.dp, colors.aiPurple.copy(alpha = 0.20f)),
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = if (compact) 8.dp else 10.dp,
                        vertical = if (compact) 4.dp else 6.dp,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalOffer,
                        contentDescription = null,
                        tint = colors.aiPurple,
                        modifier = Modifier.size(if (compact) 13.dp else 14.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = offer.badgeValue,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = if (compact) 11.sp else 12.sp,
                        ),
                        color = if (colors.isDark) Color(0xFFE7DDFF) else colors.aiPurple,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        OfferType.VERIFIED_VISIT -> {
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(50),
                color = colors.verifiedGreenBg,
                border = BorderStroke(0.5.dp, colors.verifiedGreen.copy(alpha = 0.24f)),
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = if (compact) 8.dp else 10.dp,
                        vertical = if (compact) 4.dp else 6.dp,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    HcCoinBadge()
                    Text(
                        text = offer.badgeValue,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 11.sp else 12.sp,
                        ),
                        color = colors.rewardsGoldText,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colors.verifiedGreen,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = offer.badgeSuffix,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = if (compact) 10.5.sp else 11.5.sp,
                        ),
                        color = colors.verifiedGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun HcCoinBadge() {
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(HagglerTheme.colors.rewardsGold),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "HC",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 7.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.3).sp,
            ),
            color = Color(0xFF3E2A00),
        )
    }
}

/**
 * Calm, transparent notice shown wherever sample AI output appears because
 * Firebase AI Logic setup was declined.
 */
@Composable
fun DemoAiNoticeBanner(
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = colors.softLavender.copy(alpha = if (colors.isDark) 0.55f else 0.72f),
        border = BorderStroke(0.5.dp, colors.cardBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = colors.aiPurple,
                modifier = Modifier.size(12.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = stringResource(R.string.demo_ai_notice),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
