package com.example.haggler

import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class HagglerMarketplaceState(
    val activeRole: UserRole = UserRole.SHOPPER,
    val activeMerchantId: String = "brewlane_cafe",
    val merchants: List<MerchantPublicProfile> = emptyList(),
    val pendingDraftIntent: ParsedDealIntent? = null,
    val requests: List<DealRequest> = emptyList(),
    val offers: List<VersionedOffer> = emptyList(),
    val vouchers: List<RedemptionVoucher> = emptyList(),
    val alertSubscriptions: List<AlertSubscription> = emptyList(),
    val groupPlans: List<GroupPlan> = emptyList(),
    val reviews: List<VerifiedReview> = emptyList(),
    val auditEvents: List<MarketplaceAuditEvent> = emptyList(),
    val recentRequestTimestamps: List<Long> = emptyList(),
)

/**
 * Thread-safe local demonstration store for the Haggler local negotiation marketplace.
 *
 * SECURITY & ARCHITECTURE:
 * - Confidential [MerchantNegotiationPolicy] records are stored privately inside this class
 *   and never embedded into shopper-facing [MerchantPublicProfile] or [VersionedOffer] DTOs.
 * - Critical transitions (offer versioning, idempotent acceptance, atomic QR redemption,
 *   verified-review gating) run inside synchronized blocks.
 * - Clearly labelled as sample/demo marketplace data with zero live billing or external spend.
 */
