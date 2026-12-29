package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.brain.models.AdaptiveBlock
import com.example.brain.models.ExecutionState
import com.example.brain.models.PlatformScreen
import com.example.data.repository.DemoCatalogue
import com.example.data.model.ThemeMode
import com.example.ui.ConciergeViewModel
import com.example.ui.components.OrganicGlassCard
import com.example.ui.components.OrganicIconMedallion
import com.example.ui.components.PlatformFloatingNavBar
import com.example.ui.components.SoftAmbientShell
import com.example.haggler.OfferSender
import com.example.haggler.OfferStatus
import com.example.haggler.UserRole
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.BrainScreen
import com.example.ui.screens.DealsMarketplaceScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MerchantPortalScreen
import com.example.ui.screens.PersonalSpaceScreen
import com.example.ui.screens.PlanScreen
import com.example.ui.screens.WorkspaceScreen
import com.example.ui.sheets.ActivePlanSheet
import com.example.ui.sheets.NeighbourhoodMapSheet
import com.example.ui.sheets.PlaceDetailSheet
import com.example.ui.theme.AskHagglerTheme
import com.example.ui.theme.HagglerTheme
import com.example.util.configureAppCheck

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            AskHagglerApp(
                onDarkThemeResolved = { isDark ->
                    enableEdgeToEdge(
                        statusBarStyle = if (isDark) {
                            SystemBarStyle.dark(Color.Transparent.toArgb())
                        } else {
                            SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
                        },
                        navigationBarStyle = if (isDark) {
                            SystemBarStyle.dark(Color.Transparent.toArgb())
                        } else {
                            SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
                        },
                    )
                },
            )
        }
    }
}

