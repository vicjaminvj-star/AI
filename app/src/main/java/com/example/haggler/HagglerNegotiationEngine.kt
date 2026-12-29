package com.example.haggler

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Deterministic Haggler Brain engines for negotiation, multilingual intent parsing,
 * merchant matching, confidential pricing policy enforcement, and trust validation.
 *
 * AI models may interpret or refine language, but this deterministic engine enforces
 * prices, permissions, floors, capacities, expiries, and redemption rules.
 */
object HagglerNegotiationEngine {

    private val hindiWordNumbers = mapOf(
        "ek" to 1, "एक" to 1, "one" to 1,
        "do" to 2, "दो" to 2, "two" to 2, "couple" to 2,
        "teen" to 3, "तीन" to 3, "three" to 3,
        "char" to 4, "chaar" to 4, "चार" to 4, "four" to 4,
        "paanch" to 5, "panch" to 5, "पांच" to 5, "five" to 5,
        "chhe" to 6, "che" to 6, "छह" to 6, "six" to 6,
        "saat" to 7, "सात" to 7, "seven" to 7,
        "aath" to 8, "आठ" to 8, "eight" to 8,
    )

    /**
     * HAG-01 & HAG-06: Deterministic multilingual demand extractor supporting English,
     * Hinglish, and Hindi (Devanagari). Preserves original request text verbatim.
     */
    fun extractDealIntent(
        rawQuery: String,
        defaultRadiusKm: Double = 3.0,
    ): ParsedDealIntent {
        val original = rawQuery.trim()
        val lower = original.lowercase(Locale.US)

        val language = detectLanguage(original, lower)
        val category = detectCategory(lower)
        val quantity = extractQuantity(lower)
        val budget = extractBudgetInr(lower, category, quantity)
        val timeWindow = extractTimeWindow(lower)
        val radiusKm = extractRadiusKm(lower) ?: defaultRadiusKm
        val preferences = extractPreferences(lower)
        val expiryMinutes = if (lower.contains("urgent") || lower.contains("now") || lower.contains("abhi")) 45 else 90

        val hasExplicitBudget = Regex("(?:₹|rs\\.?|inr|under|budget|ke andar|tak|below|max|रुपये)").containsMatchIn(lower) ||
            Regex("\\b\\d{3,5}\\b").containsMatchIn(lower)
        val needsClarification = !hasExplicitBudget || original.length < 6
        val clarificationNote = if (!hasExplicitBudget) {
            "Confirm your target budget in ₹ before sending to nearby businesses."
        } else {
            null
        }

        val confidence = buildFloatConfidence(hasExplicitBudget, quantity > 0, timeWindow != "Flexible today")

        return ParsedDealIntent(
            originalText = original,
            category = category,
            quantity = quantity,
            totalBudgetInr = budget,
            preferredTimeWindow = timeWindow,
            radiusKm = radiusKm.coerceIn(0.5, 10.0),
            preferences = preferences,
            expiryMinutes = expiryMinutes,
            language = language,
            confidence = confidence,
            needsClarification = needsClarification,
            clarificationNote = clarificationNote,
        )
    }

    private fun detectLanguage(original: String, lower: String): DealLanguage {
        val hasDevanagari = original.any { it in '\u0900'..'\u097F' }
        if (hasDevanagari) return DealLanguage.HINDI
        val hinglishHints = listOf(
            "ke liye", "chahiye", "andar", "sham", "shaam", "logon", "logo",
            "subah", "aaj", "kal", "rupaye", "sasta", "dosto", "saath", "bhai", "baje", "tak",
        )
        return if (hinglishHints.any { lower.contains(it) }) DealLanguage.HINGLISH else DealLanguage.ENGLISH
    }

