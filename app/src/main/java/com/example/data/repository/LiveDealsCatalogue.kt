package com.example.data.repository

import com.example.data.model.NeighbourhoodPlace
import java.util.Locale

enum class DealFilterCategory(val label: String) {
    ALL("All"),
    HAPPY_HOUR("Happy Hour"),
    FLASH_DEAL("Flash Deals"),
    CLAIMED("Claimed"),
}

data class LiveDealItem(
    val id: String,
    val place: NeighbourhoodPlace,
    val headline: String,
    val detail: String,
    val badgeLabel: String,
    val isHappyHour: Boolean,
    val voucherPrefix: String,
    val expiresAtMillis: Long,
    val discountTag: String = "",
    val durationMillis: Long = 3_600_000L,
    val neighbourhoodNote: String = "",
)

/**
 * Sample localized neighbourhood deals & happy-hour aggregator entries tied directly
 * to verified [DemoCatalogue] venues. Clearly labelled as illustrative sample offers
 * inside the UI until real merchant feeds are connected.
 */
object LiveDealsCatalogue {

    private const val EXPIRING_SOON_THRESHOLD_MS = 45 * 60_000L

    fun buildCurrentDeals(
        nowMillis: Long = System.currentTimeMillis(),
        neighbourhoodLabel: String = "Central District (Demo)",
    ): List<LiveDealItem> {
        val cleanArea = neighbourhoodLabel
            .replace("(Demo)", "", ignoreCase = true)
            .trim()
            .ifEmpty { "Central District" }
        val minute = 60_000L
        val defs = listOf(
            DealDef(
                id = "deal_brewlane_hh",
                placeId = "brewlane_cafe",
                headline = "Espresso Happy Hour",
                detail = "2-for-1 oat flat whites & quiet window seats",
                badgeLabel = "HAPPY HOUR",
                isHappyHour = true,
                prefix = "BW",
                durationMs = 42 * minute,
                discountTag = "2-FOR-1",
                note = "Walk-in · $cleanArea",
            ),
            DealDef(
                id = "deal_kindred_pair",
                placeId = "kindred_bakehouse",
                headline = "Pastry + Coffee Combo",
                detail = "Save 12% on pistachio croissant before sell-out",
                badgeLabel = "FLASH DEAL",
                isHappyHour = false,
                prefix = "KB",
                durationMs = 64 * minute,
                discountTag = "12% OFF",
                note = "Counter pickup",
            ),
            DealDef(
                id = "deal_daily_pastry",
                placeId = "daily_bean",
                headline = "Flat 15% Off Pour-Over",
                detail = "Pair any single-origin brew with a cardamom bun",
                badgeLabel = "FLASH DEAL",
                isHappyHour = false,
                prefix = "DB",
                durationMs = 98 * minute,
                discountTag = "15% OFF",
                note = "Daylight bar · $cleanArea",
            ),
            DealDef(
                id = "deal_atelier_linen",
                placeId = "atelier_linen",
                headline = "Seasonal Linen Drop",
                detail = "20% off stonewashed totes & botanical room sprays",
                badgeLabel = "FLASH DEAL",
                isHappyHour = false,
                prefix = "AL",
                durationMs = 112 * minute,
                discountTag = "20% OFF",
                note = "In-store coupon",
            ),
            DealDef(
                id = "deal_garden_tea",
                placeId = "garden_house_cafe",
                headline = "Conservatory Tea + +75 HC",
                detail = "Afternoon botanical tea flight bonus reward",
                badgeLabel = "HAPPY HOUR",
                isHappyHour = true,
                prefix = "GH",
                durationMs = 135 * minute,
                discountTag = "+75 HC",
                note = "Courtyard seating",
            ),
            DealDef(
                id = "deal_solace_vinyl",
                placeId = "solace_listening_hour",
                headline = "Vinyl & Tea Hour Early Entry",
                detail = "Priority listening seat & loose-leaf spritz",
                badgeLabel = "HAPPY HOUR",
                isHappyHour = true,
                prefix = "SV",
                durationMs = 185 * minute,
                discountTag = "VIP HOUR",
                note = "Evening drop · $cleanArea",
            ),
        )
        return defs.mapNotNull { d ->
            val place = DemoCatalogue.byId(d.placeId) ?: return@mapNotNull null
            LiveDealItem(
                id = d.id,
                place = place,
                headline = d.headline,
                detail = d.detail,
                badgeLabel = d.badgeLabel,
                isHappyHour = d.isHappyHour,
                voucherPrefix = d.prefix,
                expiresAtMillis = nowMillis + d.durationMs,
                discountTag = d.discountTag,
                durationMillis = d.durationMs,
                neighbourhoodNote = d.note,
            )
        }
    }

    fun filterDeals(
        deals: List<LiveDealItem>,
        category: DealFilterCategory,
        claimedIds: Set<String>,
        maxDistanceKm: Float,
    ): List<LiveDealItem> {
        val byCategory = when (category) {
            DealFilterCategory.ALL -> deals
            DealFilterCategory.HAPPY_HOUR -> deals.filter { it.isHappyHour }
            DealFilterCategory.FLASH_DEAL -> deals.filter { !it.isHappyHour }
            DealFilterCategory.CLAIMED -> deals.filter { it.id in claimedIds }
        }
        if (category == DealFilterCategory.CLAIMED) {
            return byCategory.sortedBy { it.expiresAtMillis }
        }
        val inRadius = byCategory.filter { it.place.distanceKm <= maxDistanceKm.toDouble() }
        return inRadius.ifEmpty { byCategory }.sortedBy { it.expiresAtMillis }
    }

    fun remainingFraction(deal: LiveDealItem, nowMillis: Long): Float {
        if (deal.durationMillis <= 0L) return 0f
        val remaining = (deal.expiresAtMillis - nowMillis).coerceIn(0L, deal.durationMillis)
        return remaining.toFloat() / deal.durationMillis.toFloat()
    }

    fun isExpiringSoon(deal: LiveDealItem, nowMillis: Long): Boolean {
        val remaining = deal.expiresAtMillis - nowMillis
        return remaining in 1L..EXPIRING_SOON_THRESHOLD_MS
    }

    fun generateVoucherCode(deal: LiveDealItem): String {
        val suffix = 1000 + ((deal.id.hashCode() and 0x7FFFFFFF) % 9000)
        return "HGLR-${deal.voucherPrefix}-$suffix"
    }

    fun formatCountdown(remainingMillis: Long): String {
        val safeSeconds = (remainingMillis / 1000L).coerceAtLeast(0L)
        val hours = safeSeconds / 3600L
        val mins = (safeSeconds % 3600L) / 60L
        val secs = safeSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    private data class DealDef(
        val id: String,
        val placeId: String,
        val headline: String,
        val detail: String,
        val badgeLabel: String,
        val isHappyHour: Boolean,
        val prefix: String,
        val durationMs: Long,
        val discountTag: String,
        val note: String,
    )
}
