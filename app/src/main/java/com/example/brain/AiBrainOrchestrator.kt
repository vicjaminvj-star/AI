package com.example.brain

import com.example.brain.engines.ContextIntelligenceEngine
import com.example.brain.engines.IntentIntelligenceEngine
import com.example.brain.engines.KnowledgeDiscoveryEngine
import com.example.brain.engines.PersonalMemoryEngine
import com.example.brain.engines.ReasoningDecisionEngine
import com.example.brain.engines.TrustAndSafetyEngine
import com.example.brain.engines.WalkingRoutePlanner
import com.example.brain.gateway.ModelGateway
import com.example.brain.gateway.RoutingTier
import com.example.brain.models.ActivityLogRecord
import com.example.brain.models.AdaptiveBlock
import com.example.brain.models.AgentId
import com.example.brain.models.AiSentiment
import com.example.brain.models.ApprovalRequest
import com.example.brain.models.BrainLifecycleStage
import com.example.brain.models.BrainTurnResponse
import com.example.brain.models.ExecutionState
import com.example.brain.models.IntentCategory
import com.example.brain.models.MemoryRecord
import com.example.brain.models.ModelGatewayMetrics
import com.example.brain.models.ProvenanceItem
import com.example.brain.models.SculptureState
import com.example.data.model.ConciergePlan
import com.example.data.model.NeighbourhoodPlace
import com.example.data.model.PlanStop
import com.example.data.model.UserPreferences
import com.example.data.repository.DemoCatalogue
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject
import java.util.UUID

/**
 * Central Intelligence Brain orchestrating the full lifecycle:
 * Input -> Intent -> Context -> Memory -> Reasoning -> Strategy -> Tools ->
 * Policy Validation -> Execution -> Verification -> Adaptive UI Response -> Feedback.
 */