class HagglerMarketplaceStore(
    private val cryptoEngine: VoucherCryptoEngine = VoucherCryptoEngine(),
) {
    private val lock = Any()
    private val privateMerchantPolicies = mutableMapOf<String, MerchantNegotiationPolicy>()

    private val _state = MutableStateFlow(HagglerMarketplaceState())
    val state: StateFlow<HagglerMarketplaceState> = _state.asStateFlow()

    init {
        seedDemoMarketplace()
    }

    private fun seedDemoMarketplace() {
        val now = System.currentTimeMillis()
        val merchants = listOf(
            MerchantPublicProfile(
                merchantId = "brewlane_cafe",
                name = "Brewlane Café",
                category = DealCategory.CAFE,
                distanceKm = 1.2,
                hours = "07:30 – 21:00",
                standardPackageName = "Group Pour-Over & Cookie Box",
                standardPriceInr = 800,
                availableQty = 12,
                rating = 4.7,
                verifiedReviewCount = 18,
                imageResId = R.drawable.img_cafe_brewlane,
            ),
            MerchantPublicProfile(
                merchantId = "daily_bean",
                name = "The Daily Bean",
                category = DealCategory.CAFE,
                distanceKm = 1.6,
                hours = "08:00 – 21:30",
                standardPackageName = "Four Coffees + Two Sandwiches",
                standardPriceInr = 880,
                availableQty = 9,
                rating = 4.6,
                verifiedReviewCount = 14,
                imageResId = R.drawable.img_cafe_daily_bean,
            ),
            MerchantPublicProfile(
                merchantId = "garden_house_cafe",
                name = "Garden House Café",
                category = DealCategory.CAFE,
                distanceKm = 2.1,
                hours = "08:30 – 20:30",
                standardPackageName = "Courtyard Coffee & Dessert Set",
                standardPriceInr = 840,
                availableQty = 7,
                rating = 4.8,
                verifiedReviewCount = 21,
                imageResId = R.drawable.img_cafe_garden_house,
            ),
            MerchantPublicProfile(
                merchantId = "greenfield_bakery",
                name = "Greenfield Bakery",
                category = DealCategory.BAKERY,
                distanceKm = 1.4,
                hours = "07:00 – 19:30",
                standardPackageName = "Artisan Pastry Sharing Tray",
                standardPriceInr = 720,
                availableQty = 10,
                rating = 4.6,
                verifiedReviewCount = 11,
                imageResId = R.drawable.img_cafe_daily_bean,
            ),
            MerchantPublicProfile(
                merchantId = "atelier_linen",
                name = "Atelier Linen",
                category = DealCategory.SHOPPING,
                distanceKm = 0.9,
                hours = "10:00 – 20:00",
                standardPackageName = "Everyday Linen Gift Bundle",
                standardPriceInr = 1600,
                availableQty = 6,
                rating = 4.7,
                verifiedReviewCount = 9,
                imageResId = R.drawable.img_boutique_shopping,
            ),
        )

        privateMerchantPolicies["brewlane_cafe"] = MerchantNegotiationPolicy(
            merchantId = "brewlane_cafe",
            businessHours = "07:30 – 21:00",
            standardPackageName = "Group Pour-Over & Cookie Box",
            standardPriceInr = 800,
            minAcceptablePriceInr = 540,
            availableQty = 12,
            dailyDealLimit = 10,
            dealsUsedToday = 2,
            offerExpiryMinutes = 90,
            isNegotiationOpen = true,
            autoNegotiationAuthorized = true,
            groupPackageSummary = "4 cappuccinos + cookies",
        )
        privateMerchantPolicies["daily_bean"] = MerchantNegotiationPolicy(
            merchantId = "daily_bean",
            businessHours = "08:00 – 21:30",
            standardPackageName = "Four Coffees + Two Sandwiches",
            standardPriceInr = 880,
            minAcceptablePriceInr = 620,
            availableQty = 9,
            dailyDealLimit = 8,
            dealsUsedToday = 1,
            offerExpiryMinutes = 90,
            isNegotiationOpen = true,
            autoNegotiationAuthorized = false, // Manual merchant review
            groupPackageSummary = "4 coffees + 2 sandwiches",
        )
        privateMerchantPolicies["garden_house_cafe"] = MerchantNegotiationPolicy(
            merchantId = "garden_house_cafe",
            businessHours = "08:30 – 20:30",
            standardPackageName = "Courtyard Coffee & Dessert Set",
            standardPriceInr = 840,
            minAcceptablePriceInr = 580,
            availableQty = 7,
            dailyDealLimit = 6,
            dealsUsedToday = 1,
            offerExpiryMinutes = 90,
            isNegotiationOpen = true,
            autoNegotiationAuthorized = true,
            groupPackageSummary = "4 coffees + dessert",
        )
        privateMerchantPolicies["greenfield_bakery"] = MerchantNegotiationPolicy(
            merchantId = "greenfield_bakery",
            businessHours = "07:00 – 19:30",
            standardPackageName = "Artisan Pastry Sharing Tray",
            standardPriceInr = 720,
            minAcceptablePriceInr = 490,
            availableQty = 10,
            dailyDealLimit = 8,
            dealsUsedToday = 0,
            offerExpiryMinutes = 120,
            isNegotiationOpen = true,
            autoNegotiationAuthorized = false,
            groupPackageSummary = "6 warm pastries + 2 dips",
        )
        privateMerchantPolicies["atelier_linen"] = MerchantNegotiationPolicy(
            merchantId = "atelier_linen",
            businessHours = "10:00 – 20:00",
            standardPackageName = "Everyday Linen Gift Bundle",
            standardPriceInr = 1600,
            minAcceptablePriceInr = 1250,
            availableQty = 6,
            dailyDealLimit = 5,
            dealsUsedToday = 0,
            offerExpiryMinutes = 120,
            isNegotiationOpen = true,
            autoNegotiationAuthorized = false,
            groupPackageSummary = "2 stonewashed totes + sachet",
        )

        val flagshipIntent = ParsedDealIntent(
            originalText = "Coffee for four under ₹600 this evening.",
            category = DealCategory.CAFE,
            quantity = 4,
            totalBudgetInr = 600,
            preferredTimeWindow = "6–8 PM",
            radiusKm = 3.0,
            preferences = listOf("Group table"),
            expiryMinutes = 90,
            language = DealLanguage.ENGLISH,
            confidence = 0.96f,
        )

        val flagshipRequest = DealRequest(
            id = "req_coffee_4",
            shopperId = "shopper_local",
            originalText = flagshipIntent.originalText,
            intent = flagshipIntent,
            status = DealRequestStatus.OFFERS_RECEIVED,
            matchedMerchantIds = listOf("brewlane_cafe", "daily_bean", "garden_house_cafe"),
            createdAt = now - 12 * 60_000L,
            expiresAt = now + 78 * 60_000L,
        )

        val sampleOffers = listOf(
            VersionedOffer(
                id = "off_brewlane_v1",
                requestId = flagshipRequest.id,
                threadId = "${flagshipRequest.id}_brewlane_cafe",
                merchantId = "brewlane_cafe",
                merchantName = "Brewlane Café",
                merchantDistanceKm = 1.2,
                version = 1,
                sender = OfferSender.MERCHANT,
                priceInr = 549,
                standardPriceInr = 800,
                inclusions = "4 cappuccinos + cookies",
                conditions = "Valid today 6–8 PM · Dine-in · Sample offer",
                availabilityNote = "Window table reserved for 4",
                status = OfferStatus.ACCEPTED,
                validUntil = now + 70 * 60_000L,
                isRuleBasedAutoOffer = true,
                isSampleDemo = true,
                createdAt = now - 9 * 60_000L,
            ),
            VersionedOffer(
                id = "off_dailybean_v1",
                requestId = flagshipRequest.id,
                threadId = "${flagshipRequest.id}_daily_bean",
                merchantId = "daily_bean",
                merchantName = "The Daily Bean",
                merchantDistanceKm = 1.6,
                version = 1,
                sender = OfferSender.MERCHANT,
                priceInr = 650,
                standardPriceInr = 880,
                inclusions = "4 coffees + 2 sandwiches",
                conditions = "Valid today 6–8 PM · Sample offer",
                availabilityNote = "Bright birch corner available",
                status = OfferStatus.COUNTERED,
                validUntil = now + 65 * 60_000L,
                isRuleBasedAutoOffer = false,
                isSampleDemo = true,
                createdAt = now - 7 * 60_000L,
            ),
            VersionedOffer(
                id = "off_garden_v1",
                requestId = flagshipRequest.id,
                threadId = "${flagshipRequest.id}_garden_house_cafe",
                merchantId = "garden_house_cafe",
                merchantName = "Garden House Café",
                merchantDistanceKm = 2.1,
                version = 1,
                sender = OfferSender.MERCHANT,
                priceInr = 599,
                standardPriceInr = 840,
                inclusions = "4 coffees + dessert",
                conditions = "Valid today 6–8 PM · Sample offer",
                availabilityNote = "Courtyard seating open",
                status = OfferStatus.ACCEPTED,
                validUntil = now + 75 * 60_000L,
                isRuleBasedAutoOffer = true,
                isSampleDemo = true,
                createdAt = now - 5 * 60_000L,
            ),
        )

        val defaultAlerts = listOf(
            AlertSubscription(
                id = "alert_cat_cafe",
                targetType = AlertTargetType.CATEGORY,
                targetLabel = "Café & Coffee",
                enabled = true,
                quietHoursStartHour = 22,
                quietHoursEndHour = 8,
                maxAlertsPerDay = 2,
            ),
            AlertSubscription(
                id = "alert_biz_brewlane",
                targetType = AlertTargetType.BUSINESS,
                targetLabel = "Brewlane Café",
                enabled = true,
                quietHoursStartHour = 22,
                quietHoursEndHour = 8,
                maxAlertsPerDay = 1,
            ),
        )

        val sampleGroupPlan = GroupPlan(
            id = "grp_evening_coffee",
            title = "Friday Catch-Up Coffee",
            inviteCode = "HGL-GRP-4821",
            groupSize = 4,
            sharedBudgetInr = 600,
            timeWindow = "6–8 PM",
            preferences = listOf("Quiet seating", "Group table", "Vegetarian snacks"),
            options = listOf(
                GroupVoteOption("opt_brewlane", "Brewlane Café", "brewlane_cafe", 549, "4 cappuccinos + cookies"),
                GroupVoteOption("opt_daily", "The Daily Bean", "daily_bean", 650, "4 coffees + 2 sandwiches"),
                GroupVoteOption("opt_garden", "Garden House Café", "garden_house_cafe", 599, "4 coffees + dessert"),
            ),
            votesByMember = mapOf(
                "You" to "opt_brewlane",
                "Riya" to "opt_brewlane",
                "Arjun" to "opt_garden",
            ),
        )

        val initialAudit = listOf(
            MarketplaceAuditEvent(
                id = "aud_1",
                actorRole = UserRole.SHOPPER,
                action = "Deal request confirmed",
                detail = "Sample request 'Coffee for four under ₹600 this evening.' shared with 3 verified cafés.",
                relatedId = flagshipRequest.id,
                timestamp = now - 12 * 60_000L,
            ),
            MarketplaceAuditEvent(
                id = "aud_2",
                actorRole = UserRole.MERCHANT,
                action = "3 merchant responses logged",
                detail = "Brewlane Café (₹549), The Daily Bean (₹650 counter), Garden House Café (₹599).",
                relatedId = flagshipRequest.id,
                timestamp = now - 5 * 60_000L,
            ),
        )

        _state.value = HagglerMarketplaceState(
            merchants = merchants,
            requests = listOf(flagshipRequest),
            offers = sampleOffers,
            alertSubscriptions = defaultAlerts,
            groupPlans = listOf(sampleGroupPlan),
            auditEvents = initialAudit,
        )
    }

    /**
     * Strictly scoped Merchant-only getter for confidential pricing rules.
     * Should only be called inside Merchant Portal or server/engine evaluation.
     */
    fun getConfidentialPolicyForMerchant(merchantId: String): MerchantNegotiationPolicy? = synchronized(lock) {
        privateMerchantPolicies[merchantId]
    }

    fun setActiveRole(role: UserRole) {
        _state.update { it.copy(activeRole = role) }
    }

    fun setActiveMerchant(merchantId: String) {
        _state.update { it.copy(activeMerchantId = merchantId) }
    }

    /**
     * Step 1 (HAG-01): Parse natural-language request (EN/HI/Hinglish) for shopper confirmation.
     */
    fun prepareDealDraft(rawText: String, defaultRadiusKm: Double = 3.0): ParsedDealIntent {
        val parsed = HagglerNegotiationEngine.extractDealIntent(rawText, defaultRadiusKm)
        _state.update { it.copy(pendingDraftIntent = parsed) }
        return parsed
    }

    fun clearDraft() {
        _state.update { it.copy(pendingDraftIntent = null) }
    }

    /**
     * Step 2 (HAG-01): Confirm and distribute deal request to matched verified merchants.
     * Enforces per-minute rate limit to curb spam requests.
     */
    fun confirmAndBroadcastRequest(
        confirmedIntent: ParsedDealIntent,
        groupPlanId: String? = null,
        nowMs: Long = System.currentTimeMillis(),
    ): Result<DealRequest> = synchronized(lock) {
        val current = _state.value
        if (confirmedIntent.totalBudgetInr <= 0 || confirmedIntent.quantity <= 0) {
            return Result.failure(IllegalArgumentException("Enter a valid quantity and budget in ₹."))
        }
        if (HagglerNegotiationEngine.isRateLimited(current.recentRequestTimestamps, nowMs)) {
            return Result.failure(IllegalStateException("Rate limit reached: please wait a moment before sending another request."))
        }

        val matched = HagglerNegotiationEngine.matchEligibleMerchants(
            intent = confirmedIntent,
            merchants = current.merchants,
            policiesByMerchantId = privateMerchantPolicies,
        )
        if (matched.isEmpty()) {
            return Result.failure(IllegalStateException("No open participating merchants matched within ${confirmedIntent.radiusKm} km."))
        }

        val requestId = "req_${UUID.randomUUID().toString().take(8)}"
        val request = DealRequest(
            id = requestId,
            shopperId = "shopper_local",
            originalText = confirmedIntent.originalText,
            intent = confirmedIntent,
            status = DealRequestStatus.OPEN,
            matchedMerchantIds = matched.map { it.merchantId },
            groupPlanId = groupPlanId,
            createdAt = nowMs,
            expiresAt = nowMs + confirmedIntent.expiryMinutes * 60_000L,
        )

        // Generate offers ONLY from merchants that explicitly authorised automatic rule-based negotiation.
        // Merchants with manual review receive the request inside their Merchant Portal inbox.
        val autoOffers = mutableListOf<VersionedOffer>()
        val newAudits = mutableListOf(
            MarketplaceAuditEvent(
                id = "aud_${UUID.randomUUID().toString().take(8)}",
                actorRole = UserRole.SHOPPER,
                action = "Deal request broadcasted",
                detail = "'${confirmedIntent.originalText}' sent to ${matched.size} eligible businesses.",
                relatedId = requestId,
                timestamp = nowMs,
            ),
        )

        matched.forEach { merchant ->
            val policy = privateMerchantPolicies[merchant.merchantId] ?: return@forEach
            val eval = HagglerNegotiationEngine.evaluatePolicyForRequest(
                customerBudgetInr = confirmedIntent.totalBudgetInr,
                quantity = confirmedIntent.quantity,
                policy = policy,
            )
            if (eval.decision == AutoNegotiationDecision.AUTO_ACCEPT || eval.decision == AutoNegotiationDecision.AUTO_COUNTER) {
                val price = eval.proposedPriceInr ?: return@forEach
                val offerStatus = if (eval.decision == AutoNegotiationDecision.AUTO_ACCEPT) OfferStatus.ACCEPTED else OfferStatus.COUNTERED
                autoOffers += VersionedOffer(
                    id = "off_${UUID.randomUUID().toString().take(8)}",
                    requestId = requestId,
                    threadId = "${requestId}_${merchant.merchantId}",
                    merchantId = merchant.merchantId,
                    merchantName = merchant.name,
                    merchantDistanceKm = merchant.distanceKm,
                    version = 1,
                    sender = OfferSender.MERCHANT,
                    priceInr = price,
                    standardPriceInr = policy.standardPriceInr,
                    inclusions = eval.inclusions,
                    conditions = "Rule-based auto-offer · Valid ${policy.offerExpiryMinutes} min · Sample demo",
                    availabilityNote = "Verified capacity: ${policy.availableQty} slots",
                    status = offerStatus,
                    validUntil = nowMs + policy.offerExpiryMinutes * 60_000L,
                    isRuleBasedAutoOffer = true,
                    isSampleDemo = true,
                    createdAt = nowMs,
                )
                newAudits += MarketplaceAuditEvent(
                    id = "aud_${UUID.randomUUID().toString().take(8)}",
                    actorRole = UserRole.MERCHANT,
                    action = if (offerStatus == OfferStatus.ACCEPTED) "Auto-accepted offer" else "Auto-counteroffer sent",
                    detail = "${merchant.name} responded with ₹$price (rule-based, confidential floor preserved).",
                    relatedId = requestId,
                    timestamp = nowMs,
                )
            }
        }

        val updatedReq = if (autoOffers.isNotEmpty()) {
            request.copy(status = DealRequestStatus.OFFERS_RECEIVED)
        } else {
            request
        }

        val updatedGroupPlans = if (groupPlanId != null) {
            current.groupPlans.map { gp ->
                if (gp.id == groupPlanId) gp.copy(linkedDealRequestId = requestId) else gp
            }
        } else {
            current.groupPlans
        }

        _state.update {
            it.copy(
                pendingDraftIntent = null,
                requests = listOf(updatedReq) + it.requests,
                offers = autoOffers + it.offers,
                groupPlans = updatedGroupPlans,
                auditEvents = newAudits + it.auditEvents,
                recentRequestTimestamps = (it.recentRequestTimestamps + nowMs).filter { ts -> ts >= nowMs - 120_000L },
            )
        }
        return Result.success(updatedReq)
    }

    /**
     * Merchant manual response: Accept, Counteroffer, or Decline with clear conditions.
     * Creates a new versioned offer and marks previous active versions in the thread SUPERSEDED.
     */
    fun submitMerchantResponse(
        requestId: String,
        merchantId: String,
        status: OfferStatus,
        priceInr: Int,
        inclusions: String,
        conditions: String,
        availabilityNote: String = "Available for requested window",
        nowMs: Long = System.currentTimeMillis(),
    ): Result<VersionedOffer> = synchronized(lock) {
        val current = _state.value
        val request = current.requests.find { it.id == requestId }
            ?: return Result.failure(IllegalArgumentException("Deal request not found."))
        if (request.status == DealRequestStatus.CANCELLED || request.status == DealRequestStatus.ACCEPTED) {
            return Result.failure(IllegalStateException("This request is already closed."))
        }
        val merchant = current.merchants.find { it.merchantId == merchantId }
            ?: return Result.failure(IllegalArgumentException("Merchant not found."))
        val policy = privateMerchantPolicies[merchantId]
            ?: return Result.failure(IllegalArgumentException("Merchant policy missing."))
        if (status != OfferStatus.DECLINED && priceInr <= 0) {
            return Result.failure(IllegalArgumentException("Offer price must be positive."))
        }

        val threadId = "${requestId}_${merchantId}"
        val priorVersions = current.offers.filter { it.threadId == threadId }
        val nextVersion = (priorVersions.maxOfOrNull { it.version } ?: 0) + 1

        val updatedExisting = current.offers.map { offer ->
            if (offer.threadId == threadId && offer.status !in listOf(OfferStatus.DECLINED, OfferStatus.SUPERSEDED)) {
                offer.copy(status = OfferStatus.SUPERSEDED)
            } else {
                offer
            }
        }

        val newOffer = VersionedOffer(
            id = "off_${UUID.randomUUID().toString().take(8)}",
            requestId = requestId,
            threadId = threadId,
            merchantId = merchantId,
            merchantName = merchant.name,
            merchantDistanceKm = merchant.distanceKm,
            version = nextVersion,
            sender = OfferSender.MERCHANT,
            priceInr = if (status == OfferStatus.DECLINED) 0 else priceInr,
            standardPriceInr = policy.standardPriceInr,
            inclusions = inclusions.ifBlank { policy.groupPackageSummary },
            conditions = conditions.ifBlank { "Valid ${policy.offerExpiryMinutes} min · Sample offer" },
            availabilityNote = availabilityNote,
            status = status,
            validUntil = nowMs + policy.offerExpiryMinutes * 60_000L,
            isRuleBasedAutoOffer = false,
            isSampleDemo = true,
            createdAt = nowMs,
        )

        val updatedRequests = current.requests.map { req ->
            if (req.id == requestId && req.status == DealRequestStatus.OPEN && status != OfferStatus.DECLINED) {
                req.copy(status = DealRequestStatus.OFFERS_RECEIVED)
            } else {
                req
            }
        }

        val audit = MarketplaceAuditEvent(
            id = "aud_${UUID.randomUUID().toString().take(8)}",
            actorRole = UserRole.MERCHANT,
            action = "Merchant ${status.label} (v$nextVersion)",
            detail = "${merchant.name} sent ${if (status == OfferStatus.DECLINED) "decline" else "₹$priceInr"} for '${request.originalText}'.",
            relatedId = requestId,
            timestamp = nowMs,
        )

        _state.update {
            it.copy(
                requests = updatedRequests,
                offers = listOf(newOffer) + updatedExisting,
                auditEvents = listOf(audit) + it.auditEvents,
            )
        }
        return Result.success(newOffer)
    }

    /**
     * Shopper counteroffer creating the next version in the thread.
     * If the merchant has explicitly authorised auto-negotiation, the deterministic rule engine
     * responds with an updated compliant offer version.
     */
    fun submitShopperCounterOffer(
        offerId: String,
        counterPriceInr: Int,
        note: String = "",
        nowMs: Long = System.currentTimeMillis(),
    ): Result<VersionedOffer> = synchronized(lock) {
        if (counterPriceInr <= 0) {
            return Result.failure(IllegalArgumentException("Counteroffer amount must be greater than ₹0."))
        }
        val current = _state.value
        val baseOffer = current.offers.find { it.id == offerId }
            ?: return Result.failure(IllegalArgumentException("Offer not found."))
        val request = current.requests.find { it.id == baseOffer.requestId }
            ?: return Result.failure(IllegalArgumentException("Deal request not found."))
        if (request.status == DealRequestStatus.ACCEPTED || request.status == DealRequestStatus.CANCELLED) {
            return Result.failure(IllegalStateException("Request is already finalized."))
        }

        val nextVersion = (current.offers.filter { it.threadId == baseOffer.threadId }.maxOfOrNull { it.version } ?: 0) + 1
        val superseded = current.offers.map { o ->
            if (o.threadId == baseOffer.threadId && o.status !in listOf(OfferStatus.DECLINED, OfferStatus.SUPERSEDED)) {
                o.copy(status = OfferStatus.SUPERSEDED)
            } else {
                o
            }
        }

        val shopperCounter = VersionedOffer(
            id = "off_${UUID.randomUUID().toString().take(8)}",
            requestId = baseOffer.requestId,
            threadId = baseOffer.threadId,
            merchantId = baseOffer.merchantId,
            merchantName = baseOffer.merchantName,
            merchantDistanceKm = baseOffer.merchantDistanceKm,
            version = nextVersion,
            sender = OfferSender.SHOPPER,
            priceInr = counterPriceInr,
            standardPriceInr = baseOffer.standardPriceInr,
            inclusions = baseOffer.inclusions,
            conditions = note.ifBlank { "Shopper counteroffer awaiting merchant response" },
            availabilityNote = baseOffer.availabilityNote,
            status = OfferStatus.COUNTERED,
            validUntil = nowMs + 60 * 60_000L,
            isRuleBasedAutoOffer = false,
            isSampleDemo = true,
            createdAt = nowMs,
        )

        val newAudits = mutableListOf(
            MarketplaceAuditEvent(
                id = "aud_${UUID.randomUUID().toString().take(8)}",
                actorRole = UserRole.SHOPPER,
                action = "Shopper countered (v$nextVersion)",
                detail = "Proposed ₹$counterPriceInr to ${baseOffer.merchantName}.",
                relatedId = baseOffer.requestId,
                timestamp = nowMs,
            ),
        )

        val resultingOffers = mutableListOf<VersionedOffer>()
        val policy = privateMerchantPolicies[baseOffer.merchantId]
        var returnedOffer = shopperCounter

        if (policy != null && policy.autoNegotiationAuthorized && policy.isNegotiationOpen && policy.availableQty > 0 && policy.remainingDailyCapacity > 0) {
            val eval = HagglerNegotiationEngine.evaluatePolicyForRequest(counterPriceInr, request.intent.quantity, policy)
            if (eval.decision == AutoNegotiationDecision.AUTO_ACCEPT || eval.decision == AutoNegotiationDecision.AUTO_COUNTER) {
                val replyStatus = if (eval.decision == AutoNegotiationDecision.AUTO_ACCEPT) OfferStatus.ACCEPTED else OfferStatus.COUNTERED
                val merchantReply = VersionedOffer(
                    id = "off_${UUID.randomUUID().toString().take(8)}",
                    requestId = baseOffer.requestId,
                    threadId = baseOffer.threadId,
                    merchantId = baseOffer.merchantId,
                    merchantName = baseOffer.merchantName,
                    merchantDistanceKm = baseOffer.merchantDistanceKm,
                    version = nextVersion + 1,
                    sender = OfferSender.MERCHANT,
                    priceInr = eval.proposedPriceInr ?: policy.standardPriceInr,
                    standardPriceInr = policy.standardPriceInr,
                    inclusions = eval.inclusions,
                    conditions = "Rule-based auto-response · Sample demo",
                    availabilityNote = "Verified capacity: ${policy.availableQty} slots",
                    status = replyStatus,
                    validUntil = nowMs + policy.offerExpiryMinutes * 60_000L,
                    isRuleBasedAutoOffer = true,
                    isSampleDemo = true,
                    createdAt = nowMs + 1,
                )
                resultingOffers += merchantReply
                resultingOffers += shopperCounter.copy(status = OfferStatus.SUPERSEDED)
                returnedOffer = merchantReply
                newAudits += MarketplaceAuditEvent(
                    id = "aud_${UUID.randomUUID().toString().take(8)}",
                    actorRole = UserRole.MERCHANT,
                    action = "Rule-based counter response (v${nextVersion + 1})",
                    detail = "${baseOffer.merchantName} responded with ₹${merchantReply.priceInr} (${replyStatus.label}).",
                    relatedId = baseOffer.requestId,
                    timestamp = nowMs + 1,
                )
            } else {
                resultingOffers += shopperCounter
            }
        } else {
            resultingOffers += shopperCounter
        }

        _state.update {
            it.copy(
                offers = resultingOffers + superseded,
                auditEvents = newAudits + it.auditEvents,
            )
        }
        return Result.success(returnedOffer)
    }

    /**
     * HAG-01 / HAG-02: Idempotent offer acceptance.
     * Accepting an already-accepted offer returns the exact same voucher instead of minting duplicates.
     */
    fun acceptOfferIdempotent(
        offerId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Result<RedemptionVoucher> = synchronized(lock) {
        val current = _state.value
        val offer = current.offers.find { it.id == offerId }
            ?: return Result.failure(IllegalArgumentException("Offer not found."))

        // Idempotency: return existing voucher if already minted for this request + offer
        current.vouchers.find { it.offerId == offerId }?.let { existing ->
            return Result.success(existing)
        }

        val request = current.requests.find { it.id == offer.requestId }
            ?: return Result.failure(IllegalArgumentException("Deal request not found."))
        if (request.status == DealRequestStatus.CANCELLED) {
            return Result.failure(IllegalStateException("This request was cancelled."))
        }
        if (request.status == DealRequestStatus.ACCEPTED && request.acceptedOfferId != offerId) {
            return Result.failure(IllegalStateException("Another offer has already been accepted for this request."))
        }
        if (offer.sender != OfferSender.MERCHANT) {
            return Result.failure(IllegalStateException("Only a merchant offer can be accepted to issue a voucher."))
        }
        if (offer.status == OfferStatus.DECLINED || offer.status == OfferStatus.SUPERSEDED) {
            return Result.failure(IllegalStateException("This offer version is no longer active."))
        }
        if (offer.isExpired(nowMs)) {
            return Result.failure(IllegalStateException("This offer has expired."))
        }

        val voucherId = "VCH-${UUID.randomUUID().toString().take(8).uppercase()}"
        val expiresAt = nowMs + 4 * 60 * 60_000L // 4 hours single-use validity
        val (sigHex, payload) = cryptoEngine.signPayload(
            voucherId = voucherId,
            acceptedOfferVersion = offer.version,
            merchantId = offer.merchantId,
            expiresAt = expiresAt,
        )
        val displayCode = cryptoEngine.generateDisplayCode(voucherId)

        val voucher = RedemptionVoucher(
            voucherId = voucherId,
            displayCode = displayCode,
            requestId = request.id,
            offerId = offer.id,
            acceptedOfferVersion = offer.version,
            merchantId = offer.merchantId,
            merchantName = offer.merchantName,
            agreedPriceInr = offer.priceInr,
            inclusions = offer.inclusions,
            conditions = offer.conditions,
            issuedAt = nowMs,
            expiresAt = expiresAt,
            hmacSignatureHex = sigHex,
            signedQrPayload = payload,
            status = VoucherStatus.ACTIVE,
            conversionStage = ConversionStage.ACCEPTED_OFFER,
            isSampleDemo = true,
        )

        // Update inventory atomically on merchant policy
        privateMerchantPolicies[offer.merchantId]?.let { policy ->
            privateMerchantPolicies[offer.merchantId] = policy.copy(
                availableQty = (policy.availableQty - 1).coerceAtLeast(0),
                dealsUsedToday = policy.dealsUsedToday + 1,
            )
        }

        val updatedMerchants = current.merchants.map { m ->
            if (m.merchantId == offer.merchantId) m.copy(availableQty = (m.availableQty - 1).coerceAtLeast(0)) else m
        }
        val updatedRequests = current.requests.map { r ->
            if (r.id == request.id) r.copy(status = DealRequestStatus.ACCEPTED, acceptedOfferId = offer.id) else r
        }
        val updatedOffers = current.offers.map { o ->
            when {
                o.id == offer.id -> o.copy(status = OfferStatus.ACCEPTED)
                o.requestId == request.id && o.status != OfferStatus.DECLINED -> o.copy(status = OfferStatus.SUPERSEDED)
                else -> o
            }
        }
        val audit = MarketplaceAuditEvent(
            id = "aud_${UUID.randomUUID().toString().take(8)}",
            actorRole = UserRole.SHOPPER,
            action = "Offer accepted & voucher issued",
            detail = "Signed QR voucher $displayCode minted for ${offer.merchantName} at ₹${offer.priceInr} (v${offer.version}).",
            relatedId = voucherId,
            timestamp = nowMs,
        )

        _state.update {
            it.copy(
                merchants = updatedMerchants,
                requests = updatedRequests,
                offers = updatedOffers,
                vouchers = listOf(voucher) + it.vouchers,
                auditEvents = listOf(audit) + it.auditEvents,
            )
        }
        return Result.success(voucher)
    }

    fun cancelRequest(requestId: String) = synchronized(lock) {
        _state.update { cur ->
            val updated = cur.requests.map { r ->
                if (r.id == requestId && r.status != DealRequestStatus.ACCEPTED) {
                    r.copy(status = DealRequestStatus.CANCELLED)
                } else r
            }
            val audit = MarketplaceAuditEvent(
                id = "aud_${UUID.randomUUID().toString().take(8)}",
                actorRole = UserRole.SHOPPER,
                action = "Deal request cancelled",
                detail = "Request $requestId closed by shopper.",
                relatedId = requestId,
            )
            cur.copy(requests = updated, auditEvents = listOf(audit) + cur.auditEvents)
        }
    }

    /**
     * HAG-02: Atomic merchant QR voucher verification & single-use redemption.
     * Enforces: merchant ownership, HMAC signature integrity, offer version, expiry, and replay block.
     * Records VERIFIED_VISIT separately from PURCHASE_CONFIRMED.
     */
    fun verifyAndRedeemVoucher(
        scannedCodeOrPayload: String,
        scanningMerchantId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): RedemptionVerificationResult = synchronized(lock) {
        val cleaned = scannedCodeOrPayload.trim()
        if (cleaned.isEmpty()) {
            return RedemptionVerificationResult.Failure("Enter or scan a voucher code.")
        }
        val current = _state.value
        val voucher = current.vouchers.find {
            it.signedQrPayload.equals(cleaned, ignoreCase = false) ||
                it.displayCode.equals(cleaned, ignoreCase = true) ||
                it.voucherId.equals(cleaned, ignoreCase = true)
        } ?: return RedemptionVerificationResult.Failure("Voucher not found or invalid signature.")

        // Verify cryptographic signature if full QR payload was scanned
        if (cleaned.startsWith("HGL1|") && !cryptoEngine.verifyPayload(voucher, cleaned)) {
            logAudit(UserRole.MERCHANT, "Tampered QR blocked", "Invalid HMAC signature rejected for ${voucher.displayCode}.", voucher.voucherId)
            return RedemptionVerificationResult.Failure("Invalid cryptographic signature. Redemption blocked.")
        }
        if (voucher.merchantId != scanningMerchantId) {
            logAudit(UserRole.MERCHANT, "Unauthorised scan blocked", "Merchant $scanningMerchantId attempted voucher owned by ${voucher.merchantId}.", voucher.voucherId)
            return RedemptionVerificationResult.Failure("This voucher belongs to ${voucher.merchantName}, not the active merchant account.")
        }
        if (voucher.status == VoucherStatus.REDEEMED) {
            logAudit(UserRole.MERCHANT, "Replay attack blocked", "Duplicate scan blocked for already-redeemed ${voucher.displayCode}.", voucher.voucherId)
            return RedemptionVerificationResult.Failure("Already redeemed. Duplicate scans are blocked.")
        }
        if (voucher.status == VoucherStatus.REVOKED) {
            return RedemptionVerificationResult.Failure("This voucher has been revoked.")
        }
        if (voucher.isExpired(nowMs)) {
            _state.update { s ->
                s.copy(vouchers = s.vouchers.map { if (it.voucherId == voucher.voucherId) it.copy(status = VoucherStatus.EXPIRED) else it })
            }
            return RedemptionVerificationResult.Failure("Voucher expired before redemption.")
        }

        val redeemed = voucher.copy(
            status = VoucherStatus.REDEEMED,
            conversionStage = ConversionStage.VERIFIED_VISIT,
            redeemedAt = nowMs,
            redeemedByMerchantId = scanningMerchantId,
        )
        val audit = MarketplaceAuditEvent(
            id = "aud_${UUID.randomUUID().toString().take(8)}",
            actorRole = UserRole.MERCHANT,
            action = "Voucher redeemed (Verified Visit)",
            detail = "${voucher.merchantName} redeemed ${voucher.displayCode} (v${voucher.acceptedOfferVersion}). Payment not yet recorded.",
            relatedId = voucher.voucherId,
            timestamp = nowMs,
        )
        _state.update { s ->
            s.copy(
                vouchers = s.vouchers.map { if (it.voucherId == voucher.voucherId) redeemed else it },
                auditEvents = listOf(audit) + s.auditEvents,
            )
        }
        return RedemptionVerificationResult.Success(
            voucher = redeemed,
            message = "Verified visit recorded for ${voucher.displayCode}. Confirm purchase receipt separately if payment completed.",
        )
    }

    /**
     * Records confirmed purchase value separately from the QR scan event.
     */
    fun confirmVoucherPurchase(
        voucherId: String,
        confirmedAmountInr: Int,
        merchantId: String,
    ): Result<RedemptionVoucher> = synchronized(lock) {
        if (confirmedAmountInr <= 0) {
            return Result.failure(IllegalArgumentException("Enter a valid purchase amount in ₹."))
        }
        val current = _state.value
        val voucher = current.vouchers.find { it.voucherId == voucherId }
            ?: return Result.failure(IllegalArgumentException("Voucher not found."))
        if (voucher.merchantId != merchantId) {
            return Result.failure(IllegalStateException("Only the owning merchant can confirm purchase value."))
        }
        if (voucher.status != VoucherStatus.REDEEMED) {
            return Result.failure(IllegalStateException("Redeem the QR voucher before confirming purchase."))
        }
        val updated = voucher.copy(
            conversionStage = ConversionStage.PURCHASE_CONFIRMED,
            purchaseConfirmedAmountInr = confirmedAmountInr,
        )
        val audit = MarketplaceAuditEvent(
            id = "aud_${UUID.randomUUID().toString().take(8)}",
            actorRole = UserRole.MERCHANT,
            action = "Purchase confirmed",
            detail = "Receipt amount ₹$confirmedAmountInr recorded separately for ${voucher.displayCode}.",
            relatedId = voucherId,
        )
        _state.update { s ->
            s.copy(
                vouchers = s.vouchers.map { if (it.voucherId == voucherId) updated else it },
                auditEvents = listOf(audit) + s.auditEvents,
            )
        }
        return Result.success(updated)
    }

    /**
     * HAG-03: Update Merchant confidential negotiation rules.
     */
    fun updateMerchantPolicy(updated: MerchantNegotiationPolicy) = synchronized(lock) {
        val safeMin = updated.minAcceptablePriceInr.coerceIn(1, updated.standardPriceInr)
        val sanitized = updated.copy(
            minAcceptablePriceInr = safeMin,
            availableQty = updated.availableQty.coerceAtLeast(0),
            dailyDealLimit = updated.dailyDealLimit.coerceAtLeast(1),
            offerExpiryMinutes = updated.offerExpiryMinutes.coerceIn(15, 720),
        )
        privateMerchantPolicies[sanitized.merchantId] = sanitized
        _state.update { s ->
            val updatedMerchants = s.merchants.map { m ->
                if (m.merchantId == sanitized.merchantId) {
                    m.copy(
                        standardPriceInr = sanitized.standardPriceInr,
                        availableQty = sanitized.availableQty,
                        hours = sanitized.businessHours,
                        standardPackageName = sanitized.standardPackageName,
                    )
                } else {
                    m
                }
            }
            val audit = MarketplaceAuditEvent(
                id = "aud_${UUID.randomUUID().toString().take(8)}",
                actorRole = UserRole.MERCHANT,
                action = "Merchant rules updated",
                detail = "Updated confidential policy & capacity for ${sanitized.merchantId} (auto-negotiation: ${if (sanitized.autoNegotiationAuthorized) "ON" else "OFF"}).",
                relatedId = sanitized.merchantId,
            )
            s.copy(merchants = updatedMerchants, auditEvents = listOf(audit) + s.auditEvents)
        }
    }

    // HAG-04: Opt-In Alerts
    fun toggleAlertEnabled(alertId: String) {
        _state.update { s ->
            s.copy(alertSubscriptions = s.alertSubscriptions.map { if (it.id == alertId) it.copy(enabled = !it.enabled) else it })
        }
    }

    fun addAlertSubscription(type: AlertTargetType, label: String, maxPerDay: Int = 2) {
        val clean = label.trim()
        if (clean.isEmpty()) return
        _state.update { s ->
            if (s.alertSubscriptions.any { it.targetLabel.equals(clean, ignoreCase = true) }) return@update s
            val sub = AlertSubscription(
                id = "alert_${UUID.randomUUID().toString().take(8)}",
                targetType = type,
                targetLabel = clean,
                enabled = true,
                maxAlertsPerDay = maxPerDay.coerceIn(1, 5),
            )
            s.copy(alertSubscriptions = listOf(sub) + s.alertSubscriptions)
        }
    }

    fun unsubscribeAlert(alertId: String) {
        _state.update { s -> s.copy(alertSubscriptions = s.alertSubscriptions.filterNot { it.id == alertId }) }
    }

    // HAG-05: Group Plans & Voting
    fun castGroupVote(groupPlanId: String, memberName: String, optionId: String) {
        _state.update { s ->
            s.copy(
                groupPlans = s.groupPlans.map { gp ->
                    if (gp.id == groupPlanId && gp.options.any { it.id == optionId }) {
                        gp.copy(votesByMember = gp.votesByMember + (memberName to optionId))
                    } else gp
                },
            )
        }
    }

    fun approveGroupPlanOption(groupPlanId: String, optionId: String) {
        _state.update { s ->
            val updated = s.groupPlans.map { gp ->
                if (gp.id == groupPlanId) gp.copy(organiserApprovedOptionId = optionId) else gp
            }
            val audit = MarketplaceAuditEvent(
                id = "aud_${UUID.randomUUID().toString().take(8)}",
                actorRole = UserRole.SHOPPER,
                action = "Organiser approved group choice",
                detail = "Selected option $optionId before broadcasting group deal request.",
                relatedId = groupPlanId,
            )
            s.copy(groupPlans = updated, auditEvents = listOf(audit) + s.auditEvents)
        }
    }

    // HAG-07: Verified Reviews (Strictly gated by verified offer redemption)
    fun submitVerifiedReview(
        voucherId: String,
        rating: Int,
        comment: String,
        authorLabel: String = "Verified Shopper",
    ): Result<VerifiedReview> = synchronized(lock) {
        val current = _state.value
        val voucher = current.vouchers.find { it.voucherId == voucherId }
            ?: return Result.failure(IllegalArgumentException("Qualifying voucher not found."))
        if (voucher.status != VoucherStatus.REDEEMED) {
            return Result.failure(IllegalStateException("Reviews open only after a verified voucher redemption."))
        }
        if (current.reviews.any { it.voucherId == voucherId }) {
            return Result.failure(IllegalStateException("A review has already been submitted for this redemption."))
        }
        val cleanComment = comment.trim()
        if (cleanComment.length < 4) {
            return Result.failure(IllegalArgumentException("Please write a brief review."))
        }
        val review = VerifiedReview(
            id = "rev_${UUID.randomUUID().toString().take(8)}",
            voucherId = voucherId,
            merchantId = voucher.merchantId,
            merchantName = voucher.merchantName,
            authorLabel = authorLabel,
            rating = rating.coerceIn(1, 5),
            comment = cleanComment,
            isVerifiedRedemption = true,
            isVerifiedPurchase = voucher.conversionStage == ConversionStage.PURCHASE_CONFIRMED,
        )
        val audit = MarketplaceAuditEvent(
            id = "aud_${UUID.randomUUID().toString().take(8)}",
            actorRole = UserRole.SHOPPER,
            action = "Verified redemption review posted",
            detail = "${rating}★ review tied to redeemed voucher ${voucher.displayCode}.",
            relatedId = review.id,
        )
        _state.update { s ->
            s.copy(
                reviews = listOf(review) + s.reviews,
                auditEvents = listOf(audit) + s.auditEvents,
            )
        }
        return Result.success(review)
    }

    fun replyToReview(reviewId: String, merchantId: String, reply: String) = synchronized(lock) {
        val clean = reply.trim()
        if (clean.isEmpty()) return@synchronized
        _state.update { s ->
            s.copy(
                reviews = s.reviews.map { r ->
                    if (r.id == reviewId && r.merchantId == merchantId) r.copy(merchantReply = clean) else r
                },
            )
        }
    }

    fun flagReview(reviewId: String) {
        _state.update { s ->
            s.copy(reviews = s.reviews.map { r -> if (r.id == reviewId) r.copy(isFlagged = !r.isFlagged) else r })
        }
    }

    fun computeMerchantAnalytics(merchantId: String): MerchantAnalytics {
        val s = _state.value
        val incoming = s.requests.count { merchantId in it.matchedMerchantIds }
        val responses = s.offers.filter { it.merchantId == merchantId && it.sender == OfferSender.MERCHANT }
            .map { it.requestId }.distinct().size
        val accepted = s.vouchers.count { it.merchantId == merchantId }
        val redeemed = s.vouchers.count { it.merchantId == merchantId && it.status == VoucherStatus.REDEEMED }
        val purchased = s.vouchers.count { it.merchantId == merchantId && it.conversionStage == ConversionStage.PURCHASE_CONFIRMED }
        return MerchantAnalytics(merchantId, incoming, responses, accepted, redeemed, purchased)
    }

    fun computeNorthStarMetrics(): MarketplaceNorthStarMetrics {
        val s = _state.value
        return HagglerNegotiationEngine.computeNorthStarMetrics(s.requests, s.offers, s.vouchers)
    }

    private fun logAudit(role: UserRole, action: String, detail: String, relatedId: String?) {
        val ev = MarketplaceAuditEvent(
            id = "aud_${UUID.randomUUID().toString().take(8)}",
            actorRole = role,
            action = action,
            detail = detail,
            relatedId = relatedId,
        )
        _state.update { it.copy(auditEvents = listOf(ev) + it.auditEvents) }
    }
}
