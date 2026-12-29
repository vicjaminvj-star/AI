package com.example.haggler

import androidx.annotation.DrawableRes

/**
 * Primary marketplace role used across Haggler Shopper -> Merchant -> Admin architecture.
 */
enum class UserRole(val label: String) {
    SHOPPER("Shopper"),
    MERCHANT("Merchant"),
    ADMIN("Admin"),
}

enum class DealLanguage(val label: String, val code: String) {
    ENGLISH("English", "en"),
    HINGLISH("Hinglish", "hi-en"),
    HINDI("Hindi", "hi"),
}

enum class DealCategory(val label: String) {
    CAFE("Café & Coffee"),
    DINING("Dining"),
    BAKERY("Bakery"),
    SHOPPING("Shopping"),
    WELLNESS("Wellness"),
}

enum class DealRequestStatus(val label: String) {
    DRAFT_AWAITING_CONFIRMATION("Confirm details"),
    OPEN("Waiting for offers"),
    OFFERS_RECEIVED("Offers received"),
    ACCEPTED("Deal accepted"),
    CANCELLED("Cancelled"),
    EXPIRED("Expired"),
}

enum class OfferStatus(val label: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    COUNTERED("Counteroffer"),
    DECLINED("Declined"),
    SUPERSEDED("Superseded"),
    EXPIRED("Expired"),
}

enum class OfferSender(val label: String) {
    MERCHANT("Merchant"),
    SHOPPER("Shopper"),
}

enum class VoucherStatus(val label: String) {
    ACTIVE("Ready to redeem"),
    REDEEMED("Redeemed"),
    EXPIRED("Expired"),
    REVOKED("Revoked"),
}

/**
 * Tracks commercial lifecycle separately so a QR scan alone is never mistaken for proof of payment.
 */
enum class ConversionStage(val label: String) {
    ACCEPTED_OFFER("Accepted offer"),
    VERIFIED_VISIT("Verified visit"),
    PURCHASE_CONFIRMED("Purchase confirmed"),
}

enum class AutoNegotiationDecision {
    AUTO_ACCEPT,
    AUTO_COUNTER,
    REQUIRES_MANUAL_REVIEW,
}

enum class AlertTargetType(val label: String) {
    CATEGORY("Category"),
    BUSINESS("Business"),
}

/**
 * Extracted structured demand from natural-language text (EN / Hinglish / Hindi).
 * Original request text is preserved verbatim so translation never alters commercial values.
 */
data class ParsedDealIntent(
    val originalText: String,
    val category: DealCategory,
    val quantity: Int,
    val totalBudgetInr: Int,
    val preferredTimeWindow: String,
    val radiusKm: Double,
    val preferences: List<String>,
    val expiryMinutes: Int,
    val language: DealLanguage,
    val confidence: Float,
    val needsClarification: Boolean = false,
    val clarificationNote: String? = null,
)

/**
 * Customer-initiated purchase intent distributed only after explicit shopper confirmation.
 */
data class DealRequest(
    val id: String,
    val shopperId: String,
    val originalText: String,
    val intent: ParsedDealIntent,
    val status: DealRequestStatus,
    val matchedMerchantIds: List<String>,
    val acceptedOfferId: String? = null,
    val groupPlanId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val expiresAt: Long = createdAt + intent.expiryMinutes * 60_000L,
) {
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        nowMs > expiresAt && status != DealRequestStatus.ACCEPTED && status != DealRequestStatus.CANCELLED
}

/**
 * Public shopper-facing storefront profile.
 * SECURITY: Strictly omits confidential merchant floor prices and internal policy limits.
 */
data class MerchantPublicProfile(
    val merchantId: String,
    val name: String,
    val category: DealCategory,
    val distanceKm: Double,
    val hours: String,
    val standardPackageName: String,
    val standardPriceInr: Int,
    val availableQty: Int,
    val rating: Double,
    val verifiedReviewCount: Int,
    @DrawableRes val imageResId: Int,
    val isParticipating: Boolean = true,
    val isSampleDemo: Boolean = true,
) {
    val distanceLabel: String
        get() = String.format(java.util.Locale.US, "%.1f km", distanceKm)
}