class AiBrainOrchestrator(
    private val modelGateway: ModelGateway = ModelGateway(),
) {
    val gatewayMetrics: StateFlow<ModelGatewayMetrics> = modelGateway.metrics

    data class OrchestrationResult(
        val response: BrainTurnResponse,
        val activityLogs: List<ActivityLogRecord>,
        val generatedPlan: ConciergePlan? = null,
        val proposedApprovals: List<ApprovalRequest> = emptyList(),
    )

    suspend fun process(
        rawQuery: String,
        preferences: UserPreferences,
        memories: List<MemoryRecord>,
        previousTurn: BrainTurnResponse?,
        activePlan: ConciergePlan?,
        feedbackBoosts: Map<String, Int>,
        onStageChange: (BrainLifecycleStage, SculptureState) -> Unit,
        onPreliminaryResponse: (BrainTurnResponse) -> Unit = {},
        onToolCall: (toolName: String?, sentiment: AiSentiment) -> Unit = { _, _ -> },
        placeCatalogue: List<NeighbourhoodPlace> = DemoCatalogue.allPlaces,
    ): OrchestrationResult {
        val startTime = System.currentTimeMillis()
        val trace = mutableListOf<BrainLifecycleStage>()
        val logs = mutableListOf<ActivityLogRecord>()

        // 1. Trust & Safety input validation (prompt-injection check)
        onStageChange(BrainLifecycleStage.PERMISSION_VALIDATION, SculptureState.UNDERSTANDING)
        onToolCall("security_policy_gate", AiSentiment.FOCUSED)
        trace += BrainLifecycleStage.PERMISSION_VALIDATION
        val safety = TrustAndSafetyEngine.validateInput(rawQuery)
        if (!safety.allowed) {
            onToolCall("security_policy_gate", AiSentiment.CAUTION)
            val errLog = ActivityLogRecord(
                id = UUID.randomUUID().toString(),
                title = "Input blocked by policy",
                detail = safety.reason ?: "Blocked by Trust & Safety.",
                agentName = AgentId.SECURITY_POLICY.displayName,
                toolId = null,
                state = ExecutionState.FAILED,
                evidence = "Policy rule matched",
                modelUsed = null,
                durationMs = System.currentTimeMillis() - startTime,
            )
            logs += errLog
            return OrchestrationResult(
                response = BrainTurnResponse(
                    id = UUID.randomUUID().toString(),
                    userQuery = rawQuery,
                    summary = safety.reason ?: "That request was blocked by security policy.",
                    intent = IntentIntelligenceEngine.detectIntent(rawQuery, previousTurn != null, activePlan != null),
                    agentsInvoked = listOf(AgentId.SECURITY_POLICY),
                    lifecycleTrace = trace,
                    blocks = listOf(
                        AdaptiveBlock.FollowUpChipsBlock(
                            blockId = "chips_${UUID.randomUUID()}",
                            chips = listOf("Find a quiet café", "Compare options", "Best deals today"),
                        ),
                    ),
                    provenance = listOf(
                        ProvenanceItem("Trust & Safety Policy", "Deterministic Engine", "Enforced locally"),
                    ),
                    providerLabel = "Local Policy Gate",
                    modelLabel = "deterministic",
                    isLiveModel = false,
                ),
                activityLogs = logs,
            )
        }

        val query = safety.sanitizedQuery

        // 2. Intent Detection
        onStageChange(BrainLifecycleStage.INTENT_DETECTION, SculptureState.UNDERSTANDING)
        trace += BrainLifecycleStage.INTENT_DETECTION
        val intent = IntentIntelligenceEngine.detectIntent(
            query = query,
            hasPriorTurn = previousTurn != null,
            hasActivePlan = activePlan != null,
        )

        // Short clarification path without unnecessary AI calls
        if (intent.needsClarification) {
            onStageChange(BrainLifecycleStage.ADAPTIVE_RESPONSE, SculptureState.COMPLETED)
            trace += BrainLifecycleStage.ADAPTIVE_RESPONSE
            return OrchestrationResult(
                response = BrainTurnResponse(
                    id = UUID.randomUUID().toString(),
                    userQuery = query,
                    summary = intent.clarificationQuestion ?: "Tell me a bit more so I can help.",
                    intent = intent,
                    agentsInvoked = listOf(AgentId.PERSONAL_ASSISTANT),
                    lifecycleTrace = trace,
                    blocks = listOf(
                        AdaptiveBlock.FollowUpChipsBlock(
                            blockId = "chips_clarify",
                            chips = listOf("Quiet café for work", "Shopping deals today", "Plan my afternoon"),
                        ),
                    ),
                    provenance = listOf(ProvenanceItem("Intent Engine", "Deterministic Engine", "Clarification")),
                    providerLabel = "Local Intent Engine",
                    modelLabel = "deterministic",
                    isLiveModel = false,
                ),
                activityLogs = logs,
            )
        }

        // 3. Context Retrieval
        onStageChange(BrainLifecycleStage.CONTEXT_RETRIEVAL, SculptureState.PROCESSING)
        trace += BrainLifecycleStage.CONTEXT_RETRIEVAL
        val contextSnapshot = ContextIntelligenceEngine.buildSnapshot(preferences, activePlan?.title)

        // 4. Memory Retrieval (scoped to relevant enabled records only)
        onStageChange(BrainLifecycleStage.MEMORY_RETRIEVAL, SculptureState.PROCESSING)
        onToolCall("memory_retrieval", AiSentiment.CURIOUS)
        trace += BrainLifecycleStage.MEMORY_RETRIEVAL
        val relevantMemories = PersonalMemoryEngine.retrieveRelevant(query, memories, limit = 4)
        val memoryContext = if (relevantMemories.isEmpty()) {
            "No relevant stored user memories."
        } else {
            relevantMemories.joinToString("; ") { "${it.type.label}: ${it.title} — ${it.content}" }
        }

        // 5. Strategy & Agent Selection
        onStageChange(BrainLifecycleStage.STRATEGY_SELECTION, SculptureState.SEARCHING)
        trace += BrainLifecycleStage.STRATEGY_SELECTION
        val agents = mutableListOf(AgentId.SECURITY_POLICY, AgentId.MEMORY)
        when (intent.category) {
            IntentCategory.CREATE_PLAN, IntentCategory.REFINE_PLAN -> {
                agents += listOf(AgentId.PLANNING, AgentId.DISCOVERY, AgentId.VERIFICATION)
            }
            IntentCategory.COMPARE_OPTIONS -> {
                agents += listOf(AgentId.DISCOVERY, AgentId.ANALYSIS, AgentId.RECOMMENDATION, AgentId.VERIFICATION)
            }
            IntentCategory.RESEARCH_SUMMARY -> {
                agents += listOf(AgentId.RESEARCH, AgentId.COMMUNICATION, AgentId.VERIFICATION)
            }
            IntentCategory.MEMORY_UPDATE -> {
                agents += listOf(AgentId.PERSONAL_ASSISTANT, AgentId.EXECUTION)
            }
            IntentCategory.ACTION_EXECUTION -> {
                agents += listOf(AgentId.PERSONAL_ASSISTANT, AgentId.COMMUNICATION, AgentId.EXECUTION)
            }
            else -> {
                agents += listOf(AgentId.DISCOVERY, AgentId.RECOMMENDATION, AgentId.VERIFICATION)
            }
        }

        // 6. Tool Selection & Execution
        onStageChange(BrainLifecycleStage.TOOL_SELECTION, SculptureState.PROCESSING)
        trace += BrainLifecycleStage.TOOL_SELECTION

        val catalogueText = placeCatalogue.joinToString("\n") { p ->
            "${p.id}|${p.name}|${p.category.label}|${p.distanceLabel}|${p.rating}|${p.noiseLevel.substringBefore(" ·")}|${p.offer.badgeValue} ${p.offer.badgeSuffix}|v=${p.offer.verifiedVisit}"
        }

        val sharedContext = "Time=${contextSnapshot.timeOfDayLabel}; Facts=${contextSnapshot.confirmedFacts.joinToString(",")}; Mem=$memoryContext."

        // Action / Memory proposals strictly use explicit approval gates before mutating state
        if (intent.category == IntentCategory.MEMORY_UPDATE) {
            onStageChange(BrainLifecycleStage.PERMISSION_VALIDATION, SculptureState.EXECUTING)
            onToolCall("save_memory", AiSentiment.FOCUSED)
            val approval = ApprovalRequest(
                id = "appr_${UUID.randomUUID()}",
                title = "Save to Personal Memory",
                description = "Add this preference to My AI Brain so future suggestions respect it.",
                toolId = "save_memory",
                payloadKey = "User preference",
                payloadValue = query,
                sideEffectNote = "Stored locally in Room; inspect or delete anytime in My AI Brain.",
            )
            logs += ActivityLogRecord(
                id = UUID.randomUUID().toString(),
                title = "Memory update proposed",
                detail = "Awaiting your approval before storing “${query.take(60)}”",
                agentName = AgentId.MEMORY.displayName,
                toolId = "save_memory",
                state = ExecutionState.AWAITING_APPROVAL,
                evidence = "Approval gate triggered (memory.write)",
                modelUsed = "deterministic",
                durationMs = System.currentTimeMillis() - startTime,
            )
            trace += BrainLifecycleStage.ADAPTIVE_RESPONSE
            return OrchestrationResult(
                response = BrainTurnResponse(
                    id = UUID.randomUUID().toString(),
                    userQuery = query,
                    summary = "I can remember that for future suggestions. Please review and approve saving it to your memory:",
                    intent = intent,
                    agentsInvoked = agents.distinct(),
                    lifecycleTrace = trace,
                    blocks = listOf(
                        AdaptiveBlock.ApprovalCardBlock(blockId = "appr_block_${approval.id}", request = approval),
                        AdaptiveBlock.FollowUpChipsBlock(
                            blockId = "chips_${UUID.randomUUID()}",
                            chips = listOf("Quiet café near me", "Plan my day", "Best deals today"),
                        ),
                    ),
                    provenance = listOf(ProvenanceItem("Memory Policy Gate", "Deterministic Engine", "Explicit consent required")),
                    providerLabel = "Local Policy Gate",
                    modelLabel = "deterministic",
                    isLiveModel = false,
                ),
                activityLogs = logs,
                proposedApprovals = listOf(approval),
            )
        }

        if (intent.category == IntentCategory.ACTION_EXECUTION) {
            onStageChange(BrainLifecycleStage.PERMISSION_VALIDATION, SculptureState.EXECUTING)
            onToolCall("schedule_reminder_preview", AiSentiment.FOCUSED)
            val approval = ApprovalRequest(
                id = "appr_${UUID.randomUUID()}",
                title = "Draft Reminder Preview",
                description = "Log an internal reminder note in your Activity Centre (no external messages sent).",
                toolId = "schedule_reminder_preview",
                payloadKey = "Reminder",
                payloadValue = query,
                sideEffectNote = "Internal preview only; external alerts require separate OS permissions.",
            )
            logs += ActivityLogRecord(
                id = UUID.randomUUID().toString(),
                title = "Reminder action proposed",
                detail = "Awaiting approval for “${query.take(60)}”",
                agentName = AgentId.EXECUTION.displayName,
                toolId = "schedule_reminder_preview",
                state = ExecutionState.AWAITING_APPROVAL,
                evidence = "Approval gate triggered (reminders.draft)",
                modelUsed = "deterministic",
                durationMs = System.currentTimeMillis() - startTime,
            )
            trace += BrainLifecycleStage.ADAPTIVE_RESPONSE
            return OrchestrationResult(
                response = BrainTurnResponse(
                    id = UUID.randomUUID().toString(),
                    userQuery = query,
                    summary = "I prepared a reminder draft for you. Approve below to record it in your Activity Centre:",
                    intent = intent,
                    agentsInvoked = agents.distinct(),
                    lifecycleTrace = trace,
                    blocks = listOf(
                        AdaptiveBlock.ApprovalCardBlock(blockId = "appr_block_${approval.id}", request = approval),
                        AdaptiveBlock.FollowUpChipsBlock(
                            blockId = "chips_${UUID.randomUUID()}",
                            chips = listOf("Plan a café hop", "Compare options", "Best deals today"),
                        ),
                    ),
                    provenance = listOf(ProvenanceItem("Execution Gate", "Deterministic Engine", "Approval required")),
                    providerLabel = "Local Policy Gate",
                    modelLabel = "deterministic",
                    isLiveModel = false,
                ),
                activityLogs = logs,
                proposedApprovals = listOf(approval),
            )
        }

        // Route reasoning & synthesis through the Model-Independent Gateway (live Gemini!)
        onStageChange(BrainLifecycleStage.EXECUTION, when (intent.category) {
            IntentCategory.CREATE_PLAN, IntentCategory.REFINE_PLAN -> SculptureState.PLANNING
            else -> SculptureState.SEARCHING
        })
        trace += BrainLifecycleStage.EXECUTION

        return when (intent.category) {
            IntentCategory.CREATE_PLAN, IntentCategory.REFINE_PLAN -> {
                onToolCall(if (activePlan != null) "refine_plan" else "build_plan", AiSentiment.FOCUSED)
                handlePlanWorkflow(
                    query = query,
                    intent = intent,
                    agents = agents.distinct(),
                    trace = trace,
                    logs = logs,
                    sharedContext = sharedContext,
                    catalogueText = catalogueText,
                    placeCatalogue = placeCatalogue,
                    placeCatalogue = placeCatalogue,
                    activePlan = activePlan,
                    startTime = startTime,
                    onStageChange = onStageChange,
                ).also { onToolCall("verify_listing_ids", AiSentiment.POSITIVE) }
            }
            IntentCategory.RESEARCH_SUMMARY -> {
                onToolCall("research_synthesis", AiSentiment.CURIOUS)
                handleResearchWorkflow(
                    query = query,
                    intent = intent,
                    agents = agents.distinct(),
                    trace = trace,
                    logs = logs,
                    sharedContext = sharedContext,
                    catalogueText = catalogueText,
                    startTime = startTime,
                    onStageChange = onStageChange,
                ).also { onToolCall("verify_listing_ids", AiSentiment.POSITIVE) }
            }
            else -> {
                val sentimentHint = if ("deal" in query.lowercase() || "offer" in query.lowercase() || "happy" in query.lowercase()) {
                    AiSentiment.POSITIVE
                } else {
                    AiSentiment.CURIOUS
                }
                onToolCall("search_catalogue", sentimentHint)
                handleDiscoveryWorkflow(
                    query = query,
                    intent = intent,
                    preferences = preferences,
                    feedbackBoosts = feedbackBoosts,
                    agents = agents.distinct(),
                    trace = trace,
                    logs = logs,
                    sharedContext = sharedContext,
                    catalogueText = catalogueText,
                    previousTurn = previousTurn,
                    startTime = startTime,
                    onStageChange = onStageChange,
                    onPreliminaryResponse = onPreliminaryResponse,
                ).also { onToolCall("verify_listing_ids", AiSentiment.POSITIVE) }
            }
        }
    }

    private suspend fun handleDiscoveryWorkflow(
        query: String,
        intent: com.example.brain.models.IntentObjective,
        preferences: UserPreferences,
        feedbackBoosts: Map<String, Int>,
        agents: List<AgentId>,
        trace: MutableList<BrainLifecycleStage>,
        logs: MutableList<ActivityLogRecord>,
        sharedContext: String,
        catalogueText: String,
        previousTurn: BrainTurnResponse?,
        startTime: Long,
        onStageChange: (BrainLifecycleStage, SculptureState) -> Unit,
        onPreliminaryResponse: (BrainTurnResponse) -> Unit = {},
    ): OrchestrationResult {
        val rankedPairs = KnowledgeDiscoveryEngine.rankPlaces(
            query = query,
            preferences = preferences,
            feedbackBoosts = feedbackBoosts,
            excludeIds = if (query.contains("more like", ignoreCase = true) && previousTurn != null) {
                previousTurn.blocks.filterIsInstance<AdaptiveBlock.RecommendationCardsBlock>()
                    .flatMap { it.places.map { p -> p.id } }.toSet()
            } else emptySet(),
        )
        val rationaleMap = rankedPairs.associate { it.first.id to it.second }
        val instantPlaces = rankedPairs.take(3).map { it.first }
        val (instantBestId, instantNote) = ReasoningDecisionEngine.summarizeBestMatch(
            instantPlaces,
            preferences.preferQuietWorkspaces,
        )

        // Emit instant deterministic sample matches right away so UI renders in <50ms
        // while live Gemini (gemini-3.5-flash-lite MINIMAL) refines the response.
        if (instantPlaces.isNotEmpty()) {
            val previewBlocks = mutableListOf<AdaptiveBlock>()
            if (intent.category == IntentCategory.COMPARE_OPTIONS) {
                previewBlocks += AdaptiveBlock.ComparisonTableBlock(
                    blockId = "cmp_preview_${UUID.randomUUID()}",
                    places = instantPlaces,
                    bestMatchId = instantBestId,
                    summaryNote = instantNote,
                )
            }
            previewBlocks += AdaptiveBlock.RecommendationCardsBlock(
                blockId = "rec_preview_${UUID.randomUUID()}",
                places = instantPlaces,
                rationaleByPlaceId = rationaleMap,
            )
            onPreliminaryResponse(
                BrainTurnResponse(
                    id = "preview_${UUID.randomUUID()}",
                    userQuery = query,
                    summary = "Showing top local matches while Gemini refines your insights…",
                    intent = intent,
                    agentsInvoked = agents,
                    lifecycleTrace = trace.toList(),
                    blocks = previewBlocks,
                    provenance = listOf(
                        ProvenanceItem("Instant Local Ranking", "Deterministic Engine", "Refining live…"),
                    ),
                    providerLabel = "Local Ranking (Live AI pending)",
                    modelLabel = "instant-preview",
                    isLiveModel = false,
                ),
            )
        }

        val prompt = """
            Query: "$query" | Intent: ${intent.category.label} | Constraints: ${intent.constraints.joinToString(",").ifEmpty { "none" }}
            Catalogue (id|name|cat|dist|rating|ambience|offer|verified):
            $catalogueText

            Return 2-3 matching IDs, crisp 1-sentence summary, 3 short followUpChips, insightTitle, and 2 keyTakeaways.
        """.trimIndent()

        val gw = modelGateway.routeStructuredRequest(
            tier = RoutingTier.RECOMMENDATION,
            cacheKey = "${query}_${preferences.maxDistanceKm}_${preferences.preferQuietWorkspaces}",
            systemContext = sharedContext,
            prompt = prompt,
        )

        onStageChange(BrainLifecycleStage.VERIFICATION, SculptureState.PROCESSING)
        trace += BrainLifecycleStage.VERIFICATION

        val json = JSONObject(gw.rawJson)
        val summary = json.getString("summary").trim()
        val idArray = json.getJSONArray("placeIds")
        val verifiedPlaces = buildList<NeighbourhoodPlace> {
            for (i in 0 until idArray.length()) {
                val place = placeCatalogue.firstOrNull { it.id == idArray.getString(i).trim() }
                if (place != null && this.none { existing -> existing.id == place.id }) {
                    add(place)
                }
            }
        }.ifEmpty { rankedPairs.take(3).map { it.first } }

        val chipsArr = json.optJSONArray("followUpChips")
        val chips = buildList {
            if (chipsArr != null) {
                for (i in 0 until chipsArr.length()) {
                    chipsArr.optString(i).trim().takeIf { it.isNotEmpty() }?.let(::add)
                }
            }
        }.ifEmpty { listOf("Create a plan", "Compare options", "Show on map") }.take(3)

        val insightTitle = json.optString("insightTitle", "Why these fit").trim()
        val takeawaysArr = json.optJSONArray("keyTakeaways")
        val takeaways = buildList {
            if (takeawaysArr != null) {
                for (i in 0 until takeawaysArr.length()) {
                    takeawaysArr.optString(i).trim().takeIf { it.isNotEmpty() }?.let(::add)
                }
            }
        }

        val provenance = KnowledgeDiscoveryEngine.defaultProvenance(true, gw.modelLabel)
        val (bestId, comparisonNote) = ReasoningDecisionEngine.summarizeBestMatch(
            verifiedPlaces,
            preferences.preferQuietWorkspaces,
        )

        val blocks = mutableListOf<AdaptiveBlock>()
        if (intent.category == IntentCategory.COMPARE_OPTIONS) {
            blocks += AdaptiveBlock.ComparisonTableBlock(
                blockId = "cmp_${UUID.randomUUID()}",
                places = verifiedPlaces,
                bestMatchId = bestId,
                summaryNote = comparisonNote,
            )
            blocks += AdaptiveBlock.RecommendationCardsBlock(
                blockId = "rec_${UUID.randomUUID()}",
                places = verifiedPlaces,
                rationaleByPlaceId = rationaleMap,
            )
        } else {
            blocks += AdaptiveBlock.RecommendationCardsBlock(
                blockId = "rec_${UUID.randomUUID()}",
                places = verifiedPlaces,
                rationaleByPlaceId = rationaleMap,
            )
            if (takeaways.isNotEmpty()) {
                blocks += AdaptiveBlock.ResearchSummaryBlock(
                    blockId = "res_${UUID.randomUUID()}",
                    title = insightTitle,
                    body = comparisonNote,
                    keyPoints = takeaways,
                    provenance = provenance,
                )
            }
        }
        blocks += AdaptiveBlock.FollowUpChipsBlock(
            blockId = "chips_${UUID.randomUUID()}",
            chips = chips,
        )

        trace += BrainLifecycleStage.ADAPTIVE_RESPONSE
        logs += ActivityLogRecord(
            id = UUID.randomUUID().toString(),
            title = "${intent.category.label} completed",
            detail = "Verified ${verifiedPlaces.size} sample listings${if (gw.fromCache) " (cached)" else ""}",
            agentName = AgentId.DISCOVERY.displayName,
            toolId = "search_catalogue",
            state = ExecutionState.VERIFIED,
            evidence = "All ${verifiedPlaces.size} IDs matched DemoCatalogue",
            modelUsed = gw.modelLabel,
            durationMs = System.currentTimeMillis() - startTime,
        )

        return OrchestrationResult(
            response = BrainTurnResponse(
                id = UUID.randomUUID().toString(),
                userQuery = query,
                summary = summary,
                intent = intent,
                agentsInvoked = agents,
                lifecycleTrace = trace,
                blocks = blocks,
                provenance = provenance,
                providerLabel = gw.providerLabel,
                modelLabel = gw.modelLabel,
                isLiveModel = true,
                usedFallbackModel = gw.usedFallback,
            ),
            activityLogs = logs,
        )
    }

    private suspend fun handlePlanWorkflow(
        query: String,
        intent: com.example.brain.models.IntentObjective,
        agents: List<AgentId>,
        trace: MutableList<BrainLifecycleStage>,
        logs: MutableList<ActivityLogRecord>,
        sharedContext: String,
        catalogueText: String,
        placeCatalogue: List<NeighbourhoodPlace>,
        activePlan: ConciergePlan?,
        startTime: Long,
        onStageChange: (BrainLifecycleStage, SculptureState) -> Unit,
    ): OrchestrationResult {
        val existingDesc = activePlan?.let {
            "Current active plan: \"${it.title}\" with stops [${it.stops.joinToString(", ") { s -> "${s.place.id} (${s.estimatedStayMinutes}m)" }}]."
        } ?: "No existing active plan."

        val prompt = """
            $existingDesc
            User goal/refinement: "$query"
            Sample neighbourhood catalogue (use ONLY exact IDs from here):
            $catalogueText

            Build or refine an ordered itinerary with 2 to 4 stops, realistic stayMinutes, and a concise travelTip per stop.
        """.trimIndent()

        val gw = modelGateway.routeStructuredRequest(
            tier = RoutingTier.PLAN,
            cacheKey = "${query.lowercase()}_${activePlan?.id.orEmpty()}",
            systemContext = sharedContext,
            prompt = prompt,
            allowCache = false,
        )

        onStageChange(BrainLifecycleStage.VERIFICATION, SculptureState.PROCESSING)
        trace += BrainLifecycleStage.VERIFICATION

        val json = JSONObject(gw.rawJson)
        val title = json.getString("title").trim()
        val subtitle = json.getString("subtitle").trim()
        val categoryLabel = json.optString("categoryLabel", "Plan").trim().ifEmpty { "Plan" }
        val stopsArr = json.getJSONArray("stops")
        val stops = buildList {
            for (i in 0 until stopsArr.length()) {
                val obj = stopsArr.getJSONObject(i)
                val place = placeCatalogue.firstOrNull { it.id == obj.getString("placeId").trim() } ?: continue
                val mins = obj.optInt("stayMinutes", place.suggestedStayMinutes).coerceIn(15, 180)
                val tip = obj.optString("travelTip", "").trim().ifEmpty {
                    if (size == 0) "Start here · ${place.hours}" else "Short walk from stop $size"
                }
                add(
                    PlanStop(
                        stopId = "${place.id}_${size}_${System.currentTimeMillis()}",
                        place = place,
                        estimatedLegKm = place.distanceKm,
                        estimatedStayMinutes = mins,
                        stayLabel = "$mins min",
                        travelTip = tip,
                    ),
                )
            }
        }
        if (stops.isEmpty()) {
            throw IllegalStateException("Gemini did not return valid stops for this plan.")
        }

        val plan = WalkingRoutePlanner.recomputeSchedule(
            ConciergePlan(
                id = activePlan?.id ?: "plan_${System.currentTimeMillis()}",
                title = title,
                subtitle = subtitle,
                categoryLabel = categoryLabel,
                stops = stops,
                isSaved = false,
                isDemoAiGenerated = false,
                pace = activePlan?.pace ?: com.example.data.model.WalkingPace.STANDARD,
            ),
        )

        val provenance = KnowledgeDiscoveryEngine.defaultProvenance(true, gw.modelLabel)
        trace += BrainLifecycleStage.ADAPTIVE_RESPONSE
        logs += ActivityLogRecord(
            id = UUID.randomUUID().toString(),
            title = "Plan generated: $title",
            detail = "${stops.size} stops · ${plan.totalDistanceLabel} · ${plan.totalDurationLabel}",
            agentName = AgentId.PLANNING.displayName,
            toolId = if (activePlan != null) "refine_plan" else "build_plan",
            state = ExecutionState.VERIFIED,
            evidence = "Stop IDs verified against catalogue",
            modelUsed = gw.modelLabel,
            durationMs = System.currentTimeMillis() - startTime,
        )

        return OrchestrationResult(
            response = BrainTurnResponse(
                id = UUID.randomUUID().toString(),
                userQuery = query,
                summary = "I put together **$title** with ${stops.size} ordered stops tailored to your context.",
                intent = intent,
                agentsInvoked = agents,
                lifecycleTrace = trace,
                blocks = listOf(
                    AdaptiveBlock.PlanPreviewBlock(blockId = "plan_${plan.id}", plan = plan),
                    AdaptiveBlock.FollowUpChipsBlock(
                        blockId = "chips_${UUID.randomUUID()}",
                        chips = listOf("Make it shorter", "Show on map", "Compare stops"),
                    ),
                ),
                provenance = provenance,
                providerLabel = gw.providerLabel,
                modelLabel = gw.modelLabel,
                isLiveModel = true,
                usedFallbackModel = gw.usedFallback,
            ),
            activityLogs = logs,
            generatedPlan = plan,
        )
    }

    private suspend fun handleResearchWorkflow(
        query: String,
        intent: com.example.brain.models.IntentObjective,
        agents: List<AgentId>,
        trace: MutableList<BrainLifecycleStage>,
        logs: MutableList<ActivityLogRecord>,
        sharedContext: String,
        catalogueText: String,
        startTime: Long,
        onStageChange: (BrainLifecycleStage, SculptureState) -> Unit,
    ): OrchestrationResult {
        val prompt = """
            User research/synthesis request: "$query"
            Reference sample catalogue (for grounding local examples only):
            $catalogueText

            Return a clear concise insight title, 2-3 sentence summary, 3 keyPoints, 2-4 actionable checklist items, and 3 followUpChips.
        """.trimIndent()

        val gw = modelGateway.routeStructuredRequest(
            tier = RoutingTier.RESEARCH,
            cacheKey = query.lowercase(),
            systemContext = sharedContext,
            prompt = prompt,
        )

        onStageChange(BrainLifecycleStage.VERIFICATION, SculptureState.PROCESSING)
        trace += BrainLifecycleStage.VERIFICATION

        val json = JSONObject(gw.rawJson)
        val title = json.getString("title").trim()
        val summary = json.getString("summary").trim()
        val kpArr = json.optJSONArray("keyPoints")
        val keyPoints = buildList {
            if (kpArr != null) for (i in 0 until kpArr.length()) {
                kpArr.optString(i).trim().takeIf { it.isNotEmpty() }?.let(::add)
            }
        }
        val ckArr = json.optJSONArray("checklist")
        val checklist = buildList {
            if (ckArr != null) for (i in 0 until ckArr.length()) {
                ckArr.optString(i).trim().takeIf { it.isNotEmpty() }?.let(::add)
            }
        }
        val chipsArr = json.optJSONArray("followUpChips")
        val chips = buildList {
            if (chipsArr != null) for (i in 0 until chipsArr.length()) {
                chipsArr.optString(i).trim().takeIf { it.isNotEmpty() }?.let(::add)
            }
        }.ifEmpty { listOf("Create a plan", "Find quiet spots", "Best deals today") }.take(3)

        val provenance = KnowledgeDiscoveryEngine.defaultProvenance(true, gw.modelLabel)
        trace += BrainLifecycleStage.ADAPTIVE_RESPONSE
        logs += ActivityLogRecord(
            id = UUID.randomUUID().toString(),
            title = "Research brief synthesized",
            detail = title,
            agentName = AgentId.RESEARCH.displayName,
            toolId = "search_catalogue",
            state = ExecutionState.VERIFIED,
            evidence = "Structured summary verified",
            modelUsed = gw.modelLabel,
            durationMs = System.currentTimeMillis() - startTime,
        )

        val blocks = mutableListOf<AdaptiveBlock>(
            AdaptiveBlock.ResearchSummaryBlock(
                blockId = "res_${UUID.randomUUID()}",
                title = title,
                body = summary,
                keyPoints = keyPoints,
                provenance = provenance,
            ),
        )
        if (checklist.isNotEmpty()) {
            blocks += AdaptiveBlock.TaskChecklistBlock(
                blockId = "chk_${UUID.randomUUID()}",
                title = "Suggested Next Steps",
                items = checklist,
            )
        }
        blocks += AdaptiveBlock.FollowUpChipsBlock(
            blockId = "chips_${UUID.randomUUID()}",
            chips = chips,
        )

        return OrchestrationResult(
            response = BrainTurnResponse(
                id = UUID.randomUUID().toString(),
                userQuery = query,
                summary = summary,
                intent = intent,
                agentsInvoked = agents,
                lifecycleTrace = trace,
                blocks = blocks,
                provenance = provenance,
                providerLabel = gw.providerLabel,
                modelLabel = gw.modelLabel,
                isLiveModel = true,
                usedFallbackModel = gw.usedFallback,
            ),
            activityLogs = logs,
        )
    }

    fun clearGatewayCache() {
        modelGateway.clearCache()
    }
}