    private fun detectCategory(lower: String): DealCategory = when {
        listOf("coffee", "café", "cafe", "latte", "cappuccino", "chai", "tea", "कॉफी", "चाय").any { lower.contains(it) } -> DealCategory.CAFE
        listOf("cake", "pastry", "bakery", "bread", "croissant", "cookie", "dessert", "बेकरी", "केक").any { lower.contains(it) } -> DealCategory.BAKERY
        listOf("linen", "shirt", "shop", "boutique", "bag", "tote", "gift", "कपड़े", "शॉपिंग").any { lower.contains(it) } -> DealCategory.SHOPPING
        listOf("spa", "yoga", "salon", "massage", "wellness").any { lower.contains(it) } -> DealCategory.WELLNESS
        listOf("lunch", "dinner", "meal", "sandwich", "pizza", "burger", "food", "खाना", "डिनर", "लंच").any { lower.contains(it) } -> DealCategory.DINING
        else -> DealCategory.CAFE
    }

    private fun extractQuantity(lower: String): Int {
        // Explicit "for 4", "4 people", "4 logon", "4 coffees"
        val digitPattern = Regex("(?:for|party of)\\s+(\\d{1,2})|(\\d{1,2})\\s*(?:people|persons|guests|friends|logon|logo|log|ppl|coffees|cappuccinos|meals|items|लोगों|लोग)")
        digitPattern.find(lower)?.let { match ->
            val rawNum = match.groupValues.drop(1).firstOrNull { it.isNotBlank() }
            rawNum?.toIntOrNull()?.takeIf { it in 1..25 }?.let { return it }
        }
        // Word numbers like "for four", "char logon"
        hindiWordNumbers.forEach { (word, value) ->
            val boundary = Regex("(?<!\\p{L})${Regex.escape(word)}(?!\\p{L})")
            if (boundary.containsMatchIn(lower)) {
                return value
            }
        }
        return 2
    }

    private fun extractBudgetInr(lower: String, category: DealCategory, quantity: Int): Int {
        val currencyMatch = Regex("(?:₹|rs\\.?|inr)\\s*(\\d{2,6})|(\\d{2,6})\\s*(?:₹|rs\\.?|inr|rupaye|रुपये|ke andar|tak|budget)").find(lower)
        currencyMatch?.let { m ->
            val valStr = m.groupValues.drop(1).firstOrNull { it.isNotBlank() }
            val parsed = valStr?.toIntOrNull()
            if (parsed != null && parsed in 50..100_000) return parsed
        }
        val underMatch = Regex("(?:under|below|max|within|upto|up to)\\s+(\\d{2,6})").find(lower)
        underMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 50..100_000 }?.let { return it }

        val anyBudgetNum = Regex("\\b(\\d{3,5})\\b").findAll(lower)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .firstOrNull { it in 100..50_000 }
        if (anyBudgetNum != null) return anyBudgetNum

