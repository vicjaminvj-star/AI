package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.brain.AiBrainOrchestrator
import com.example.brain.engines.ContextIntelligenceEngine
import com.example.brain.engines.ProactiveIntelligenceEngine
import com.example.brain.engines.WalkingRoutePlanner
import com.example.brain.models.ActivityLogRecord
import com.example.brain.models.AuthorizedReminder
import com.example.brain.models.AdaptiveBlock
import com.example.brain.models.AgentId
import com.example.brain.models.AiSentiment
import com.example.brain.models.ApprovalRequest
import com.example.brain.models.BrainLifecycleStage
import com.example.brain.models.BrainTurnResponse
import com.example.brain.models.ContextSnapshot
import com.example.brain.models.ExecutionState
import com.example.brain.models.MemoryRecord
import com.example.brain.models.MemoryType
import com.example.brain.models.ModelGatewayMetrics
import com.example.brain.models.PlatformScreen
import com.example.brain.models.ProactiveSuggestion
import com.example.brain.models.SculptureState
import com.example.brain.models.SensitivityLevel
import com.example.data.local.ActivityLogEntity
import com.example.data.local.AppDatabase
import com.example.data.local.ConversationEntity
import com.example.data.local.MemoryRecordEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.SavedPlaceEntity
import com.example.data.local.SavedPlanEntity
import com.example.data.model.ConciergePlan
import com.example.data.model.NeighbourhoodPlace
import com.example.data.model.PlanStop
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import com.example.data.model.WalkingPace
import com.example.data.repository.CommunityEventItem
import com.example.data.repository.CommunityEventsCatalogue
import com.example.data.repository.DemoCatalogue
import com.example.data.repository.LiveDealItem
import com.example.data.repository.LiveDealsCatalogue
import com.example.haggler.AlertTargetType
import com.example.haggler.GroupPlan
import com.example.haggler.HagglerMarketplaceState
import com.example.haggler.HagglerMarketplaceStore
import com.example.haggler.MarketplaceNorthStarMetrics
import com.example.haggler.MerchantAnalytics
import com.example.haggler.MerchantNegotiationPolicy
import com.example.haggler.OfferStatus
import com.example.haggler.ParsedDealIntent
import com.example.haggler.RedemptionVerificationResult
import com.example.haggler.UserRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "ConciergeViewModel"

data class PlatformUiState(
    val currentScreen: PlatformScreen = PlatformScreen.HOME,
    val queryInput: String = "",
    val workspaceInput: String = "",
    val refineInput: String = "",
    val isThinking: Boolean = false,
    val lifecycleStage: BrainLifecycleStage = BrainLifecycleStage.IDLE,
    val sculptureState: SculptureState = SculptureState.IDLE,
    val activeToolName: String? = null,
    val aiSentiment: AiSentiment = AiSentiment.CALM,
    val liveDeals: List<LiveDealItem> = LiveDealsCatalogue.buildCurrentDeals(),
    val redeemedVouchers: Map<String, String> = emptyMap(),
    val activeTurn: BrainTurnResponse? = null,
    val activePlan: ConciergePlan? = null,
    val pendingApprovals: Map<String, ApprovalRequest> = emptyMap(),
    val authorizedReminders: List<AuthorizedReminder> = emptyList(),
    val dismissedProactiveIds: Set<String> = emptySet(),
    val feedbackBoosts: Map<String, Int> = emptyMap(),
    val detailPlace: NeighbourhoodPlace? = null,
    val showMapSheet: Boolean = false,
    val mapDrawRoute: Boolean = false,
    val mapInitialPlaceId: String? = null,
    val showActivePlanSheet: Boolean = false,
    val snackbarMessage: String? = null,
)

class ConciergeViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).conciergeDao()
    private val preferencesRepo = PreferencesRepository(application)
    private val brain = AiBrainOrchestrator()
    private val marketplaceStore = HagglerMarketplaceStore()

    private var activeWorkflowJob: Job? = null

    private val _uiState = MutableStateFlow(PlatformUiState())
    val uiState: StateFlow<PlatformUiState> = _uiState.asStateFlow()

    val marketplaceState: StateFlow<HagglerMarketplaceState> = marketplaceStore.state
    private val _lastVoucherVerification = MutableStateFlow<RedemptionVerificationResult?>(null)
    val lastVoucherVerification: StateFlow<RedemptionVerificationResult?> = _lastVoucherVerification.asStateFlow()

    val gatewayMetrics: StateFlow<ModelGatewayMetrics> = brain.gatewayMetrics

    val preferences: StateFlow<UserPreferences> = preferencesRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = UserPreferences(),
    )

    val savedPlaceIds: StateFlow<Set<String>> = dao.observeSavedPlaces()
        .map { list -> list.map { it.placeId }.toSet() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptySet(),
        )

    val rsvpedEventIds: StateFlow<Set<String>> = preferencesRepo.rsvpedEventIdsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptySet(),
    )

    val claimedDealIds: StateFlow<Set<String>> = preferencesRepo.claimedDealIdsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptySet(),
    )

    val savedPlans: StateFlow<List<SavedPlanEntity>> = dao.observeSavedPlans()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    val conversations: StateFlow<List<ConversationEntity>> = dao.observeConversations()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    val activityLogs: StateFlow<List<ActivityLogEntity>> = dao.observeActivityLogs()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    val memories: StateFlow<List<MemoryRecord>> = dao.observeMemories()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    init {
        seedInitialMemoriesIfEmpty()
        observePersistedCouponClaims()
    }

    private fun observePersistedCouponClaims() {
        viewModelScope.launch {
            preferencesRepo.claimedDealIdsFlow.collect { ids ->
                _uiState.update { state ->
                    val restored = ids.mapNotNull { id ->
                        val deal = state.liveDeals.find { it.id == id } ?: return@mapNotNull null
                        id to LiveDealsCatalogue.generateVoucherCode(deal)
                    }.toMap()
                    state.copy(redeemedVouchers = restored)
                }
            }
        }
    }

    private fun seedInitialMemoriesIfEmpty() {
        viewModelScope.launch {
            val existing = dao.observeMemories().first()
            if (existing.isEmpty()) {
                val now = System.currentTimeMillis()
                dao.insertMemory(
                    MemoryRecordEntity(
                        id = "mem_quiet_focus",
                        typeName = MemoryType.PREFERENCE.name,
                        title = "Focus-friendly spaces",
                        content = "Prefers calm acoustics, daylight seating, and power outlets when working away from home.",
                        source = "Starter demo preference (editable)",
                        timestamp = now,
                        relevance = 0.9f,
                        confidence = 0.85f,
                        sensitivityName = SensitivityLevel.LOW.name,
                        retentionPolicy = "Keep until deleted",
                        isConfirmed = false,
                        isEnabled = true,
                    ),
                )
                dao.insertMemory(
                    MemoryRecordEntity(
                        id = "mem_rewards_goal",
                        typeName = MemoryType.GOAL.name,
                        title = "Discover local offers",
                        content = "Interested in verified local visits and sample rewards within a comfortable walking radius.",
                        source = "Starter demo goal (editable)",
                        timestamp = now - 60_000L,
                        relevance = 0.8f,
                        confidence = 0.78f,
                        sensitivityName = SensitivityLevel.LOW.name,
                        retentionPolicy = "Keep until deleted",
                        isConfirmed = false,
                        isEnabled = true,
                    ),
                )
            }
        }
    }

    fun currentContextSnapshot(): ContextSnapshot =
        ContextIntelligenceEngine.buildSnapshot(preferences.value, _uiState.value.activePlan?.title)

    fun currentProactiveSuggestions(): List<ProactiveSuggestion> {
        val state = _uiState.value
        val pendingCount = state.pendingApprovals.values.count { it.state == ExecutionState.AWAITING_APPROVAL }
        return ProactiveIntelligenceEngine.generateSuggestions(
            preferences = preferences.value,
            memories = memories.value,
            activePlanTitle = state.activePlan?.title,
            pendingApprovalsCount = pendingCount,
            savedPlacesCount = savedPlaceIds.value.size,
            dismissedIds = state.dismissedProactiveIds,
        )
    }

    fun dismissProactiveSuggestion(id: String) {
        _uiState.update { it.copy(dismissedProactiveIds = it.dismissedProactiveIds + id) }
    }

    fun runProactiveSuggestion(suggestion: ProactiveSuggestion) {
        when {
            suggestion.opensScreen != null -> selectScreen(suggestion.opensScreen)
            suggestion.targetPrompt != null -> submitQuery(rawText = suggestion.targetPrompt, openWorkspace = true)
        }
    }

    fun selectScreen(screen: PlatformScreen) {
        _uiState.update { it.copy(currentScreen = screen) }
    }

    fun onQueryInputChange(value: String) {
        _uiState.update {
            it.copy(
                queryInput = value,
                sculptureState = if (it.isThinking) it.sculptureState
                else if (value.isNotBlank()) SculptureState.LISTENING
                else SculptureState.IDLE,
            )
        }
    }

    fun onWorkspaceInputChange(value: String) {
        _uiState.update { it.copy(workspaceInput = value) }
    }

    fun onRefineInputChange(value: String) {
        _uiState.update { it.copy(refineInput = value) }
    }

    fun submitQuery(rawText: String? = null, openWorkspace: Boolean = true) {
        val text = (rawText ?: if (_uiState.value.currentScreen == PlatformScreen.WORKSPACE) {
            _uiState.value.workspaceInput
        } else {
            _uiState.value.queryInput
        }).trim()

        if (text.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = "Please enter a request first.") }
            return
        }

        activeWorkflowJob?.cancel()
        activeWorkflowJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isThinking = true,
                    lifecycleStage = BrainLifecycleStage.INTENT_DETECTION,
                    sculptureState = SculptureState.UNDERSTANDING,
                    currentScreen = if (openWorkspace) PlatformScreen.WORKSPACE else it.currentScreen,
                    queryInput = if (rawText == null && it.currentScreen == PlatformScreen.HOME) "" else it.queryInput,
                    workspaceInput = if (rawText == null && it.currentScreen == PlatformScreen.WORKSPACE) "" else it.workspaceInput,
                )
            }
            try {
                val result = brain.process(
                    rawQuery = text,
                    preferences = preferences.value,
                    memories = memories.value,
                    previousTurn = _uiState.value.activeTurn,
                    activePlan = _uiState.value.activePlan,
                    feedbackBoosts = _uiState.value.feedbackBoosts,
                    onStageChange = { stage, mood ->
                        _uiState.update { it.copy(lifecycleStage = stage, sculptureState = mood) }
                    },
                    onPreliminaryResponse = { previewTurn ->
                        _uiState.update { state ->
                            if (state.isThinking) state.copy(activeTurn = previewTurn) else state
                        }
                    },
                    onToolCall = { toolName, sentiment ->
                        _uiState.update { state ->
                            state.copy(activeToolName = toolName, aiSentiment = sentiment)
                        }
                    },
                )

                val newApprovals = result.proposedApprovals.associateBy { it.id }
                val finalSentiment = if (result.response.agentsInvoked == listOf(AgentId.SECURITY_POLICY)) {
                    AiSentiment.CAUTION
                } else {
                    AiSentiment.POSITIVE
                }
                _uiState.update { state ->
                    state.copy(
                        isThinking = false,
                        lifecycleStage = BrainLifecycleStage.IDLE,
                        sculptureState = SculptureState.COMPLETED,
                        activeToolName = null,
                        aiSentiment = finalSentiment,
                        activeTurn = result.response,
                        activePlan = result.generatedPlan ?: state.activePlan,
                        pendingApprovals = state.pendingApprovals + newApprovals,
                    )
                }

                // Persist audit logs & conversation off the critical UI path
                viewModelScope.launch(Dispatchers.IO) {
                    result.activityLogs.forEach { log -> persistActivityLog(log) }
                    persistConversation(result.response)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Brain workflow timed out", e)
                persistActivityLog(
                    ActivityLogRecord(
                        id = UUID.randomUUID().toString(),
                        title = "Workflow timed out",
                        detail = "Gemini exceeded the split failover budget.",
                        agentName = AgentId.VERIFICATION.displayName,
                        toolId = null,
                        state = ExecutionState.FAILED,
                        evidence = "TimeoutCancellationException",
                        modelUsed = "gemini-3.5-flash-lite",
                        durationMs = 0L,
                    ),
                )
                _uiState.update {
                    it.copy(
                        isThinking = false,
                        lifecycleStage = BrainLifecycleStage.IDLE,
                        sculptureState = SculptureState.ERROR,
                        activeToolName = null,
                        aiSentiment = AiSentiment.CAUTION,
                        snackbarMessage = "Request timed out. Please try again.",
                    )
                }
            } catch (e: CancellationException) {
                persistActivityLog(
                    ActivityLogRecord(
                        id = UUID.randomUUID().toString(),
                        title = "Workflow cancelled",
                        detail = "Stopped by user before completion.",
                        agentName = AgentId.EXECUTION.displayName,
                        toolId = null,
                        state = ExecutionState.CANCELLED,
                        evidence = "Coroutine cancelled cleanly",
                        modelUsed = null,
                        durationMs = 0L,
                    ),
                )
                _uiState.update {
                    it.copy(
                        isThinking = false,
                        lifecycleStage = BrainLifecycleStage.IDLE,
                        sculptureState = SculptureState.IDLE,
                        activeToolName = null,
                        aiSentiment = AiSentiment.CALM,
                    )
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Brain workflow failed", e)
                persistActivityLog(
                    ActivityLogRecord(
                        id = UUID.randomUUID().toString(),
                        title = "Workflow error",
                        detail = e.localizedMessage ?: "Unexpected error",
                        agentName = AgentId.VERIFICATION.displayName,
                        toolId = null,
                        state = ExecutionState.FAILED,
                        evidence = e::class.simpleName,
                        modelUsed = null,
                        durationMs = 0L,
                    ),
                )
                _uiState.update {
                    it.copy(
                        isThinking = false,
                        lifecycleStage = BrainLifecycleStage.IDLE,
                        sculptureState = SculptureState.ERROR,
                        activeToolName = null,
                        aiSentiment = AiSentiment.CAUTION,
                        snackbarMessage = e.localizedMessage ?: "Couldn't complete AI request.",
                    )
                }
            }
        }
    }

    fun cancelActiveWorkflow() {
        activeWorkflowJob?.cancel()
        activeWorkflowJob = null
        _uiState.update {
            it.copy(
                isThinking = false,
                lifecycleStage = BrainLifecycleStage.IDLE,
                sculptureState = SculptureState.IDLE,
                activeToolName = null,
                aiSentiment = AiSentiment.CALM,
                snackbarMessage = "Workflow cancelled",
            )
        }
    }

    fun generatePersonalizedWalkingPlan(
        pace: WalkingPace = WalkingPace.STANDARD,
        targetMinutes: Int = 90,
        includeCafeStops: Boolean = true,
    ) {
        val plan = WalkingRoutePlanner.buildPersonalizedWalkingPlan(
            preferences = preferences.value,
            memories = memories.value,
            pace = pace,
            targetMinutes = targetMinutes,
            includeCafeStops = includeCafeStops,
        )
        _uiState.update {
            it.copy(
                activePlan = plan,
                currentScreen = PlatformScreen.PLANS,
                aiSentiment = AiSentiment.POSITIVE,
                snackbarMessage = "Built ${plan.stops.size}-stop ${pace.label.lowercase()} walking route",
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            persistActivityLog(
                ActivityLogRecord(
                    id = UUID.randomUUID().toString(),
                    title = "Walking route generated",
                    detail = "${plan.title} · ${plan.totalDistanceLabel} · ${plan.totalWalkingMinutes}m walking",
                    agentName = AgentId.PLANNING.displayName,
                    toolId = "build_plan",
                    state = ExecutionState.VERIFIED,
                    evidence = "Live ETAs computed for ${pace.label} pace",
                    modelUsed = "deterministic",
                    durationMs = 4L,
                ),
            )
        }
    }

    fun updateWalkingPace(pace: WalkingPace) {
        _uiState.update { state ->
            val current = state.activePlan ?: return@update state
            state.copy(activePlan = WalkingRoutePlanner.recomputeSchedule(current, pace = pace))
        }
    }

    fun redeemLiveDeal(deal: LiveDealItem) {
        if (deal.id in _uiState.value.redeemedVouchers) {
            val existing = _uiState.value.redeemedVouchers[deal.id]
            _uiState.update { it.copy(snackbarMessage = "Coupon already claimed: $existing") }
            return
        }
        val code = LiveDealsCatalogue.generateVoucherCode(deal)
        _uiState.update {
            it.copy(
                redeemedVouchers = it.redeemedVouchers + (deal.id to code),
                aiSentiment = AiSentiment.POSITIVE,
                snackbarMessage = "Claimed sample coupon $code for ${deal.place.name}",
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            preferencesRepo.setDealClaimed(deal.id, claimed = true)
            persistActivityLog(
                ActivityLogRecord(
                    id = UUID.randomUUID().toString(),
                    title = "Coupon claimed (Sample)",
                    detail = "${deal.headline} at ${deal.place.name} · Code $code",
                    agentName = AgentId.EXECUTION.displayName,
                    toolId = "redeem_sample_voucher",
                    state = ExecutionState.COMPLETED,
                    evidence = "Saved locally on device (DataStore)",
                    modelUsed = "deterministic",
                    durationMs = 1L,
                ),
            )
        }
    }

    fun unclaimLiveDeal(deal: LiveDealItem) {
        _uiState.update {
            it.copy(
                redeemedVouchers = it.redeemedVouchers - deal.id,
                aiSentiment = AiSentiment.CALM,
                snackbarMessage = "Released coupon for ${deal.place.name}",
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            preferencesRepo.setDealClaimed(deal.id, claimed = false)
            persistActivityLog(
                ActivityLogRecord(
                    id = UUID.randomUUID().toString(),
                    title = "Coupon released",
                    detail = "${deal.headline} at ${deal.place.name}",
                    agentName = AgentId.EXECUTION.displayName,
                    toolId = "release_sample_voucher",
                    state = ExecutionState.CANCELLED,
                    evidence = "Removed from saved coupons",
                    modelUsed = "deterministic",
                    durationMs = 1L,
                ),
            )
        }
    }

    fun notifyVoucherCopied(code: String) {
        _uiState.update { it.copy(snackbarMessage = "Copied voucher code $code") }
    }

    fun toggleEventRsvp(event: CommunityEventItem) {
        val currentlyGoing = event.id in rsvpedEventIds.value
        val nextGoing = !currentlyGoing
        val refCode = CommunityEventsCatalogue.rsvpReferenceCode(event)
        viewModelScope.launch {
            preferencesRepo.setEventRsvped(event.id, nextGoing)
            persistActivityLog(
                ActivityLogRecord(
                    id = UUID.randomUUID().toString(),
                    title = if (nextGoing) "Event RSVP confirmed (Sample)" else "Event RSVP cancelled",
                    detail = if (nextGoing) {
                        "${event.title} · ${event.dateTimeLabel} · Pass $refCode"
                    } else {
                        "${event.title} · Spot released"
                    },
                    agentName = AgentId.EXECUTION.displayName,
                    toolId = "toggle_event_rsvp",
                    state = ExecutionState.COMPLETED,
                    evidence = if (nextGoing) "Saved locally on device (DataStore)" else "Removed from saved RSVPs",
                    modelUsed = "deterministic",
                    durationMs = 1L,
                ),
            )
            _uiState.update {
                it.copy(
                    aiSentiment = if (nextGoing) AiSentiment.POSITIVE else AiSentiment.CALM,
                    snackbarMessage = if (nextGoing) {
                        "RSVP confirmed · $refCode for ${event.title}"
                    } else {
                        "RSVP cancelled for ${event.title}"
                    },
                )
            }
        }
    }

    fun refineCurrentPlan() {
        val instruction = _uiState.value.refineInput.trim()
        if (instruction.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = "Enter a refinement instruction first.") }
            return
        }
        _uiState.update { it.copy(refineInput = "") }
        submitQuery(rawText = "Refine plan: $instruction", openWorkspace = false)
    }

    fun approveAction(request: ApprovalRequest) {
        viewModelScope.launch {
            var newReminder: AuthorizedReminder? = null
            when (request.toolId) {
                "save_memory" -> {
                    dao.insertMemory(
                        MemoryRecordEntity(
                            id = "mem_${UUID.randomUUID()}",
                            typeName = MemoryType.PREFERENCE.name,
                            title = request.payloadValue.take(40),
                            content = request.payloadValue,
                            source = "Approved by user in Workspace",
                            timestamp = System.currentTimeMillis(),
                            relevance = 0.92f,
                            confidence = 0.98f,
                            sensitivityName = SensitivityLevel.MEDIUM.name,
                            retentionPolicy = "Keep until deleted",
                            isConfirmed = true,
                            isEnabled = true,
                        ),
                    )
                }
                "schedule_reminder_preview" -> {
                    newReminder = AuthorizedReminder(
                        id = "rem_${UUID.randomUUID()}",
                        text = request.payloadValue,
                    )
                }
                else -> Unit
            }
            val updatedReq = request.copy(state = ExecutionState.COMPLETED)
            persistActivityLog(
                ActivityLogRecord(
                    id = UUID.randomUUID().toString(),
                    title = "Approved: ${request.title}",
                    detail = request.payloadValue,
                    agentName = AgentId.EXECUTION.displayName,
                    toolId = request.toolId,
                    state = ExecutionState.COMPLETED,
                    evidence = if (request.toolId == "schedule_reminder_preview") {
                        "Recorded as internal reminder preview after approval"
                    } else {
                        "Executed after explicit user confirmation"
                    },
                    modelUsed = "deterministic",
                    durationMs = 12L,
                ),
            )
            _uiState.update { state ->
                state.copy(
                    pendingApprovals = state.pendingApprovals + (request.id to updatedReq),
                    authorizedReminders = if (newReminder != null) listOf(newReminder) + state.authorizedReminders else state.authorizedReminders,
                    snackbarMessage = "${request.title} approved & executed",
                )
            }
        }
    }

    fun removeAuthorizedReminder(id: String) {
        _uiState.update { state ->
            state.copy(authorizedReminders = state.authorizedReminders.filterNot { it.id == id })
        }
    }

    fun rejectAction(request: ApprovalRequest) {
        viewModelScope.launch {
            val updatedReq = request.copy(state = ExecutionState.CANCELLED)
            persistActivityLog(
                ActivityLogRecord(
                    id = UUID.randomUUID().toString(),
                    title = "Declined: ${request.title}",
                    detail = "No changes made.",
                    agentName = AgentId.SECURITY_POLICY.displayName,
                    toolId = request.toolId,
                    state = ExecutionState.CANCELLED,
                    evidence = "User rejected approval gate",
                    modelUsed = null,
                    durationMs = 0L,
                ),
            )
            _uiState.update {
                it.copy(
                    pendingApprovals = it.pendingApprovals + (request.id to updatedReq),
                    snackbarMessage = "Action declined",
                )
            }
        }
    }

    fun rateActiveResponse(turnId: String, rating: Int) {
        _uiState.update { state ->
            val currentTurn = state.activeTurn ?: return@update state
            if (currentTurn.id != turnId) return@update state
            val newBoosts = state.feedbackBoosts.toMutableMap()
            currentTurn.blocks.filterIsInstance<AdaptiveBlock.RecommendationCardsBlock>()
                .flatMap { it.places }
                .forEach { place ->
                    newBoosts[place.id] = (newBoosts[place.id] ?: 0) + rating
                }
            state.copy(
                activeTurn = currentTurn.copy(userRating = rating),
                feedbackBoosts = newBoosts,
                snackbarMessage = if (rating > 0) "Thanks — ranking updated" else "Noted — we'll adjust future picks",
            )
        }
    }

    fun addManualMemory(
        title: String,
        content: String,
        type: MemoryType = MemoryType.PREFERENCE,
        sensitivity: SensitivityLevel = SensitivityLevel.MEDIUM,
    ) {
        viewModelScope.launch {
            dao.insertMemory(
                MemoryRecordEntity(
                    id = "mem_${UUID.randomUUID()}",
                    typeName = type.name,
                    title = title,
                    content = content,
                    source = "Added manually in My AI Brain",
                    timestamp = System.currentTimeMillis(),
                    relevance = 0.9f,
                    confidence = 1.0f,
                    sensitivityName = sensitivity.name,
                    retentionPolicy = "Keep until deleted",
                    isConfirmed = true,
                    isEnabled = true,
                ),
            )
            _uiState.update { it.copy(snackbarMessage = "${type.label} memory saved") }
        }
    }

    fun confirmMemory(record: MemoryRecord) {
        viewModelScope.launch {
            dao.insertMemory(
                MemoryRecordEntity(
                    id = record.id,
                    typeName = record.type.name,
                    title = record.title,
                    content = record.content,
                    source = "Confirmed by user",
                    timestamp = System.currentTimeMillis(),
                    relevance = record.relevance,
                    confidence = 1.0f,
                    sensitivityName = record.sensitivity.name,
                    retentionPolicy = record.retentionPolicy,
                    isConfirmed = true,
                    isEnabled = true,
                ),
            )
            _uiState.update { it.copy(snackbarMessage = "Memory confirmed") }
        }
    }

    fun toggleMemoryEnabled(id: String, enabled: Boolean) {
        viewModelScope.launch { dao.setMemoryEnabled(id, enabled) }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch {
            dao.deleteMemory(id)
            _uiState.update { it.copy(snackbarMessage = "Memory deleted") }
        }
    }

    fun clearGatewayCache() {
        brain.clearGatewayCache()
        _uiState.update { it.copy(snackbarMessage = "Model cache cleared") }
    }

    fun clearActivityLogs() {
        viewModelScope.launch { dao.clearActivityLogs() }
    }

    fun addPlaceToPlan(place: NeighbourhoodPlace) {
        val current = _uiState.value.activePlan
        val updated = if (current == null) {
            ConciergePlan(
                id = "plan_${System.currentTimeMillis()}",
                title = "Your Custom Plan",
                subtitle = "Started with ${place.name}",
                categoryLabel = place.category.label,
                stops = listOf(
                    PlanStop(
                        stopId = "${place.id}_0",
                        place = place,
                        estimatedLegKm = place.distanceKm,
                        estimatedStayMinutes = place.suggestedStayMinutes,
                        stayLabel = place.suggestedStayLabel,
                        travelTip = "Start here · ${place.hours}",
                    ),
                ),
            )
        } else if (current.stops.any { it.place.id == place.id }) {
            current
        } else {
            val nextIdx = current.stops.size
            current.copy(
                isSaved = false,
                stops = current.stops + PlanStop(
                    stopId = "${place.id}_${System.currentTimeMillis()}",
                    place = place,
                    estimatedLegKm = place.distanceKm,
                    estimatedStayMinutes = place.suggestedStayMinutes,
                    stayLabel = place.suggestedStayLabel,
                    travelTip = "~10 min walk from stop $nextIdx",
                ),
            )
        }
        _uiState.update {
            it.copy(
                activePlan = updated,
                detailPlace = null,
                currentScreen = PlatformScreen.PLANS,
                snackbarMessage = "Added ${place.name} to your plan",
            )
        }
    }

    fun toggleExpandStop(stopId: String) {
        _uiState.update { state ->
            val plan = state.activePlan ?: return@update state
            state.copy(
                activePlan = plan.copy(
                    stops = plan.stops.map { stop ->
                        if (stop.stopId == stopId) stop.copy(isExpanded = !stop.isExpanded) else stop
                    },
                ),
            )
        }
    }

    fun moveStopUp(index: Int) {
        if (index <= 0) return
        _uiState.update { state ->
            val plan = state.activePlan ?: return@update state
            val list = plan.stops.toMutableList()
            val item = list.removeAt(index)
            list.add(index - 1, item)
            state.copy(activePlan = WalkingRoutePlanner.recomputeSchedule(plan.copy(stops = list, isSaved = false)))
        }
    }

    fun moveStopDown(index: Int) {
        _uiState.update { state ->
            val plan = state.activePlan ?: return@update state
            if (index >= plan.stops.lastIndex) return@update state
            val list = plan.stops.toMutableList()
            val item = list.removeAt(index)
            list.add(index + 1, item)
            state.copy(activePlan = WalkingRoutePlanner.recomputeSchedule(plan.copy(stops = list, isSaved = false)))
        }
    }

    fun removeStop(stopId: String) {
        _uiState.update { state ->
            val plan = state.activePlan ?: return@update state
            val remaining = plan.stops.filterNot { it.stopId == stopId }
            state.copy(activePlan = WalkingRoutePlanner.recomputeSchedule(plan.copy(stops = remaining, isSaved = false)))
        }
    }

    private fun reIndexTips(stops: List<PlanStop>): List<PlanStop> =
        stops.mapIndexed { idx, stop ->
            stop.copy(
                travelTip = if (idx == 0) "Start here · ${stop.place.hours}" else "~${9 + idx * 3} min pleasant walk from stop $idx",
            )
        }

    fun toggleSavePlace(place: NeighbourhoodPlace) {
        viewModelScope.launch {
            if (place.id in savedPlaceIds.value) {
                dao.deleteSavedPlace(place.id)
                _uiState.update { it.copy(snackbarMessage = "Removed ${place.name}") }
            } else {
                dao.insertSavedPlace(SavedPlaceEntity(place.id, place.name, place.category.label))
                _uiState.update { it.copy(snackbarMessage = "Saved ${place.name}") }
            }
        }
    }

    fun removeSavedPlaceById(placeId: String) {
        viewModelScope.launch { dao.deleteSavedPlace(placeId) }
    }

    fun toggleSaveCurrentPlan() {
        val plan = _uiState.value.activePlan ?: return
        viewModelScope.launch {
            if (plan.isSaved) {
                dao.deleteSavedPlan(plan.id)
                _uiState.update { it.copy(activePlan = plan.copy(isSaved = false), snackbarMessage = "Plan removed from saved") }
            } else {
                dao.insertSavedPlan(
                    SavedPlanEntity(
                        planId = plan.id,
                        title = plan.title,
                        subtitle = plan.subtitle,
                        categoryLabel = plan.categoryLabel,
                        placeIdsCsv = plan.stops.joinToString(",") { it.place.id },
                        totalDistanceKm = plan.totalDistanceKm,
                        totalDurationLabel = plan.totalDurationLabel,
                    ),
                )
                _uiState.update { it.copy(activePlan = plan.copy(isSaved = true), snackbarMessage = "Saved ${plan.title}") }
            }
        }
    }

    fun openSavedPlan(entity: SavedPlanEntity) {
        val stops = entity.placeIdsCsv.split(",").mapNotNull { DemoCatalogue.byId(it) }.mapIndexed { index, place ->
            PlanStop(
                stopId = "${place.id}_$index",
                place = place,
                estimatedLegKm = place.distanceKm,
                estimatedStayMinutes = place.suggestedStayMinutes,
                stayLabel = place.suggestedStayLabel,
                travelTip = if (index == 0) "Start here · ${place.hours}" else "~${9 + index * 3} min walk from stop $index",
            )
        }
        _uiState.update {
            it.copy(
                activePlan = ConciergePlan(
                    id = entity.planId,
                    title = entity.title,
                    subtitle = entity.subtitle,
                    categoryLabel = entity.categoryLabel,
                    stops = stops,
                    isSaved = true,
                ),
                currentScreen = PlatformScreen.PLANS,
            )
        }
    }

    fun deleteSavedPlan(planId: String) {
        viewModelScope.launch { dao.deleteSavedPlan(planId) }
    }

    fun replayConversation(entity: ConversationEntity) {
        submitQuery(rawText = entity.query, openWorkspace = true)
    }

    fun clearHistory() {
        viewModelScope.launch {
            dao.clearConversations()
            _uiState.update { it.copy(snackbarMessage = "History cleared") }
        }
    }

    fun navigateBack() {
        _uiState.update { state ->
            when (state.currentScreen) {
                PlatformScreen.HOME -> state
                PlatformScreen.BRAIN -> state.copy(currentScreen = PlatformScreen.PERSONAL)
                else -> state.copy(currentScreen = PlatformScreen.HOME, sculptureState = SculptureState.IDLE)
            }
        }
    }

    fun openPlaceDetail(place: NeighbourhoodPlace) { _uiState.update { it.copy(detailPlace = place) } }
    fun dismissPlaceDetail() { _uiState.update { it.copy(detailPlace = null) } }
    fun openMapSheet(drawRoute: Boolean, initialPlaceId: String? = null) {
        _uiState.update { it.copy(detailPlace = null, showMapSheet = true, mapDrawRoute = drawRoute, mapInitialPlaceId = initialPlaceId) }
    }
    fun dismissMapSheet() { _uiState.update { it.copy(showMapSheet = false) } }
    fun startPlanWalkthrough() { _uiState.update { it.copy(showActivePlanSheet = true) } }
    fun dismissActivePlanSheet() { _uiState.update { it.copy(showActivePlanSheet = false) } }
    fun toggleQuickThemeMode(currentlyDark: Boolean) {
        viewModelScope.launch { preferencesRepo.setThemeMode(if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK) }
    }
    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { preferencesRepo.setThemeMode(mode) } }
    fun setMaxDistance(km: Float) { viewModelScope.launch { preferencesRepo.setMaxDistance(km) } }
    fun setPreferQuietWorkspaces(enabled: Boolean) { viewModelScope.launch { preferencesRepo.setPreferQuietWorkspaces(enabled) } }
    fun setPrioritiseRewards(enabled: Boolean) { viewModelScope.launch { preferencesRepo.setPrioritiseRewards(enabled) } }
    fun setReducedMotion(enabled: Boolean) { viewModelScope.launch { preferencesRepo.setReducedMotion(enabled) } }
    fun setProactiveSuggestionsEnabled(enabled: Boolean) { viewModelScope.launch { preferencesRepo.setProactiveSuggestionsEnabled(enabled) } }
    fun consumeSnackbar() { _uiState.update { it.copy(snackbarMessage = null) } }

    // ─── Haggler Negotiation Marketplace Actions (HAG-01 through HAG-07) ───

    fun openDealsWithDraft(rawPrompt: String) {
        val trimmed = rawPrompt.trim()
        if (trimmed.isEmpty()) {
            selectScreen(PlatformScreen.DEALS)
            return
        }
        marketplaceStore.prepareDealDraft(trimmed, preferences.value.maxDistanceKm.toDouble())
        _uiState.update {
            it.copy(
                currentScreen = PlatformScreen.DEALS,
                queryInput = "",
                snackbarMessage = "Review extracted deal details before sending.",
            )
        }
    }

    fun prepareDealDraft(rawPrompt: String) {
        marketplaceStore.prepareDealDraft(rawPrompt, preferences.value.maxDistanceKm.toDouble())
    }

    fun clearDealDraft() {
        marketplaceStore.clearDraft()
    }

    fun confirmAndBroadcastDeal(intent: ParsedDealIntent) {
        val result = marketplaceStore.confirmAndBroadcastRequest(intent)
        result.fold(
            onSuccess = { req ->
                val count = req.matchedMerchantIds.size
                _uiState.update {
                    it.copy(snackbarMessage = "Deal request sent to $count eligible nearby businesses.")
                }
            },
            onFailure = { err ->
                _uiState.update { it.copy(snackbarMessage = err.message ?: "Could not broadcast request.") }
            },
        )
    }

    fun submitShopperCounterOffer(offerId: String, priceInr: Int, note: String) {
        marketplaceStore.submitShopperCounterOffer(offerId, priceInr, note).fold(
            onSuccess = { reply ->
                _uiState.update { it.copy(snackbarMessage = "Counteroffer v${reply.version} sent (${reply.status.label}).") }
            },
            onFailure = { err ->
                _uiState.update { it.copy(snackbarMessage = err.message ?: "Counteroffer failed.") }
            },
        )
    }

    fun acceptMerchantOffer(offerId: String) {
        marketplaceStore.acceptOfferIdempotent(offerId).fold(
            onSuccess = { voucher ->
                _uiState.update {
                    it.copy(snackbarMessage = "Signed QR voucher ${voucher.displayCode} ready to redeem.")
                }
            },
            onFailure = { err ->
                _uiState.update { it.copy(snackbarMessage = err.message ?: "Could not accept offer.") }
            },
        )
    }

    fun cancelDealRequest(requestId: String) {
        marketplaceStore.cancelRequest(requestId)
        _uiState.update { it.copy(snackbarMessage = "Deal request cancelled.") }
    }

    fun selectActiveMerchant(merchantId: String) {
        marketplaceStore.setActiveMerchant(merchantId)
        _lastVoucherVerification.value = null
    }

    fun submitMerchantResponse(
        requestId: String,
        status: OfferStatus,
        priceInr: Int,
        inclusions: String,
        conditions: String,
    ) {
        val merchantId = marketplaceStore.state.value.activeMerchantId
        marketplaceStore.submitMerchantResponse(requestId, merchantId, status, priceInr, inclusions, conditions).fold(
            onSuccess = { offer ->
                _uiState.update { it.copy(snackbarMessage = "Sent ${offer.status.label} (v${offer.version}).") }
            },
            onFailure = { err ->
                _uiState.update { it.copy(snackbarMessage = err.message ?: "Could not send response.") }
            },
        )
    }

    fun verifyMerchantQrVoucher(codeOrPayload: String) {
        val merchantId = marketplaceStore.state.value.activeMerchantId
        val result = marketplaceStore.verifyAndRedeemVoucher(codeOrPayload, merchantId)
        _lastVoucherVerification.value = result
        _uiState.update {
            it.copy(
                snackbarMessage = when (result) {
                    is RedemptionVerificationResult.Success -> "Verified visit recorded (${result.voucher.displayCode})."
                    is RedemptionVerificationResult.Failure -> result.reason
                },
            )
        }
    }

    fun confirmMerchantPurchase(voucherId: String, amountInr: Int) {
        val merchantId = marketplaceStore.state.value.activeMerchantId
        marketplaceStore.confirmVoucherPurchase(voucherId, amountInr, merchantId).fold(
            onSuccess = {
                _uiState.update { it.copy(snackbarMessage = "Purchase ₹$amountInr confirmed separately.") }
            },
            onFailure = { err ->
                _uiState.update { it.copy(snackbarMessage = err.message ?: "Could not confirm purchase.") }
            },
        )
    }

    fun currentMerchantPolicy(): MerchantNegotiationPolicy? =
        marketplaceStore.getConfidentialPolicyForMerchant(marketplaceStore.state.value.activeMerchantId)

    fun currentMerchantAnalytics(): MerchantAnalytics =
        marketplaceStore.computeMerchantAnalytics(marketplaceStore.state.value.activeMerchantId)

    fun currentNorthStarMetrics(): MarketplaceNorthStarMetrics =
        marketplaceStore.computeNorthStarMetrics()

    fun updateMerchantPolicy(policy: MerchantNegotiationPolicy) {
        marketplaceStore.updateMerchantPolicy(policy)
        _uiState.update { it.copy(snackbarMessage = "Merchant rules saved (minimum floor stays private).") }
    }

    fun toggleAlertSubscription(alertId: String) = marketplaceStore.toggleAlertEnabled(alertId)
    fun addAlertSubscription(type: AlertTargetType, label: String) = marketplaceStore.addAlertSubscription(type, label)
    fun unsubscribeAlert(alertId: String) = marketplaceStore.unsubscribeAlert(alertId)

    fun castGroupVote(groupPlanId: String, memberName: String, optionId: String) =
        marketplaceStore.castGroupVote(groupPlanId, memberName, optionId)

    fun approveGroupPlanOption(groupPlanId: String, optionId: String) {
        marketplaceStore.approveGroupPlanOption(groupPlanId, optionId)
        _uiState.update { it.copy(snackbarMessage = "Organiser approved option for group request.") }
    }

    fun launchDealFromGroupPlan(groupPlan: GroupPlan) {
        val chosen = groupPlan.options.find { it.id == groupPlan.organiserApprovedOptionId }
            ?: groupPlan.winningOption()
        val prompt = "${chosen?.summary ?: "Group café package"} for ${groupPlan.groupSize} under ₹${groupPlan.sharedBudgetInr} ${groupPlan.timeWindow}"
        marketplaceStore.prepareDealDraft(prompt, preferences.value.maxDistanceKm.toDouble())
        _uiState.update { it.copy(snackbarMessage = "Group request ready for final confirmation.") }
    }

    fun submitVerifiedReview(voucherId: String, rating: Int, comment: String) {
        marketplaceStore.submitVerifiedReview(voucherId, rating, comment).fold(
            onSuccess = { _uiState.update { it.copy(snackbarMessage = "Verified redemption review published.") } },
            onFailure = { err -> _uiState.update { it.copy(snackbarMessage = err.message ?: "Review blocked.") } },
        )
    }

    fun replyToMerchantReview(reviewId: String, reply: String) {
        marketplaceStore.replyToReview(reviewId, marketplaceStore.state.value.activeMerchantId, reply)
        _uiState.update { it.copy(snackbarMessage = "Reply posted.") }
    }

    fun flagReview(reviewId: String) = marketplaceStore.flagReview(reviewId)

    fun switchRole(role: UserRole) {
        marketplaceStore.setActiveRole(role)
        val screen = when (role) {
            UserRole.SHOPPER -> PlatformScreen.DEALS
            UserRole.MERCHANT -> PlatformScreen.MERCHANT
            UserRole.ADMIN -> PlatformScreen.ACTIVITY
        }
        selectScreen(screen)
    }

    fun notifyCopied(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    private suspend fun persistConversation(turn: BrainTurnResponse) {
        val ids = turn.blocks.filterIsInstance<AdaptiveBlock.RecommendationCardsBlock>()
            .flatMap { b -> b.places.map { it.id } }
        val chips = turn.blocks.filterIsInstance<AdaptiveBlock.FollowUpChipsBlock>()
            .flatMap { it.chips }
        dao.insertConversation(
            ConversationEntity(
                id = turn.id,
                query = turn.userQuery,
                responseSummary = turn.summary,
                placeIdsCsv = ids.joinToString(","),
                chipsPipeSeparated = chips.joinToString("|"),
                timestamp = turn.timestamp,
            ),
        )
    }

    private suspend fun persistActivityLog(record: ActivityLogRecord) {
        dao.insertActivityLog(
            ActivityLogEntity(
                id = record.id,
                title = record.title,
                detail = record.detail,
                agentName = record.agentName,
                toolId = record.toolId,
                stateName = record.state.name,
                evidence = record.evidence,
                modelUsed = record.modelUsed,
                durationMs = record.durationMs,
                timestamp = record.timestamp,
            ),
        )
    }
}

private fun MemoryRecordEntity.toDomain(): MemoryRecord = MemoryRecord(
    id = id,
    type = runCatching { MemoryType.valueOf(typeName) }.getOrDefault(MemoryType.PREFERENCE),
    title = title,
    content = content,
    source = source,
    timestamp = timestamp,
    relevance = relevance,
    confidence = confidence,
    sensitivity = runCatching { SensitivityLevel.valueOf(sensitivityName) }.getOrDefault(SensitivityLevel.LOW),
    retentionPolicy = retentionPolicy,
    isConfirmed = isConfirmed,
    isEnabled = isEnabled,
)
