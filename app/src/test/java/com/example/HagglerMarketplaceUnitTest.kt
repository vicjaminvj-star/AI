package com.example

import com.example.haggler.AlertSubscription
import com.example.haggler.AlertTargetType
import com.example.haggler.AutoNegotiationDecision
import com.example.haggler.ConversionStage
import com.example.haggler.DealCategory
import com.example.haggler.DealLanguage
import com.example.haggler.HagglerMarketplaceStore
import com.example.haggler.HagglerNegotiationEngine
import com.example.haggler.MerchantNegotiationPolicy
import com.example.haggler.OfferStatus
import com.example.haggler.RedemptionVerificationResult
import com.example.haggler.VoucherCryptoEngine
import com.example.haggler.VoucherStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HagglerMarketplaceUnitTest {

    @Test
    fun extractsEnglishHinglishAndHindiIntentsVerbatim() {
        val en = HagglerNegotiationEngine.extractDealIntent("Coffee for four under ₹600 this evening.")
        assertEquals(DealLanguage.ENGLISH, en.language)
        assertEquals(DealCategory.CAFE, en.category)
        assertEquals(4, en.quantity)
        assertEquals(600, en.totalBudgetInr)
        assertEquals("6–8 PM", en.preferredTimeWindow)
        assertEquals("Coffee for four under ₹600 this evening.", en.originalText)

        val hinglish = HagglerNegotiationEngine.extractDealIntent("4 logon ke liye chai 300 ke andar sham ko")
        assertEquals(DealLanguage.HINGLISH, hinglish.language)
        assertEquals(4, hinglish.quantity)
        assertEquals(300, hinglish.totalBudgetInr)
        assertEquals("6–8 PM", hinglish.preferredTimeWindow)

        val hindi = HagglerNegotiationEngine.extractDealIntent("चार लोगों के लिए कॉफी 600 रुपये तक")
        assertEquals(DealLanguage.HINDI, hindi.language)
        assertEquals(4, hindi.quantity)
        assertEquals(600, hindi.totalBudgetInr)
    }

    @Test
    fun merchantPolicyEnforcesConfidentialFloorAndAutoAuth() {
        val policy = MerchantNegotiationPolicy(
            merchantId = "brewlane_cafe",
            businessHours = "08:00–21:00",
            standardPackageName = "Group Set",
            standardPriceInr = 800,
            minAcceptablePriceInr = 550,
            availableQty = 5,
            dailyDealLimit = 4,
            dealsUsedToday = 1,
            offerExpiryMinutes = 60,
            isNegotiationOpen = true,
            autoNegotiationAuthorized = true,
            groupPackageSummary = "4 coffees + cookies",
        )

        val acceptEval = HagglerNegotiationEngine.evaluatePolicyForRequest(600, 4, policy)
        assertEquals(AutoNegotiationDecision.AUTO_ACCEPT, acceptEval.decision)
        assertEquals(600, acceptEval.proposedPriceInr)

        val counterEval = HagglerNegotiationEngine.evaluatePolicyForRequest(450, 4, policy)
        assertEquals(AutoNegotiationDecision.AUTO_COUNTER, counterEval.decision)
        assertTrue((counterEval.proposedPriceInr ?: 0) >= policy.minAcceptablePriceInr)

        val manualEval = HagglerNegotiationEngine.evaluatePolicyForRequest(
            600,
            4,
            policy.copy(autoNegotiationAuthorized = false),
        )
        assertEquals(AutoNegotiationDecision.REQUIRES_MANUAL_REVIEW, manualEval.decision)
    }

    @Test
    fun idempotentAcceptAndReplayProofSignedQrRedemption() {
        val store = HagglerMarketplaceStore(VoucherCryptoEngine(ByteArray(32) { 7 }))
        val initialOffer = store.state.value.offers.first { it.merchantId == "brewlane_cafe" }

        // Accepting twice must return the exact same voucher (idempotent)
        val v1 = store.acceptOfferIdempotent(initialOffer.id).getOrThrow()
        val v2 = store.acceptOfferIdempotent(initialOffer.id).getOrThrow()
        assertEquals(v1.voucherId, v2.voucherId)
        assertEquals(ConversionStage.ACCEPTED_OFFER, v1.conversionStage)
        assertTrue(v1.signedQrPayload.startsWith("HGL1|"))
        assertFalse(v1.signedQrPayload.contains("shopper"))

        // Tampered payload rejected
        val tampered = v1.signedQrPayload.dropLast(1) + if (v1.signedQrPayload.last() == 'A') "B" else "A"
        val tamperRes = store.verifyAndRedeemVoucher(tampered, "brewlane_cafe")
        assertTrue(tamperRes is RedemptionVerificationResult.Failure)

        // Wrong merchant rejected (ownership enforcement)
        val wrongOwner = store.verifyAndRedeemVoucher(v1.signedQrPayload, "daily_bean")
        assertTrue(wrongOwner is RedemptionVerificationResult.Failure)

        // Verified review blocked before redemption
        assertTrue(store.submitVerifiedReview(v1.voucherId, 5, "Great coffee!").isFailure)

        // Valid redemption records VERIFIED_VISIT (not PURCHASE_CONFIRMED)
        val okRes = store.verifyAndRedeemVoucher(v1.signedQrPayload, "brewlane_cafe")
        assertTrue(okRes is RedemptionVerificationResult.Success)
        val redeemed = (okRes as RedemptionVerificationResult.Success).voucher
        assertEquals(VoucherStatus.REDEEMED, redeemed.status)
        assertEquals(ConversionStage.VERIFIED_VISIT, redeemed.conversionStage)

        // Replay attack blocked
        val replay = store.verifyAndRedeemVoucher(v1.signedQrPayload, "brewlane_cafe")
        assertTrue(replay is RedemptionVerificationResult.Failure)

        // Separate purchase confirmation updates conversion stage
        val purchased = store.confirmVoucherPurchase(v1.voucherId, 549, "brewlane_cafe").getOrThrow()
        assertEquals(ConversionStage.PURCHASE_CONFIRMED, purchased.conversionStage)
        assertEquals(549, purchased.purchaseConfirmedAmountInr)

        // Verified review succeeds once, duplicate blocked
        val rev = store.submitVerifiedReview(v1.voucherId, 5, "Warm cookies and fast pickup.").getOrThrow()
        assertTrue(rev.isVerifiedRedemption)
        assertTrue(rev.isVerifiedPurchase)
        assertTrue(store.submitVerifiedReview(v1.voucherId, 4, "Duplicate review attempt").isFailure)
    }

    @Test
    fun rateLimitQuietHoursAndMerchantMinimumNeverLeaked() {
        val now = 1_000_000L
        val fiveRecent = List(5) { now - it * 1_000L }
        assertTrue(HagglerNegotiationEngine.isRateLimited(fiveRecent, now))
        assertFalse(HagglerNegotiationEngine.isRateLimited(listOf(now - 70_000L), now))

        val alert = AlertSubscription("a1", AlertTargetType.CATEGORY, "Café", true, 22, 8, 2)
        assertTrue(alert.isQuietHour(23))
        assertTrue(alert.isQuietHour(6))
        assertFalse(alert.isQuietHour(14))

        val store = HagglerMarketplaceStore()
        val intent = store.prepareDealDraft("Artisan pastries for 3 under ₹550")
        val req = store.confirmAndBroadcastRequest(intent).getOrThrow()
        assertNotNull(req.id)

        // Confirm merchant can manually counteroffer with version increment
        val reply = store.submitMerchantResponse(
            requestId = req.id,
            merchantId = "greenfield_bakery",
            status = OfferStatus.COUNTERED,
            priceInr = 580,
            inclusions = "6 pastries + dip",
            conditions = "Valid today · Sample offer",
        ).getOrThrow()
        assertEquals(1, reply.version)
        assertFalse(reply.conditions.contains("490")) // confidential floor never leaked
    }
}