/**
 * Confidential merchant-only negotiation rules enforced deterministically server-side / engine-side.
 * NEVER expose minAcceptablePriceInr to shopper UI models or API responses.
 */
data class MerchantNegotiationPolicy(
    val merchantId: String,
    val businessHours: String,
    val standardPackageName: String,
    val standardPriceInr: Int,
    val minAcceptablePriceInr: Int,
    val availableQty: Int,
    val dailyDealLimit: Int,
    val dealsUsedToday: Int,
    val offerExpiryMinutes: Int,
    val isNegotiationOpen: Boolean,
    val autoNegotiationAuthorized: Boolean,
    val groupPackageSummary: String,
) {
    val remainingDailyCapacity: Int
        get() = (dailyDealLimit - dealsUsedToday).coerceAtLeast(0)
}

data class NegotiationEvaluation(
    val decision: AutoNegotiationDecision,
    val proposedPriceInr: Int?,
    val rationale: String,
    val inclusions: String,
)

/**
 * Immutable versioned offer within a request <-> merchant negotiation thread.
 * Contains zero confidential merchant configuration values.
 */
data class VersionedOffer(
    val id: String,
    val requestId: String,
    val threadId: String,
    val merchantId: String,
    val merchantName: String,
    val merchantDistanceKm: Double,
    val version: Int,
    val sender: OfferSender,
    val priceInr: Int,
    val standardPriceInr: Int,
    val inclusions: String,
    val conditions: String,
    val availabilityNote: String,
    val status: OfferStatus,
    val validUntil: Long,
    val isRuleBasedAutoOffer: Boolean = false,
    val isSampleDemo: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val savingsVsStandardInr: Int
        get() = (standardPriceInr - priceInr).coerceAtLeast(0)

    val distanceLabel: String
        get() = String.format(java.util.Locale.US, "%.1f km", merchantDistanceKm)

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        nowMs > validUntil && status != OfferStatus.ACCEPTED
}

/**
 * Signed single-use redemption voucher. Contains zero personal data inside the QR payload.
 */
data class RedemptionVoucher(
    val voucherId: String,
    val displayCode: String,
    val requestId: String,
    val offerId: String,
    val acceptedOfferVersion: Int,
    val merchantId: String,
    val merchantName: String,
    val agreedPriceInr: Int,
    val inclusions: String,
    val conditions: String,
    val issuedAt: Long,
    val expiresAt: Long,
    val hmacSignatureHex: String,
    val signedQrPayload: String,
    val status: VoucherStatus = VoucherStatus.ACTIVE,
    val conversionStage: ConversionStage = ConversionStage.ACCEPTED_OFFER,
    val redeemedAt: Long? = null,
    val redeemedByMerchantId: String? = null,
    val purchaseConfirmedAmountInr: Int? = null,
    val isSampleDemo: Boolean = true,
) {
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        nowMs > expiresAt && status == VoucherStatus.ACTIVE
}

sealed interface RedemptionVerificationResult {
    data class Success(val voucher: RedemptionVoucher, val message: String) : RedemptionVerificationResult
    data class Failure(val reason: String) : RedemptionVerificationResult
}

data class MerchantAnalytics(
    val merchantId: String,
    val incomingRequests: Int,
    val responsesSent: Int,
    val acceptedOffers: Int,
    val verifiedRedemptions: Int,
    val confirmedPurchases: Int,
) {
    val responseRatePct: Int
        get() = if (incomingRequests == 0) 0 else ((responsesSent * 100) / incomingRequests).coerceIn(0, 100)
    val acceptanceRatePct: Int
        get() = if (responsesSent == 0) 0 else ((acceptedOffers * 100) / responsesSent).coerceIn(0, 100)
    val redemptionRatePct: Int
        get() = if (acceptedOffers == 0) 0 else ((verifiedRedemptions * 100) / acceptedOffers).coerceIn(0, 100)
}