@Composable
fun AskHagglerApp(
    onDarkThemeResolved: (Boolean) -> Unit = {},
    viewModel: ConciergeViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val savedPlaceIds by viewModel.savedPlaceIds.collectAsStateWithLifecycle()
    val savedPlans by viewModel.savedPlans.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val rsvpedEventIds by viewModel.rsvpedEventIds.collectAsStateWithLifecycle()
    val activityLogs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val metrics by viewModel.gatewayMetrics.collectAsStateWithLifecycle()
    val marketplaceState by viewModel.marketplaceState.collectAsStateWithLifecycle()
    val lastVoucherVerification by viewModel.lastVoucherVerification.collectAsStateWithLifecycle()

    val isSystemDark = isSystemInDarkTheme()
    val useDarkTheme = when (preferences.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemDark
    }

    LaunchedEffect(useDarkTheme) { onDarkThemeResolved(useDarkTheme) }

    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val pendingApprovalsList = remember(uiState.pendingApprovals) {
        uiState.pendingApprovals.values.filter { it.state == ExecutionState.AWAITING_APPROVAL }
    }

    val showBottomNav = uiState.currentScreen != PlatformScreen.BRAIN &&
        uiState.currentScreen != PlatformScreen.PERSONAL

    AskHagglerTheme(darkTheme = useDarkTheme) {
        SoftAmbientShell(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                containerColor = Color.Transparent,
                bottomBar = {
                    if (showBottomNav) {
                        PlatformFloatingNavBar(
                            currentScreen = uiState.currentScreen,
                            pendingApprovalsCount = pendingApprovalsList.size,
                            onSelectScreen = viewModel::selectScreen,
                        )
                    }
                },
                modifier = Modifier.fillMaxSize(),
            ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
            ) {
                AnimatedContent(
                    targetState = uiState.currentScreen,
                    transitionSpec = {
                        fadeIn(tween(if (preferences.reducedMotion) 90 else 220)) togetherWith
                            fadeOut(tween(if (preferences.reducedMotion) 90 else 180))
                    },
                    label = "platformScreenTransition",
                ) { screen ->
                    when (screen) {
                        PlatformScreen.HOME -> {
                            val homeContext = remember(preferences, uiState.activePlan) {
                                viewModel.currentContextSnapshot()
                            }
                            val homeProactive = remember(
                                preferences,
                                memories,
                                uiState.activePlan,
                                pendingApprovalsList,
                                savedPlaceIds,
                                uiState.dismissedProactiveIds,
                            ) {
                                viewModel.currentProactiveSuggestions()
                            }
                            val homeEvents = remember(preferences.neighbourhoodLabel) {
                                com.example.data.repository.CommunityEventsCatalogue.buildEvents(
                                    preferences.neighbourhoodLabel,
                                )
                            }
                            val homeDeals = remember(preferences.neighbourhoodLabel, uiState.liveDeals) {
                                val cleanArea = preferences.neighbourhoodLabel
                                    .replace("(Demo)", "", ignoreCase = true)
                                    .trim()
                                    .ifEmpty { "Central District" }
                                uiState.liveDeals.map { item ->
                                    if (item.neighbourhoodNote.contains("Central District")) {
                                        item.copy(
                                            neighbourhoodNote = item.neighbourhoodNote.replace(
                                                "Central District",
                                                cleanArea,
                                            ),
                                        )
                                    } else {
                                        item
                                    }
                                }
                            }
                            val topRequest = marketplaceState.requests.firstOrNull()
                            val topOffers = remember(topRequest, marketplaceState.offers) {
                                if (topRequest == null) emptyList()
                                else marketplaceState.offers.filter {
                                    it.requestId == topRequest.id &&
                                        it.sender == OfferSender.MERCHANT &&
                                        it.status != OfferStatus.SUPERSEDED &&
                                        it.status != OfferStatus.DECLINED
                                }
                            }
                            val bestOfferPrice = topOffers.minOfOrNull { it.priceInr }
                            HomeScreen(
                                queryInput = uiState.queryInput,
                                onQueryInputChange = viewModel::onQueryInputChange,
                                onSubmitQuery = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val q = uiState.queryInput.trim()
                                    val looksLikeDeal = Regex("₹|rs\\.?|under|budget|ke andar|tak|रुपये|coffee for|chai", RegexOption.IGNORE_CASE).containsMatchIn(q)
                                    if (looksLikeDeal) {
                                        viewModel.openDealsWithDraft(q)
                                    } else {
                                        viewModel.submitQuery(openWorkspace = true)
                                    }
                                },
                                onQuickActionClick = { prompt ->
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val looksLikeDeal = Regex("₹|rs\\.?|under|budget|ke andar|tak|रुपये", RegexOption.IGNORE_CASE).containsMatchIn(prompt)
                                    if (looksLikeDeal) {
                                        viewModel.openDealsWithDraft(prompt)
                                    } else {
                                        viewModel.submitQuery(rawText = prompt, openWorkspace = true)
                                    }
                                },
                                onOpenPersonalSpace = { viewModel.selectScreen(PlatformScreen.PERSONAL) },
                                onOpenBrain = { viewModel.selectScreen(PlatformScreen.BRAIN) },
                                onOpenActivePlan = { viewModel.selectScreen(PlatformScreen.PLANS) },
                                contextSnapshot = homeContext,
                                sculptureState = uiState.sculptureState,
                                isThinking = uiState.isThinking,
                                reducedMotion = preferences.reducedMotion,
                                memoryCount = memories.count { it.isEnabled },
                                activeToolName = uiState.activeToolName,
                                aiSentiment = uiState.aiSentiment,
                                liveDeals = homeDeals,
                                redeemedVouchers = uiState.redeemedVouchers,
                                onRedeemDeal = { deal ->
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.redeemLiveDeal(deal)
                                },
                                onUnclaimDeal = { deal ->
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.unclaimLiveDeal(deal)
                                },
                                onOpenPlaceDetail = viewModel::openPlaceDetail,
                                onCopyVoucherCode = viewModel::notifyVoucherCopied,
                                communityEvents = homeEvents,
                                rsvpedEventIds = rsvpedEventIds,
                                onToggleEventRsvp = { event ->
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.toggleEventRsvp(event)
                                },
                                proactiveSuggestions = homeProactive,
                                onRunProactive = viewModel::runProactiveSuggestion,
                                onDismissProactive = viewModel::dismissProactiveSuggestion,
                                activeDealHeadline = topRequest?.originalText ?: "Coffee for four under ₹600 this evening.",
                                activeDealOfferCount = topOffers.size,
                                activeDealBestPrice = if (bestOfferPrice != null) "₹$bestOfferPrice" else "Ask",
                                onOpenDeals = { viewModel.selectScreen(PlatformScreen.DEALS) },
                            )
                        }

                        PlatformScreen.DEALS -> DealsMarketplaceScreen(
                            state = marketplaceState,
                            onPrepareDraft = viewModel::prepareDealDraft,
                            onClearDraft = viewModel::clearDealDraft,
                            onConfirmBroadcast = { intent ->
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.confirmAndBroadcastDeal(intent)
                            },
                            onCounterOffer = { offerId, price, note ->
                                viewModel.submitShopperCounterOffer(offerId, price, note)
                            },
                            onAcceptOffer = { offerId ->
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.acceptMerchantOffer(offerId)
                            },
                            onCancelRequest = viewModel::cancelDealRequest,
                            onSwitchToMerchant = { viewModel.switchRole(UserRole.MERCHANT) },
                            onCopyText = { _, msg -> viewModel.notifyCopied(msg) },
                            onToggleAlert = viewModel::toggleAlertSubscription,
                            onAddAlert = viewModel::addAlertSubscription,
                            onUnsubscribeAlert = viewModel::unsubscribeAlert,
                            onVoteGroup = viewModel::castGroupVote,
                            onApproveGroupOption = viewModel::approveGroupPlanOption,
                            onLaunchGroupDealRequest = viewModel::launchDealFromGroupPlan,
                            onSubmitVerifiedReview = viewModel::submitVerifiedReview,
                            onVoiceHintClick = {
                                viewModel.notifyCopied("Voice input ready: tap any EN / Hinglish / Hindi chip or type your request.")
                            },
                        )

                        PlatformScreen.MERCHANT -> {
                            val activePolicy = remember(marketplaceState.activeMerchantId, marketplaceState.auditEvents) {
                                viewModel.currentMerchantPolicy()
                            }
                            val merchantAnalytics = remember(marketplaceState) {
                                viewModel.currentMerchantAnalytics()
                            }
                            MerchantPortalScreen(
                                state = marketplaceState,
                                policy = activePolicy,
                                analytics = merchantAnalytics,
                                lastVerification = lastVoucherVerification,
                                onSelectMerchant = viewModel::selectActiveMerchant,
                                onRespondToRequest = viewModel::submitMerchantResponse,
                                onVerifyVoucherCode = { code ->
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.verifyMerchantQrVoucher(code)
                                },
                                onConfirmPurchase = viewModel::confirmMerchantPurchase,
                                onUpdatePolicy = viewModel::updateMerchantPolicy,
                                onReplyReview = viewModel::replyToMerchantReview,
                                onSwitchToShopper = { viewModel.switchRole(UserRole.SHOPPER) },
                            )
                        }

                        PlatformScreen.WORKSPACE -> WorkspaceScreen(
                            turn = uiState.activeTurn,
                            lifecycleStage = uiState.lifecycleStage,
                            sculptureState = uiState.sculptureState,
                            isThinking = uiState.isThinking,
                            reducedMotion = preferences.reducedMotion,
                            savedPlaceIds = savedPlaceIds,
                            approvalsById = uiState.pendingApprovals,
                            inputText = uiState.workspaceInput,
                            onInputChange = viewModel::onWorkspaceInputChange,
                            onSubmitQuery = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.submitQuery(openWorkspace = true)
                            },
                            onCancelRunning = viewModel::cancelActiveWorkflow,
                            onBack = viewModel::navigateBack,
                            onPlaceClick = viewModel::openPlaceDetail,
                            onToggleSavePlace = { place ->
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.toggleSavePlace(place)
                            },
                            onOpenPlan = { viewModel.selectScreen(PlatformScreen.PLANS) },
                            onChipClick = { label ->
                                when {
                                    label.contains("map", ignoreCase = true) -> viewModel.openMapSheet(drawRoute = false)
                                    label.contains("plan", ignoreCase = true) || label.contains("hop", ignoreCase = true) -> {
                                        viewModel.submitQuery(rawText = label, openWorkspace = true)
                                    }
                                    else -> viewModel.submitQuery(rawText = label, openWorkspace = true)
                                }
                            },
                            onApproveAction = viewModel::approveAction,
                            onRejectAction = viewModel::rejectAction,
                            onRateResponse = viewModel::rateActiveResponse,
                            onShowOnMap = { viewModel.openMapSheet(drawRoute = false) },
                            onOpenBrain = { viewModel.selectScreen(PlatformScreen.BRAIN) },
                            onToggleDarkMode = { viewModel.toggleQuickThemeMode(useDarkTheme) },
                            recentQueries = remember(conversations) { conversations.take(5).map { it.query } },
                            activeToolName = uiState.activeToolName,
                            aiSentiment = uiState.aiSentiment,
                        )

                        PlatformScreen.DISCOVER -> DiscoverScreen(
                            preferences = preferences,
                            savedPlaceIds = savedPlaceIds,
                            feedbackBoosts = uiState.feedbackBoosts,
                            onPlaceClick = viewModel::openPlaceDetail,
                            onToggleSavePlace = viewModel::toggleSavePlace,
                            onAddToPlan = viewModel::addPlaceToPlan,
                            onOpenMap = { viewModel.openMapSheet(drawRoute = false) },
                        )

                        PlatformScreen.PLANS -> {
                            val plan = uiState.activePlan
                            if (plan != null) {
                                PlanScreen(
                                    plan = plan,
                                    refineInput = uiState.refineInput,
                                    onRefineInputChange = viewModel::onRefineInputChange,
                                    onSubmitRefine = viewModel::refineCurrentPlan,
                                    onBack = viewModel::navigateBack,
                                    onStartPlan = viewModel::startPlanWalkthrough,
                                    onToggleSavePlan = viewModel::toggleSaveCurrentPlan,
                                    onToggleExpandStop = viewModel::toggleExpandStop,
                                    onMoveStopUp = viewModel::moveStopUp,
                                    onMoveStopDown = viewModel::moveStopDown,
                                    onRemoveStop = viewModel::removeStop,
                                    onOpenPlaceDetail = viewModel::openPlaceDetail,
                                    onShowOnMap = { viewModel.openMapSheet(drawRoute = true) },
                                    onOpenProfile = { viewModel.selectScreen(PlatformScreen.PERSONAL) },
                                    onToggleDarkMode = { viewModel.toggleQuickThemeMode(useDarkTheme) },
                                    isThinking = uiState.isThinking,
                                    onGenerateWalkingPlan = viewModel::generatePersonalizedWalkingPlan,
                                    onChangePace = viewModel::updateWalkingPace,
                                )
                            } else {
                                val colors = HagglerTheme.colors
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    OrganicGlassCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 420.dp),
                                        tinted = true,
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 24.dp, vertical = 28.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            OrganicIconMedallion(
                                                icon = Icons.Outlined.Route,
                                                tint = colors.aiPurple,
                                                backgroundColor = colors.cardBackground,
                                                containerSize = 56.dp,
                                                iconSize = 26.dp,
                                                cornerRadius = 18.dp,
                                            )
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Text(
                                                text = "No active plan yet",
                                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center,
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Ask the AI Brain to design a café hop, boutique route, or afternoon schedule.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                            )
                                            Spacer(modifier = Modifier.height(20.dp))
                                            Button(
                                                onClick = { viewModel.generatePersonalizedWalkingPlan() },
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.primaryBlue,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp),
                                            ) {
                                                Text(
                                                    text = "Generate Walking Route",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        PlatformScreen.ACTIVITY -> {
                            val northStar = remember(marketplaceState) {
                                viewModel.currentNorthStarMetrics()
                            }
                            ActivityScreen(
                                isRunning = uiState.isThinking,
                                lifecycleStage = uiState.lifecycleStage,
                                metrics = metrics,
                                pendingApprovals = pendingApprovalsList,
                                authorizedReminders = uiState.authorizedReminders,
                                logs = activityLogs,
                                onCancelRunning = viewModel::cancelActiveWorkflow,
                                onApproveAction = viewModel::approveAction,
                                onRejectAction = viewModel::rejectAction,
                                onRemoveReminder = viewModel::removeAuthorizedReminder,
                                onClearLogs = viewModel::clearActivityLogs,
                                marketplaceMetrics = northStar,
                                marketplaceAuditEvents = marketplaceState.auditEvents,
                                verifiedReviews = marketplaceState.reviews,
                                onFlagReview = viewModel::flagReview,
                                onOpenBrain = { viewModel.selectScreen(PlatformScreen.BRAIN) },
                            )
                        }

                        PlatformScreen.BRAIN -> BrainScreen(
                            memories = memories,
                            preferences = preferences,
                            metrics = metrics,
                            contextSnapshot = viewModel.currentContextSnapshot(),
                            onBack = viewModel::navigateBack,
                            onAddMemory = viewModel::addManualMemory,
                            onConfirmMemory = viewModel::confirmMemory,
                            onToggleMemory = viewModel::toggleMemoryEnabled,
                            onDeleteMemory = viewModel::deleteMemory,
                            onClearCache = viewModel::clearGatewayCache,
                            onThemeModeChange = viewModel::setThemeMode,
                            onMaxDistanceChange = viewModel::setMaxDistance,
                            onQuietWorkChange = viewModel::setPreferQuietWorkspaces,
                            onPrioritiseRewardsChange = viewModel::setPrioritiseRewards,
                            onReducedMotionChange = viewModel::setReducedMotion,
                            onProactiveSuggestionsChange = viewModel::setProactiveSuggestionsEnabled,
                        )

                        PlatformScreen.PERSONAL -> PersonalSpaceScreen(
                            savedPlaceIds = savedPlaceIds,
                            savedPlans = savedPlans,
                            conversations = conversations,
                            onBack = viewModel::navigateBack,
                            onOpenBrain = { viewModel.selectScreen(PlatformScreen.BRAIN) },
                            onOpenSavedPlace = viewModel::openPlaceDetail,
                            onRemoveSavedPlace = viewModel::removeSavedPlaceById,
                            onOpenSavedPlan = viewModel::openSavedPlan,
                            onDeleteSavedPlan = viewModel::deleteSavedPlan,
                            onReplayConversation = viewModel::replayConversation,
                            onClearHistory = viewModel::clearHistory,
                        )
                    }
                }
            }

            // Shared modal sheets
            uiState.detailPlace?.let { place ->
                PlaceDetailSheet(
                    place = place,
                    isSaved = place.id in savedPlaceIds,
                    onToggleSave = { viewModel.toggleSavePlace(place) },
                    onShowOnMap = { viewModel.openMapSheet(drawRoute = false, initialPlaceId = place.id) },
                    onAddToPlan = { viewModel.addPlaceToPlan(place) },
                    onDismiss = viewModel::dismissPlaceDetail,
                )
            }

            if (uiState.showMapSheet) {
                val turnPlaces = uiState.activeTurn?.blocks
                    ?.filterIsInstance<AdaptiveBlock.RecommendationCardsBlock>()
                    ?.flatMap { it.places }
                    .orEmpty()
                val mapPlaces = if (uiState.mapDrawRoute && uiState.activePlan != null) {
                    uiState.activePlan!!.stops.map { it.place }
                } else {
                    turnPlaces.ifEmpty { DemoCatalogue.allPlaces }
                }
                NeighbourhoodMapSheet(
                    places = mapPlaces,
                    drawRoute = uiState.mapDrawRoute,
                    initialSelectedPlaceId = uiState.mapInitialPlaceId,
                    onOpenPlaceDetail = { place ->
                        viewModel.dismissMapSheet()
                        viewModel.openPlaceDetail(place)
                    },
                    onDismiss = viewModel::dismissMapSheet,
                )
            }

            if (uiState.showActivePlanSheet && uiState.activePlan != null) {
                ActivePlanSheet(
                    plan = uiState.activePlan!!,
                    onDismiss = viewModel::dismissActivePlanSheet,
                )
            }
        }
    }
}
}


