package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.haggler.AlertSubscription
import com.example.haggler.AlertTargetType
import com.example.haggler.ConversionStage
import com.example.haggler.DealRequest
import com.example.haggler.DealRequestStatus
import com.example.haggler.GroupPlan
import com.example.haggler.HagglerMarketplaceState
import com.example.haggler.HagglerNegotiationEngine
import com.example.haggler.OfferSender
import com.example.haggler.OfferStatus
import com.example.haggler.ParsedDealIntent
import com.example.haggler.RedemptionVoucher
import com.example.haggler.VerifiedReview
import com.example.haggler.VersionedOffer
import com.example.haggler.VoucherStatus
import com.example.ui.components.OrganicGlassCard
import com.example.ui.components.OrganicSectionHeader
import com.example.ui.components.SignedQrCodeCanvas
import com.example.ui.components.glassBorderBrush
import com.example.ui.theme.HagglerTheme

/**
 * Shopper-facing Haggler Negotiation Hub:
 * - HAG-01 Request a Deal & Live Offers comparison / counter / accept
 * - HAG-02 Single-use signed QR Redemption Vouchers
 * - HAG-05 Group Plans & Voting
 * - HAG-04 Opt-In Alerts with quiet hours & unsubscribe
 * - HAG-06 Multilingual EN / Hinglish / Hindi demand presets
 * - HAG-07 Verified Redemption Reviews
 */
