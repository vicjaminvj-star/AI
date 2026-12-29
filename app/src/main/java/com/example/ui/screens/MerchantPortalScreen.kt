package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.haggler.AutoNegotiationDecision
import com.example.haggler.ConversionStage
import com.example.haggler.DealRequestStatus
import com.example.haggler.HagglerMarketplaceState
import com.example.haggler.HagglerNegotiationEngine
import com.example.haggler.MerchantAnalytics
import com.example.haggler.MerchantNegotiationPolicy
import com.example.haggler.OfferStatus
import com.example.haggler.RedemptionVerificationResult
import com.example.haggler.RedemptionVoucher
import com.example.haggler.VoucherStatus
import com.example.ui.components.OrganicGlassCard
import com.example.ui.components.OrganicSectionHeader
import com.example.ui.components.glassBorderBrush
import com.example.ui.theme.HagglerTheme
import kotlin.math.roundToInt

/**
 * HAG-03 Merchant Intelligence & HAG-02 Signed QR Voucher Scanner Portal.
 * Enforces owner-scoped access and strictly keeps confidential minimum prices private.
 */
@Composable
fun MerchantPortalScreen(
    state: HagglerMarketplaceState,
    policy: MerchantNegotiationPolicy?,
    analytics: MerchantAnalytics,
    lastVerification: RedemptionVerificationResult?,
    onSelectMerchant: (String) -> Unit,
    onRespondToRequest: (requestId: String, status: OfferStatus, priceInr: Int, inclusions: String, conditions: String) -> Unit,
    onVerifyVoucherCode: (String) -> Unit,
    onConfirmPurchase: (voucherId: String, amountInr: Int) -> Unit,
    onUpdatePolicy: (MerchantNegotiationPolicy) -> Unit,
    onReplyReview: (reviewId: String, reply: String) -> Unit,
    onSwitchToShopper: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors
    var selectedTab by remember { mutableIntStateOf(0) }
    var voucherInput by remember { mutableStateOf("") }
    var purchaseAmountInput by remember { mutableStateOf("") }
    var respondRequestId by remember { mutableStateOf<String?>(null) }
    var respondInitialPrice by remember { mutableStateOf("580") }
    var replyReviewId by remember { mutableStateOf<String?>(null) }

    val activeMerchant = state.merchants.find { it.merchantId == state.activeMerchantId } ?: state.merchants.firstOrNull()
    val merchantName = activeMerchant?.name ?: "Merchant"
    val tabs = listOf("Requests", "QR Scanner", "Rules & Sim", "Reviews")

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Merchant Portal",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-0.5).sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Demo storefront · Owner controls confidential rules",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = onSwitchToShopper,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, glassBorderBrush(colors)),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Shopper view", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Active Merchant Storefront Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.merchants.forEach { m ->
                    val active = m.merchantId == state.activeMerchantId
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) colors.rewardsGold.copy(alpha = 0.22f) else colors.glassPillBackground,
                        border = BorderStroke(1.dp, if (active) colors.rewardsGold else colors.cardBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectMerchant(m.merchantId) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Storefront,
                                contentDescription = null,
                                tint = if (active) colors.rewardsGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = m.name,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Merchant KPI Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MerchantKpiCard("Requests", "${analytics.incomingRequests}", modifier = Modifier.weight(1f))
                MerchantKpiCard("Response", "${analytics.responseRatePct}%", modifier = Modifier.weight(1f))
                MerchantKpiCard("Accepted", "${analytics.acceptedOffers}", modifier = Modifier.weight(1f))
                MerchantKpiCard("Redeemed", "${analytics.verifiedRedemptions}", highlight = true, modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Merchant Section Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tabs.forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) colors.primaryBlue else colors.glassPillBackground,
                        border = BorderStroke(1.dp, if (active) colors.primaryBlue else colors.cardBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedTab = idx }
                            .testTag("merchant_tab_$idx"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (selectedTab) {
                0 -> {
                    val incoming = state.requests.filter { state.activeMerchantId in it.matchedMerchantIds }
                    if (incoming.isEmpty()) {
                        OrganicGlassCard(modifier = Modifier.fillMaxWidth(), tinted = true) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text("No incoming requests for $merchantName yet.", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Submit a deal request in Offers to see it arrive here in real time.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        incoming.forEach { req ->
                            val latestInThread = state.offers
                                .filter { it.requestId == req.id && it.merchantId == state.activeMerchantId && it.status != OfferStatus.SUPERSEDED }
                                .maxByOrNull { it.version }
                            OrganicGlassCard(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                                accentBorder = colors.rewardsGold,
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    OrganicSectionHeader(
                                        title = "Incoming demand · ${req.intent.quantity} ppl",
                                        trailingCaption = req.status.label,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(req.originalText, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        text = "Customer budget: ₹${req.intent.totalBudgetInr} · ${req.intent.preferredTimeWindow} · ${req.intent.language.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.rewardsGold,
                                    )
                                    latestInThread?.let { latest ->
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Latest v${latest.version} (${latest.sender.label}): ₹${latest.priceInr} — ${latest.status.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (req.status != DealRequestStatus.ACCEPTED && req.status != DealRequestStatus.CANCELLED) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            Button(
                                                onClick = {
                                                    onRespondToRequest(
                                                        req.id,
                                                        OfferStatus.ACCEPTED,
                                                        req.intent.totalBudgetInr,
                                                        policy?.groupPackageSummary ?: "Standard group package",
                                                        "Accepted at requested budget · Sample demo",
                                                    )
                                                },
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.verifiedGreen,
                                                    contentColor = Color(0xFF0A1410),
                                                ),
                                                modifier = Modifier.weight(1f).height(48.dp),
                                            ) { Text("Accept") }
                                            OutlinedButton(
                                                onClick = {
                                                    respondInitialPrice = (req.intent.totalBudgetInr + 50).toString()
                                                    respondRequestId = req.id
                                                },
                                                shape = RoundedCornerShape(50),
                                                border = BorderStroke(1.dp, colors.cardBorder),
                                                modifier = Modifier.weight(1f).height(48.dp),
                                            ) { Text("Counter", color = MaterialTheme.colorScheme.onSurface) }
                                            TextButton(
                                                onClick = {
                                                    onRespondToRequest(
                                                        req.id,
                                                        OfferStatus.DECLINED,
                                                        0,
                                                        "",
                                                        "Capacity unavailable for requested slot",
                                                    )
                                                },
                                                modifier = Modifier.height(48.dp),
                                            ) { Text("Decline", color = MaterialTheme.colorScheme.error) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // HAG-02 Signed QR Redemption Scanner / Validator
                    OrganicGlassCard(modifier = Modifier.fillMaxWidth(), accentBorder = colors.verifiedGreen) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            OrganicSectionHeader(
                                title = "Secure QR verification",
                                trailingCaption = "Owner: $merchantName",
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Paste a display code (e.g. HGL-XXXX-XXXX) or full HMAC-signed QR token to validate ownership, offer version, expiry, and prevent duplicate redemptions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = voucherInput,
                                onValueChange = { voucherInput = it },
                                label = { Text("Voucher code or HGL1|... token") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("merchant_voucher_input"),
                                shape = RoundedCornerShape(14.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            // Quick-tap chips for active demo vouchers so testing is effortless
                            val activeVouchers = state.vouchers.take(3)
                            if (activeVouchers.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    activeVouchers.forEach { v ->
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = colors.glassPillBackground,
                                            border = BorderStroke(0.8.dp, colors.cardBorder),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(50))
                                                .clickable { voucherInput = v.signedQrPayload },
                                        ) {
                                            Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "${v.displayCode} (${v.status.label})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            Button(
                                onClick = { onVerifyVoucherCode(voucherInput) },
                                enabled = voucherInput.isNotBlank(),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primaryBlue,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("verify_qr_button"),
                            ) {
                                Icon(Icons.Outlined.QrCodeScanner, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Verify & redeem voucher")
                            }

                            lastVerification?.let { res ->
                                Spacer(modifier = Modifier.height(12.dp))
                                val ok = res is RedemptionVerificationResult.Success
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = (if (ok) colors.verifiedGreen else MaterialTheme.colorScheme.error).copy(alpha = 0.14f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.Shield,
                                            contentDescription = null,
                                            tint = if (ok) colors.verifiedGreen else MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = when (res) {
                                                is RedemptionVerificationResult.Success -> res.message
                                                is RedemptionVerificationResult.Failure -> res.reason
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Separate Purchase Confirmation stage (QR scan != proof of payment)
                    val awaitingPurchase = state.vouchers.filter {
                        it.merchantId == state.activeMerchantId &&
                            it.status == VoucherStatus.REDEEMED &&
                            it.conversionStage == ConversionStage.VERIFIED_VISIT
                    }
                    if (awaitingPurchase.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        awaitingPurchase.forEach { v ->
                            OrganicGlassCard(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), tinted = true) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    OrganicSectionHeader(
                                        title = "Confirm purchase separately",
                                        trailingCaption = v.displayCode,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Verified visit recorded. Enter actual bill amount only after payment completes.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = purchaseAmountInput.ifEmpty { v.agreedPriceInr.toString() },
                                            onValueChange = { purchaseAmountInput = it.filter { ch -> ch.isDigit() } },
                                            label = { Text("Bill ₹") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Button(
                                            onClick = {
                                                val amt = purchaseAmountInput.toIntOrNull() ?: v.agreedPriceInr
                                                onConfirmPurchase(v.voucherId, amt)
                                                purchaseAmountInput = ""
                                            },
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.verifiedGreen,
                                                contentColor = Color(0xFF0A1410),
                                            ),
                                            modifier = Modifier.height(48.dp),
                                        ) { Text("Confirm") }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (policy != null) {
                        MerchantPolicyAndSimulationSection(
                            policy = policy,
                            onUpdatePolicy = onUpdatePolicy,
                        )
                    }
                }

                3 -> {
                    val bizReviews = state.reviews.filter { it.merchantId == state.activeMerchantId }
                    if (bizReviews.isEmpty()) {
                        OrganicGlassCard(modifier = Modifier.fillMaxWidth(), tinted = true) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text("No verified redemption reviews yet.", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Reviews appear here only after a shopper completes a verified QR redemption.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        bizReviews.forEach { rev ->
                            OrganicGlassCard(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("${rev.rating}★ · ${rev.authorLabel}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            text = if (rev.isVerifiedPurchase) "Verified purchase" else "Verified redemption",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.verifiedGreen,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                                    if (rev.merchantReply != null) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Owner reply: ${rev.merchantReply}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.rewardsGold,
                                        )
                                    } else {
                                        TextButton(onClick = { replyReviewId = rev.id }) {
                                            Text("Reply to customer")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Merchant Counteroffer Dialog
    respondRequestId?.let { reqId ->
        var priceText by remember(reqId) { mutableStateOf(respondInitialPrice) }
        var inclusions by remember(reqId) { mutableStateOf(policy?.groupPackageSummary ?: "4 coffees + 2 snacks") }
        var conditions by remember(reqId) { mutableStateOf("Valid today 6–8 PM · Sample offer") }
        AlertDialog(
            onDismissRequest = { respondRequestId = null },
            title = { Text("Send counteroffer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Counter price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = inclusions,
                        onValueChange = { inclusions = it },
                        label = { Text("Inclusions") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = conditions,
                        onValueChange = { conditions = it },
                        label = { Text("Conditions & expiry") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val p = priceText.toIntOrNull()
                        if (p != null && p > 0) {
                            onRespondToRequest(reqId, OfferStatus.COUNTERED, p, inclusions, conditions)
                            respondRequestId = null
                        }
                    },
                ) { Text("Send counteroffer") }
            },
            dismissButton = {
                TextButton(onClick = { respondRequestId = null }) { Text("Cancel") }
            },
        )
    }

    // Reply to review dialog
    replyReviewId?.let { revId ->
        var replyText by remember(revId) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { replyReviewId = null },
            title = { Text("Reply to verified review") },
            text = {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = { Text("Your public response") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (replyText.isNotBlank()) {
                            onReplyReview(revId, replyText)
                            replyReviewId = null
                        }
                    },
                ) { Text("Post reply") }
            },
            dismissButton = {
                TextButton(onClick = { replyReviewId = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun MerchantPolicyAndSimulationSection(
    policy: MerchantNegotiationPolicy,
    onUpdatePolicy: (MerchantNegotiationPolicy) -> Unit,
) {
    val colors = HagglerTheme.colors
    var simBudget by remember(policy.merchantId) { mutableFloatStateOf(600f) }
    var simMin by remember(policy.merchantId) { mutableFloatStateOf(policy.minAcceptablePriceInr.toFloat()) }
    var simAuto by remember(policy.merchantId) { mutableStateOf(policy.autoNegotiationAuthorized) }
    var simOpen by remember(policy.merchantId) { mutableStateOf(policy.isNegotiationOpen) }
    var dailyLimit by remember(policy.merchantId) { mutableFloatStateOf(policy.dailyDealLimit.toFloat()) }

    val previewPolicy = policy.copy(
        minAcceptablePriceInr = simMin.roundToInt(),
        autoNegotiationAuthorized = simAuto,
        isNegotiationOpen = simOpen,
        dailyDealLimit = dailyLimit.roundToInt(),
    )
    val eval = HagglerNegotiationEngine.evaluatePolicyForRequest(
        customerBudgetInr = simBudget.roundToInt(),
        quantity = 4,
        policy = previewPolicy,
    )

    OrganicGlassCard(modifier = Modifier.fillMaxWidth(), accentBorder = colors.rewardsGold) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Lock, null, tint = colors.rewardsGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                OrganicSectionHeader(
                    title = "Confidential pricing & rules",
                    trailingCaption = "Hidden from shoppers",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Standard package: ${policy.standardPackageName} · ₹${policy.standardPriceInr}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Confidential minimum floor", style = MaterialTheme.typography.bodySmall)
                Text("₹${simMin.roundToInt()}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.rewardsGold)
            }
            Slider(
                value = simMin,
                onValueChange = { simMin = it },
                valueRange = 250f..policy.standardPriceInr.toFloat(),
                colors = SliderDefaults.colors(thumbColor = colors.rewardsGold, activeTrackColor = colors.rewardsGold),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Daily deal limit (${policy.dealsUsedToday} used)", style = MaterialTheme.typography.bodySmall)
                Text("${dailyLimit.roundToInt()}/day", style = MaterialTheme.typography.labelLarge)
            }
            Slider(
                value = dailyLimit,
                onValueChange = { dailyLimit = it },
                valueRange = 1f..25f,
                colors = SliderDefaults.colors(thumbColor = colors.aiPurple, activeTrackColor = colors.aiPurple),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Accepting negotiations", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                    Text("Hours: ${policy.businessHours} · Stock: ${policy.availableQty}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = simOpen,
                    onCheckedChange = { simOpen = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary, checkedTrackColor = colors.verifiedGreen),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Authorise automatic offers", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                    Text("Obeys minimum floor & capacity deterministically", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = simAuto,
                    onCheckedChange = { simAuto = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary, checkedTrackColor = colors.rewardsGold),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = { onUpdatePolicy(previewPolicy) },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryBlue,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text("Save merchant policy") }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Interactive Negotiation Simulation Card (straight from blueprint section 3)
    OrganicGlassCard(modifier = Modifier.fillMaxWidth(), tinted = true, accentBorder = colors.aiPurple) {
        Column(modifier = Modifier.padding(16.dp)) {
            OrganicSectionHeader(
                title = "Interactive negotiation simulation",
                trailingCaption = "Private preview",
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Simulated customer budget", style = MaterialTheme.typography.bodySmall)
                Text("₹${simBudget.roundToInt()}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            Slider(
                value = simBudget,
                onValueChange = { simBudget = it },
                valueRange = 300f..policy.standardPriceInr.toFloat(),
                colors = SliderDefaults.colors(thumbColor = colors.aiPurple, activeTrackColor = colors.aiPurple),
            )
            Spacer(modifier = Modifier.height(6.dp))
            val resultColor = when (eval.decision) {
                AutoNegotiationDecision.AUTO_ACCEPT -> colors.verifiedGreen
                AutoNegotiationDecision.AUTO_COUNTER -> colors.rewardsGold
                AutoNegotiationDecision.REQUIRES_MANUAL_REVIEW -> colors.aiPurple
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = resultColor.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = when (eval.decision) {
                            AutoNegotiationDecision.AUTO_ACCEPT -> "Brain's proposed response: Accept at ₹${eval.proposedPriceInr}"
                            AutoNegotiationDecision.AUTO_COUNTER -> "Brain's proposed response: Counter at ₹${eval.proposedPriceInr}"
                            AutoNegotiationDecision.REQUIRES_MANUAL_REVIEW -> "Manual merchant review required"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = resultColor,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(eval.rationale, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Simplified simulation. Private minimum is never displayed to shoppers.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MerchantKpiCard(
    label: String,
    value: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors
    OrganicGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        accentBorder = if (highlight) colors.verifiedGreen else null,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (highlight) colors.verifiedGreen else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