data class MarketplaceNorthStarMetrics(
    val verifiedDealRedemptions: Int,
    val totalRequests: Int,
    val totalOffersSent: Int,
    val acceptedDeals: Int,
    val confirmedPurchases: Int,
    val confirmedPurchaseValueInr: Int,
    val merchantResponseRatePct: Int,
    val requestToAcceptanceRatePct: Int,
    val acceptanceToRedemptionRatePct: Int,
)

/**
 * HAG-04: Opt-in alerts with quiet hours, frequency limits, and instant unsubscribe.
 */
data class AlertSubscription(
    val id: String,
    val targetType: AlertTargetType,
    val targetLabel: String,
    val enabled: Boolean = true,
    val quietHoursStartHour: Int = 22,
    val quietHoursEndHour: Int = 8,
    val maxAlertsPerDay: Int = 2,
) {
    fun isQuietHour(hourOfDay: Int): Boolean {
        val h = ((hourOfDay % 24) + 24) % 24
        return if (quietHoursStartHour <= quietHoursEndHour) {
            h in quietHoursStartHour until quietHoursEndHour
        } else {
            h >= quietHoursStartHour || h < quietHoursEndHour
        }
    }
}

/**
 * HAG-05: Group Plans & Voting — never commits participants without organiser approval.
 */
data class GroupVoteOption(
    val id: String,
    val label: String,
    val merchantId: String,
    val estimatedTotalInr: Int,
    val summary: String,
)

data class GroupPlan(
    val id: String,
    val title: String,
    val inviteCode: String,
    val groupSize: Int,
    val sharedBudgetInr: Int,
    val timeWindow: String,
    val preferences: List<String>,
    val options: List<GroupVoteOption>,
    val votesByMember: Map<String, String>, // memberName -> optionId
    val organiserApprovedOptionId: String? = null,
    val linkedDealRequestId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun voteCountFor(optionId: String): Int = votesByMember.values.count { it == optionId }

    fun winningOption(): GroupVoteOption? =
        options.maxByOrNull { voteCountFor(it.id) }
}

/**
 * HAG-07: Reviews allowed exclusively after a qualifying verified offer redemption.
 */
data class VerifiedReview(
    val id: String,
    val voucherId: String,
    val merchantId: String,
    val merchantName: String,
    val authorLabel: String,
    val rating: Int,
    val comment: String,
    val isVerifiedRedemption: Boolean = true,
    val isVerifiedPurchase: Boolean = false,
    val merchantReply: String? = null,
    val isFlagged: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

data class MarketplaceAuditEvent(
    val id: String,
    val actorRole: UserRole,
    val action: String,
    val detail: String,
    val relatedId: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
)

enum class HagglerBrainEngineId(
    val title: String,
    val subtitle: String,
    val phaseTag: String,
) {
    INTENT("Intent Engine", "Understands EN, Hindi & Hinglish demand", "HAG-01 / 06"),
    MATCHING("Matching Engine", "Finds eligible verified businesses", "HAG-01"),
    NEGOTIATION("Negotiation Engine", "Manages versioned offers & counters", "HAG-01"),
    MERCHANT_INTEL("Merchant Intelligence", "Enforces confidential floor & capacity", "HAG-03"),
    CONVERSION("Conversion Engine", "Verifies signed QR redemption", "HAG-02"),
    GROUP("Group Intelligence", "Coordinates shared budgets & votes", "HAG-05"),
    MEMORY("Memory Engine", "Learns preferences & opt-in alerts", "HAG-04"),
    TRUST("Trust Engine", "Blocks replays, spam & unverified reviews", "HAG-07"),
}