@Composable
fun DealsMarketplaceScreen(
    state: HagglerMarketplaceState,
    initialTab: Int = 0,
    onPrepareDraft: (String) -> Unit,
    onClearDraft: () -> Unit,
    onConfirmBroadcast: (ParsedDealIntent) -> Unit,
    onCounterOffer: (offerId: String, priceInr: Int, note: String) -> Unit,
    onAcceptOffer: (String) -> Unit,
    onCancelRequest: (String) -> Unit,
    onSwitchToMerchant: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onToggleAlert: (String) -> Unit,
    onAddAlert: (AlertTargetType, String) -> Unit,
    onUnsubscribeAlert: (String) -> Unit,
    onVoteGroup: (String, String, String) -> Unit,
    onApproveGroupOption: (String, String) -> Unit,
    onLaunchGroupDealRequest: (GroupPlan) -> Unit,
    onSubmitVerifiedReview: (voucherId: String, rating: Int, comment: String) -> Unit,
    onVoiceHintClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HagglerTheme.colors
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var requestInput by remember { mutableStateOf("") }
    var counterDialogOffer by remember { mutableStateOf<VersionedOffer?>(null) }
    var reviewDialogVoucher by remember { mutableStateOf<RedemptionVoucher?>(null) }
    var showAddAlertDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        "Live Offers",
        "Vouchers (${state.vouchers.size})",
        "Group",
        "Alerts",
    )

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
                        text = "haggler",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-0.6).sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Don't just find a deal. Ask for one.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = onSwitchToMerchant,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, glassBorderBrush(colors)),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Storefront,
                        contentDescription = null,
                        tint = colors.rewardsGold,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Merchant view",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Horizontal tab strip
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
                            .testTag("deals_tab_$idx"),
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
                0 -> LiveOffersTab(
                    state = state,
                    requestInput = requestInput,
                    onRequestInputChange = { requestInput = it },
                    onPrepareDraft = {
                        if (requestInput.isNotBlank()) onPrepareDraft(requestInput)
                    },
                    onQuickPrompt = { prompt ->
                        requestInput = prompt
                        onPrepareDraft(prompt)
                    },
                    onClearDraft = onClearDraft,
                    onConfirmBroadcast = { confirmed ->
                        onConfirmBroadcast(confirmed)
                        requestInput = ""
                    },
                    onOpenCounter = { counterDialogOffer = it },
                    onAcceptOffer = { offerId ->
                        onAcceptOffer(offerId)
                        selectedTab = 1
                    },
                    onCancelRequest = onCancelRequest,
                    onVoiceHintClick = onVoiceHintClick,
                    onOpenVouchers = { selectedTab = 1 },
                )

                1 -> VouchersTab(
                    vouchers = state.vouchers,
                    reviews = state.reviews,
                    onCopyCode = onCopyText,
                    onWriteReview = { reviewDialogVoucher = it },
                    onSwitchToMerchant = onSwitchToMerchant,
                )

                2 -> GroupPlansTab(
                    groupPlans = state.groupPlans,
                    onVote = onVoteGroup,
                    onApprove = onApproveGroupOption,
                    onLaunchDeal = { gp ->
                        onLaunchGroupDealRequest(gp)
                        selectedTab = 0
                    },
                )

                3 -> AlertsTab(
                    alerts = state.alertSubscriptions,
                    onToggle = onToggleAlert,
                    onUnsubscribe = onUnsubscribeAlert,
                    onOpenAddDialog = { showAddAlertDialog = true },
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Shopper Counteroffer Dialog
    counterDialogOffer?.let { offer ->
        var priceText by remember(offer.id) { mutableStateOf((offer.priceInr - 50).coerceAtLeast(100).toString()) }
        var noteText by remember(offer.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { counterDialogOffer = null },
            title = { Text("Counter ${offer.merchantName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Current offer v${offer.version}: ₹${offer.priceInr} (${offer.inclusions})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Your counter price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Note / preference (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = priceText.toIntOrNull()
                        if (parsed != null && parsed > 0) {
                            onCounterOffer(offer.id, parsed, noteText)
                            counterDialogOffer = null
                        }
                    },
                ) { Text("Send counteroffer") }
            },
            dismissButton = {
                TextButton(onClick = { counterDialogOffer = null }) { Text("Cancel") }
            },
        )
    }

    // Verified Redemption Review Dialog (HAG-07)
    reviewDialogVoucher?.let { voucher ->
        var rating by remember(voucher.voucherId) { mutableIntStateOf(5) }
        var comment by remember(voucher.voucherId) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reviewDialogVoucher = null },
            title = { Text("Review ${voucher.merchantName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (voucher.conversionStage == ConversionStage.PURCHASE_CONFIRMED) {
                            "Verified redemption & confirmed purchase (${voucher.displayCode})"
                        } else {
                            "Verified redemption only — payment not verified (${voucher.displayCode})"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.verifiedGreen,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (star in 1..5) {
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "$star stars",
                                    tint = if (star <= rating) colors.rewardsGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Share how your visit went") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (comment.trim().length >= 4) {
                            onSubmitVerifiedReview(voucher.voucherId, rating, comment.trim())
                            reviewDialogVoucher = null
                        }
                    },
                ) { Text("Submit verified review") }
            },
            dismissButton = {
                TextButton(onClick = { reviewDialogVoucher = null }) { Text("Cancel") }
            },
        )
    }

    // Add Opt-in Alert Dialog (HAG-04)
    if (showAddAlertDialog) {
        var label by remember { mutableStateOf("") }
        var targetType by remember { mutableStateOf(AlertTargetType.CATEGORY) }
        AlertDialog(
            onDismissRequest = { showAddAlertDialog = false },
            title = { Text("Subscribe to alerts") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Quiet hours 10 PM – 8 AM apply automatically. Unsubscribe anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AlertTargetType.entries.forEach { t ->
                            FilterChip(
                                selected = targetType == t,
                                onClick = { targetType = t },
                                label = { Text(t.label) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text(if (targetType == AlertTargetType.CATEGORY) "e.g. Bakery" else "e.g. Garden House Café") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (label.isNotBlank()) {
                            onAddAlert(targetType, label.trim())
                            showAddAlertDialog = false
                        }
                    },
                ) { Text("Subscribe") }
            },
            dismissButton = {
                TextButton(onClick = { showAddAlertDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun LiveOffersTab(
    state: HagglerMarketplaceState,
    requestInput: String,
    onRequestInputChange: (String) -> Unit,
    onPrepareDraft: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    onClearDraft: () -> Unit,
    onConfirmBroadcast: (ParsedDealIntent) -> Unit,
    onOpenCounter: (VersionedOffer) -> Unit,
    onAcceptOffer: (String) -> Unit,
    onCancelRequest: (String) -> Unit,
    onVoiceHintClick: () -> Unit,
    onOpenVouchers: () -> Unit,
) {
    val colors = HagglerTheme.colors

    // HAG-01 Natural Language Request Composer
    OrganicGlassCard(modifier = Modifier.fillMaxWidth(), accentBorder = colors.aiPurple) {
        Column(modifier = Modifier.padding(16.dp)) {
            OrganicSectionHeader(
                title = "Request a deal",
                trailingCaption = "EN · Hinglish · Hindi",
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = requestInput,
                onValueChange = onRequestInputChange,
                placeholder = { Text("Coffee for four under ₹600 this evening") },
                trailingIcon = {
                    IconButton(onClick = onVoiceHintClick) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = "Voice request",
                            tint = colors.aiPurple,
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deal_request_input"),
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "Coffee for four under ₹600 this evening",
                    "4 logon ke liye chai ₹300 ke andar sham ko",
                    "Artisan pastries for 3 under ₹550",
                    "चार लोगों के लिए कॉफी 600 रुपये तक",
                ).forEach { sample ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.glassPillBackground,
                        border = BorderStroke(0.8.dp, colors.cardBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onQuickPrompt(sample) },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = sample,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onPrepareDraft,
                enabled = requestInput.isNotBlank(),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryBlue,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("extract_deal_button"),
            ) {
                Icon(Icons.Outlined.Send, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Review deal request")
            }
        }
    }

    // Confirmation step before distributing (HAG-01 + HAG-06 verbatim preservation)
    state.pendingDraftIntent?.let { draft ->
        Spacer(modifier = Modifier.height(14.dp))
        IntentConfirmationCard(
            draft = draft,
            onCancel = onClearDraft,
            onConfirm = onConfirmBroadcast,
        )
    }

    Spacer(modifier = Modifier.height(18.dp))

    // Active Deal Requests & Merchant Offers
    state.requests.forEach { request ->
        val threadOffers = HagglerNegotiationEngine.rankOffersForShopper(
            offers = state.offers.filter {
                it.requestId == request.id && it.status != OfferStatus.SUPERSEDED
            },
            budgetInr = request.intent.totalBudgetInr,
        )
        val merchantOfferCount = threadOffers.count { it.sender == OfferSender.MERCHANT && it.status != OfferStatus.DECLINED }

        OrganicGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            accentBorder = if (request.status == DealRequestStatus.ACCEPTED) colors.verifiedGreen else colors.rewardsGold,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OrganicSectionHeader(
                        title = "Your deal request",
                        trailingCaption = request.status.label,
                        modifier = Modifier.weight(1f),
                    )
                    if (request.status != DealRequestStatus.ACCEPTED && request.status != DealRequestStatus.CANCELLED) {
                        IconButton(onClick = { onCancelRequest(request.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Cancel request",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = request.originalText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DetailTag("${request.intent.quantity} people")
                    DetailTag("₹${request.intent.totalBudgetInr} budget")
                    DetailTag(request.intent.preferredTimeWindow)
                    DetailTag("Within ${String.format(java.util.Locale.US, "%.0f", request.intent.radiusKm)} km")
                    DetailTag(request.intent.language.label)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "$merchantOfferCount business${if (merchantOfferCount == 1) "" else "es"} responded",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.rewardsGold,
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (threadOffers.isEmpty()) {
                    Text(
                        text = "Awaiting responses from ${request.matchedMerchantIds.size} matched businesses. Switch to Merchant view to accept, counter, or decline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    threadOffers.forEach { offer ->
                        OfferRowCard(
                            offer = offer,
                            requestAccepted = request.status == DealRequestStatus.ACCEPTED,
                            onCounter = { onOpenCounter(offer) },
                            onAccept = { onAcceptOffer(offer.id) },
                            onViewVoucher = onOpenVouchers,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                Text(
                    text = "Sample businesses and offers. No live negotiation or transaction.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                )
            }
        }
    }
}

@Composable
private fun IntentConfirmationCard(
    draft: ParsedDealIntent,
    onCancel: () -> Unit,
    onConfirm: (ParsedDealIntent) -> Unit,
) {
    val colors = HagglerTheme.colors
    var qty by remember(draft.originalText) { mutableIntStateOf(draft.quantity) }
    var budget by remember(draft.originalText) { mutableIntStateOf(draft.totalBudgetInr) }

    OrganicGlassCard(
        modifier = Modifier.fillMaxWidth(),
        tinted = true,
        accentBorder = colors.rewardsGold,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            OrganicSectionHeader(
                title = "Confirm interpreted request",
                trailingCaption = "${draft.language.label} · ${(draft.confidence * 100).toInt()}%",
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Original: \"${draft.originalText}\"",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Quantity", style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (qty > 1) qty-- }) {
                        Icon(Icons.Outlined.Remove, "Decrease quantity", modifier = Modifier.size(18.dp))
                    }
                    Text("$qty", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    IconButton(onClick = { if (qty < 20) qty++ }) {
                        Icon(Icons.Outlined.Add, "Increase quantity", modifier = Modifier.size(18.dp))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Total budget", style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (budget > 100) budget -= 50 }) {
                        Icon(Icons.Outlined.Remove, "Decrease budget", modifier = Modifier.size(18.dp))
                    }
                    Text("₹$budget", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.rewardsGold)
                    IconButton(onClick = { budget += 50 }) {
                        Icon(Icons.Outlined.Add, "Increase budget", modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Category: ${draft.category.label} · ${draft.preferredTimeWindow} · Within ${draft.radiusKm} km · Expires in ${draft.expiryMinutes} min",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            draft.clarificationNote?.let { note ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(note, style = MaterialTheme.typography.labelSmall, color = colors.rewardsGold)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("Edit", color = MaterialTheme.colorScheme.onSurface)
                }
                Button(
                    onClick = {
                        onConfirm(draft.copy(quantity = qty, totalBudgetInr = budget))
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryBlue,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("confirm_broadcast_button"),
                ) {
                    Text("Send to businesses")
                }
            }
        }
    }
}

@Composable
private fun OfferRowCard(
    offer: VersionedOffer,
    requestAccepted: Boolean,
    onCounter: () -> Unit,
    onAccept: () -> Unit,
    onViewVoucher: () -> Unit,
) {
    val colors = HagglerTheme.colors
    val statusColor = when (offer.status) {
        OfferStatus.ACCEPTED -> colors.verifiedGreen
        OfferStatus.COUNTERED -> colors.rewardsGold
        OfferStatus.DECLINED -> MaterialTheme.colorScheme.error
        else -> colors.aiPurple
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.glassPillBackground,
        border = BorderStroke(1.dp, glassBorderBrush(colors, accent = statusColor)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = offer.merchantName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${offer.distanceLabel} · v${offer.version}${if (offer.isRuleBasedAutoOffer) " · Rule-based" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = offer.status.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            if (offer.status != OfferStatus.DECLINED) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "₹${offer.priceInr}",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (offer.savingsVsStandardInr > 0) {
                        Text(
                            text = "Saves ₹${offer.savingsVsStandardInr} vs ₹${offer.standardPriceInr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.verifiedGreen,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                }
                Text(
                    text = offer.inclusions,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = offer.conditions,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (requestAccepted && offer.status == OfferStatus.ACCEPTED) {
                    Button(
                        onClick = onViewVoucher,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.verifiedGreen,
                            contentColor = Color(0xFF0A1410),
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Outlined.QrCode2, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open QR voucher")
                    }
                } else if (!requestAccepted && offer.sender == OfferSender.MERCHANT) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onCounter,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text("Counter", color = MaterialTheme.colorScheme.onSurface)
                        }
                        Button(
                            onClick = onAccept,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryBlue,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                                .testTag("choose_offer_${offer.merchantId}"),
                        ) {
                            Text("Choose offer")
                        }
                    }
                } else if (offer.sender == OfferSender.SHOPPER) {
                    Text(
                        text = "Your counteroffer is awaiting merchant response.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.rewardsGold,
                    )
                }
            }
        }
    }
}

@Composable
private fun VouchersTab(
    vouchers: List<RedemptionVoucher>,
    reviews: List<VerifiedReview>,
    onCopyCode: (String, String) -> Unit,
    onWriteReview: (RedemptionVoucher) -> Unit,
    onSwitchToMerchant: () -> Unit,
) {
    val colors = HagglerTheme.colors
    val clipboard = LocalClipboardManager.current

    if (vouchers.isEmpty()) {
        OrganicGlassCard(modifier = Modifier.fillMaxWidth(), tinted = true) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Outlined.QrCode2, null, tint = colors.rewardsGold, modifier = Modifier.size(34.dp))
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "No redemption vouchers yet",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Accept any merchant offer in Live Offers to mint a single-use HMAC-signed QR voucher.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    vouchers.forEach { voucher ->
        val alreadyReviewed = reviews.any { it.voucherId == voucher.voucherId }
        val isRedeemed = voucher.status == VoucherStatus.REDEEMED
        OrganicGlassCard(
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            accentBorder = if (isRedeemed) colors.verifiedGreen else colors.rewardsGold,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                OrganicSectionHeader(
                    title = voucher.conversionStage.label,
                    trailingCaption = "Offer v${voucher.acceptedOfferVersion}",
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = voucher.merchantName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "₹${voucher.agreedPriceInr} · ${voucher.inclusions}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(14.dp))
                SignedQrCodeCanvas(
                    payload = voucher.signedQrPayload,
                    sizeDp = 176.dp,
                    isRedeemed = isRedeemed,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.glassPillBackground,
                    border = BorderStroke(1.dp, glassBorderBrush(colors)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = voucher.displayCode,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(voucher.signedQrPayload))
                                onCopyCode(voucher.displayCode, "Signed QR token copied for merchant verification.")
                            },
                        ) {
                            Icon(Icons.Outlined.ContentCopy, "Copy signed voucher token", modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Signed token contains zero personal data · Single-use only",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (!isRedeemed) {
                    Button(
                        onClick = onSwitchToMerchant,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryBlue,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Outlined.Storefront, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Verify in Merchant Scanner")
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CheckCircle, null, tint = colors.verifiedGreen, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (voucher.conversionStage == ConversionStage.PURCHASE_CONFIRMED) {
                                "Verified purchase ₹${voucher.purchaseConfirmedAmountInr ?: voucher.agreedPriceInr}"
                            } else {
                                "Verified visit recorded · Payment not yet confirmed"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.verifiedGreen,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (!alreadyReviewed) {
                        OutlinedButton(
                            onClick = { onWriteReview(voucher) },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, glassBorderBrush(colors, accent = colors.rewardsGold)),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Outlined.RateReview, null, tint = colors.rewardsGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Write verified review", color = MaterialTheme.colorScheme.onSurface)
                        }
                    } else {
                        Text("Verified review submitted", style = MaterialTheme.typography.labelSmall, color = colors.verifiedGreen)
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupPlansTab(
    groupPlans: List<GroupPlan>,
    onVote: (String, String, String) -> Unit,
    onApprove: (String, String) -> Unit,
    onLaunchDeal: (GroupPlan) -> Unit,
) {
    val colors = HagglerTheme.colors

    groupPlans.forEach { gp ->
        OrganicGlassCard(modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp), accentBorder = colors.aiPurple) {
            Column(modifier = Modifier.padding(16.dp)) {
                OrganicSectionHeader(
                    title = "Group plan · ${gp.inviteCode}",
                    trailingCaption = "${gp.groupSize} people · ₹${gp.sharedBudgetInr}",
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = gp.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "No participant is committed until organiser approves and accepts an offer.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                gp.options.forEach { opt ->
                    val count = gp.voteCountFor(opt.id)
                    val myVote = gp.votesByMember["You"] == opt.id
                    val isApproved = gp.organiserApprovedOptionId == opt.id
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.glassPillBackground,
                        border = BorderStroke(
                            1.dp,
                            if (isApproved) glassBorderBrush(colors, accent = colors.verifiedGreen)
                            else if (myVote) glassBorderBrush(colors, accent = colors.aiPurple)
                            else glassBorderBrush(colors),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clickable { onVote(gp.id, "You", opt.id) },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${opt.label} · ~₹${opt.estimatedTotalInr}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                                Text(opt.summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$count vote${if (count == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isApproved) colors.verifiedGreen else colors.aiPurple,
                                )
                                TextButton(onClick = { onApprove(gp.id, opt.id) }) {
                                    Text(if (isApproved) "Approved" else "Approve", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { onLaunchDeal(gp) },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryBlue,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Outlined.Groups, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Broadcast group deal request")
                }
            }
        }
    }
}

@Composable
private fun AlertsTab(
    alerts: List<AlertSubscription>,
    onToggle: (String) -> Unit,
    onUnsubscribe: (String) -> Unit,
    onOpenAddDialog: () -> Unit,
) {
    val colors = HagglerTheme.colors

    OrganicGlassCard(modifier = Modifier.fillMaxWidth(), tinted = true) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OrganicSectionHeader(
                    title = "Opt-in deal alerts",
                    trailingCaption = "Zero spam",
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onOpenAddDialog) {
                    Text("+ Subscribe", color = colors.rewardsGold)
                }
            }
            Text(
                text = "Quiet hours 10 PM – 8 AM and daily caps are enforced automatically. Unsubscribe anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (alerts.isEmpty()) {
                Text("No active subscriptions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                alerts.forEach { sub ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.glassPillBackground,
                        border = BorderStroke(1.dp, glassBorderBrush(colors)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = if (sub.enabled) colors.rewardsGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sub.targetLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(
                                    text = "${sub.targetType.label} · Max ${sub.maxAlertsPerDay}/day · Quiet ${sub.quietHoursStartHour}:00–0${sub.quietHoursEndHour}:00",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = sub.enabled,
                                onCheckedChange = { onToggle(sub.id) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = colors.verifiedGreen,
                                ),
                            )
                            IconButton(onClick = { onUnsubscribe(sub.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, "Unsubscribe", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailTag(text: String) {
    val colors = HagglerTheme.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = colors.glassPillBackground,
        border = BorderStroke(0.8.dp, colors.cardBorder),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}