        val perPersonDefault = when (category) {
            DealCategory.CAFE -> 150
            DealCategory.BAKERY -> 140
            DealCategory.DINING -> 350
            DealCategory.SHOPPING -> 600
            DealCategory.WELLNESS -> 500
        }
        return perPersonDefault * quantity
    }

    private fun extractTimeWindow(lower: String): String = when {
        listOf("morning", "subah", "breakfast", "सुबह").any { lower.contains(it) } -> "8–11 AM"
        listOf("afternoon", "lunch", "dopahar", "दोपहर").any { lower.contains(it) } -> "12–3 PM"
        listOf("evening", "sham", "shaam", "tonight", "aaj", "शाम", "आज").any { lower.contains(it) } -> "6–8 PM"
        listOf("night", "dinner", "raat", "रात").any { lower.contains(it) } -> "8–10 PM"
        listOf("weekend", "saturday", "sunday", "kal").any { lower.contains(it) } -> "Weekend slot"
        else -> "Flexible today"
    }

    private fun extractRadiusKm(lower: String): Double? {
        val m = Regex("(?:within|near|radius)?\\s*(\\d(?:\\.\\d)?)\\s*km").find(lower)
        return m?.groupValues?.getOrNull(1)?.toDoubleOrNull()?.coerceIn(0.5, 10.0)
    }

    private fun extractPreferences(lower: String): List<String> = buildList {
        if (lower.contains("quiet") || lower.contains("calm") || lower.contains("shant")) add("Quiet seating")
        if (lower.contains("wifi") || lower.contains("laptop") || lower.contains("work")) add("Wi-Fi & outlets")
        if (lower.contains("cookie") || lower.contains("dessert") || lower.contains("cake") || lower.contains("sandwich")) add("Food pairing")
        if (lower.contains("veg") || lower.contains("vegetarian")) add("Vegetarian")
        if (lower.contains("oat") || lower.contains("vegan")) add("Plant-based milk")
        if (lower.contains("group") || lower.contains("friends") || lower.contains("dosto")) add("Group table")
        if (lower.contains("outdoor") || lower.contains("garden")) add("Outdoor space")
    }

    private fun buildFloatConfidence(hasBudget: Boolean, hasQty: Boolean, hasTime: Boolean): Float {
        var score = 0.50f
        if (hasBudget) score += 0.25f
        if (hasQty) score += 0.13f
        if (hasTime) score += 0.10f
        return score.coerceIn(0.45f, 0.98f)
    }

    /**
     * Matching Engine: filters participating verified businesses by radius and category.
     */
    fun matchEligibleMerchants(
        intent: ParsedDealIntent,
        merchants: List<MerchantPublicProfile>,
        policiesByMerchantId: Map<String, MerchantNegotiationPolicy>,
    ): List<MerchantPublicProfile> {
        val exactCategory = merchants.filter { m ->
            val policy = policiesByMerchantId[m.merchantId]
            m.isParticipating &&
                m.distanceKm <= intent.radiusKm &&
                m.category == intent.category &&
                policy != null &&
                policy.isNegotiationOpen &&
                policy.availableQty > 0 &&
                policy.remainingDailyCapacity > 0
        }
        if (exactCategory.isNotEmpty()) return exactCategory.sortedBy { it.distanceKm }

        // Allow café/bakery/dining cross-match only if strict category has zero open supply
        return merchants.filter { m ->
            val policy = policiesByMerchantId[m.merchantId]
            m.isParticipating &&
                m.distanceKm <= intent.radiusKm &&
                policy != null &&
                policy.isNegotiationOpen &&
                policy.availableQty > 0 &&
                policy.remainingDailyCapacity > 0
        }.sortedBy { it.distanceKm }
    }

    /**
     * Deterministic Merchant Intelligence policy evaluator.
     *
     * SECURITY NOTE:
     * The returned rationale is for internal Merchant/Admin preview only.
     * Shopper-facing offers NEVER expose policy.minAcceptablePriceInr.
     */
    fun evaluatePolicyForRequest(
        customerBudgetInr: Int,
        quantity: Int,
        policy: MerchantNegotiationPolicy,
    ): NegotiationEvaluation {
        if (!policy.isNegotiationOpen) {
            return NegotiationEvaluation(
                decision = AutoNegotiationDecision.REQUIRES_MANUAL_REVIEW,
                proposedPriceInr = null,
                rationale = "Negotiation paused by owner.",
                inclusions = policy.groupPackageSummary,
            )
        }
        if (policy.availableQty <= 0 || policy.remainingDailyCapacity <= 0) {
            return NegotiationEvaluation(
                decision = AutoNegotiationDecision.REQUIRES_MANUAL_REVIEW,
                proposedPriceInr = null,
                rationale = "Daily deal limit or inventory reached.",
                inclusions = policy.groupPackageSummary,
            )
        }
        if (!policy.autoNegotiationAuthorized) {
            return NegotiationEvaluation(
                decision = AutoNegotiationDecision.REQUIRES_MANUAL_REVIEW,
                proposedPriceInr = null,
                rationale = "Manual approval required (automatic offers turned off).",
                inclusions = policy.groupPackageSummary,
            )
        }

        // Strict floor check — never accept below confidential minimum acceptable price
        return if (customerBudgetInr >= policy.minAcceptablePriceInr) {
            val acceptedPrice = customerBudgetInr.coerceAtMost(policy.standardPriceInr)
            val savings = (policy.standardPriceInr - acceptedPrice).coerceAtLeast(0)
            NegotiationEvaluation(
                decision = AutoNegotiationDecision.AUTO_ACCEPT,
                proposedPriceInr = acceptedPrice,
                rationale = "Within authorised merchant margin (saves ₹$savings vs standard ₹${policy.standardPriceInr}).",
                inclusions = policy.groupPackageSummary,
            )
        } else {
            // Deterministic counteroffer at or above merchant's confidential floor
            val midpoint = ((policy.minAcceptablePriceInr + policy.standardPriceInr) / 2.0).roundToInt()
            val counterPrice = maxOf(policy.minAcceptablePriceInr, minOf(midpoint, policy.minAcceptablePriceInr + 50))
            NegotiationEvaluation(
                decision = AutoNegotiationDecision.AUTO_COUNTER,
                proposedPriceInr = counterPrice.coerceAtMost(policy.standardPriceInr),
                rationale = "Customer budget below floor — proposing rule-compliant counteroffer.",
                inclusions = "${policy.groupPackageSummary} (value bundle)",
            )
        }
    }

    /**
     * Ranks offers for shopper comparison without exposing any private merchant rules.
     */
    fun rankOffersForShopper(offers: List<VersionedOffer>, budgetInr: Int): List<VersionedOffer> {
        return offers.sortedWith(
            compareBy<VersionedOffer> {
                when (it.status) {
                    OfferStatus.ACCEPTED -> 0
                    OfferStatus.PENDING -> 1
                    OfferStatus.COUNTERED -> 2
                    OfferStatus.DECLINED, OfferStatus.SUPERSEDED, OfferStatus.EXPIRED -> 3
                }
            }.thenBy { if (it.priceInr <= budgetInr) 0 else 1 }
                .thenBy { it.priceInr }
                .thenBy { it.merchantDistanceKm },
        )
    }

    /**
     * Computes north-star marketplace conversion metrics.
     * Primary north-star KPI: Verified Deal Redemptions.
     */
    fun computeNorthStarMetrics(
        requests: List<DealRequest>,
        offers: List<VersionedOffer>,
        vouchers: List<RedemptionVoucher>,
    ): MarketplaceNorthStarMetrics {
        val totalReq = requests.size
        val activeOffers = offers.filter { it.sender == OfferSender.MERCHANT }
        val threadsResponded = activeOffers.map { it.requestId to it.merchantId }.distinct().size
        val totalMatchedPairs = requests.sumOf { it.matchedMerchantIds.size }
        val responseRate = if (totalMatchedPairs == 0) 0 else ((threadsResponded * 100) / totalMatchedPairs).coerceIn(0, 100)
        val acceptedDeals = requests.count { it.status == DealRequestStatus.ACCEPTED }
        val reqToAcceptRate = if (totalReq == 0) 0 else ((acceptedDeals * 100) / totalReq).coerceIn(0, 100)
        val verifiedRedemptions = vouchers.count { it.status == VoucherStatus.REDEEMED }
        val acceptToRedeemRate = if (acceptedDeals == 0) 0 else ((verifiedRedemptions * 100) / acceptedDeals).coerceIn(0, 100)
        val confirmedPurchases = vouchers.filter { it.conversionStage == ConversionStage.PURCHASE_CONFIRMED }
        val purchaseValue = confirmedPurchases.sumOf { it.purchaseConfirmedAmountInr ?: 0 }

        return MarketplaceNorthStarMetrics(
            verifiedDealRedemptions = verifiedRedemptions,
            totalRequests = totalReq,
            totalOffersSent = activeOffers.size,
            acceptedDeals = acceptedDeals,
            confirmedPurchases = confirmedPurchases.size,
            confirmedPurchaseValueInr = purchaseValue,
            merchantResponseRatePct = responseRate,
            requestToAcceptanceRatePct = reqToAcceptRate,
            acceptanceToRedemptionRatePct = acceptToRedeemRate,
        )
    }

    /**
     * Simple per-window request rate limiter to prevent spam demand broadcasts.
     */
    fun isRateLimited(
        recentRequestTimestamps: List<Long>,
        nowMs: Long = System.currentTimeMillis(),
        maxRequestsPerMinute: Int = 5,
    ): Boolean {
        val windowStart = nowMs - 60_000L
        return recentRequestTimestamps.count { it >= windowStart } >= maxRequestsPerMinute
    }
}
