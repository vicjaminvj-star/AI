package com.example.brain.models

import com.example.data.model.ConciergePlan
import com.example.data.model.NeighbourhoodPlace

/**
 * Explicit lifecycle stages processed by the Central AI Brain.
 */
enum class BrainLifecycleStage(val label: String) {
    IDLE("Ready"),
    INTENT_DETECTION("Detecting intent"),
    CONTEXT_RETRIEVAL("Gathering context"),
    MEMORY_RETRIEVAL("Checking memory"),
    REASONING("Reasoning"),
    STRATEGY_SELECTION("Selecting strategy"),
    TOOL_SELECTION("Selecting tools"),
    PERMISSION_VALIDATION("Validating policy"),
    EXECUTION("Executing"),
    VERIFICATION("Verifying result"),
    ADAPTIVE_RESPONSE("Composing view"),
    FEEDBACK("Learning feedback"),
}

/**
 * Real application states driving the living organic AI sculpture.
 */
enum class SculptureState(val label: String) {
    IDLE("Calm & ready"),
    LISTENING("Listening"),
    UNDERSTANDING("Understanding"),
    PROCESSING("Thinking"),
    SEARCHING("Searching sources"),
    PLANNING("Building plan"),
    EXECUTING("Executing task"),
    COMPLETED("Resolved"),
    ERROR("Needs attention"),
}

/**
 * Sentiment signals used by the organic AI sculpture to smoothly morph
 * silhouette ratios and shift translucent gradient hues.
 */
enum class AiSentiment(val label: String) {
    CALM("Calm"),
    POSITIVE("Positive"),
    CURIOUS("Exploring"),
    FOCUSED("Focused"),
    CAUTION("Caution"),
}

enum class IntentCategory(val label: String) {
    DISCOVER_PLACES("Discover Places"),
    COMPARE_OPTIONS("Compare Options"),
    CREATE_PLAN("Create Plan"),
    REFINE_PLAN("Refine Plan"),
    RESEARCH_SUMMARY("Research & Insights"),
    MEMORY_UPDATE("Memory Update"),
    ACTION_EXECUTION("Authorised Action"),
    FOLLOW_UP("Contextual Follow-up"),
    CLARIFY("Clarification Needed"),
}

enum class MemoryType(val label: String) {
    WORKING("Working"),
    EPISODIC("Episodic"),
    SEMANTIC("Semantic"),
    PREFERENCE("Preference"),
    PROJECT("Project"),
    DECISION("Decision"),
    GOAL("Goal"),
}

enum class SensitivityLevel(val label: String) {
    LOW("Standard"),
    MEDIUM("Personal"),
    HIGH("Sensitive"),
}

enum class ExecutionState(val label: String) {
    PROPOSED("Proposed"),
    AWAITING_APPROVAL("Awaiting approval"),
    APPROVED("Approved"),
    EXECUTING("Executing"),
    VERIFIED("Verified"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELLED("Cancelled"),
    PARTIAL("Partial"),
}

enum class AgentId(val displayName: String) {
    RESEARCH("Research Agent"),
    DISCOVERY("Discovery Agent"),
    PERSONAL_ASSISTANT("Personal Assistant"),
    PLANNING("Planning Agent"),
    ANALYSIS("Analysis Agent"),
    RECOMMENDATION("Recommendation Agent"),
    COMMUNICATION("Communication Agent"),
    EXECUTION("Execution Agent"),
    VERIFICATION("Verification Agent"),
    MEMORY("Memory Agent"),
    SECURITY_POLICY("Security & Policy Agent"),
}

data class AgentSpec(
    val id: AgentId,
    val responsibility: String,
    val permittedTools: List<String>,
    val maxSteps: Int,
    val requiresSupervisor: Boolean = false,
)

data class ToolSpec(
    val toolId: String,
    val name: String,
    val capability: String,
    val requiredPermission: String,
    val sideEffectSummary: String,
    val requiresApproval: Boolean,
    val executionLimitPerSession: Int,
)

data class MemoryRecord(
    val id: String,
    val type: MemoryType,
    val title: String,
    val content: String,
    val source: String,
    val timestamp: Long,
    val relevance: Float,
    val confidence: Float,
    val sensitivity: SensitivityLevel,
    val retentionPolicy: String,
    val isConfirmed: Boolean,
    val isEnabled: Boolean = true,
)

data class ProvenanceItem(
    val label: String,
    val sourceType: String, // "Sample Catalogue", "User Memory", "Live Gemini AI", "Deterministic Engine"
    val reliability: String,
)

data class IntentObjective(
    val rawQuery: String,
    val category: IntentCategory,
    val confidence: Float,
    val targetDomain: String,
    val constraints: List<String>,
    val needsClarification: Boolean = false,
    val clarificationQuestion: String? = null,
)

data class ContextSnapshot(
    val timeOfDayLabel: String,
    val greeting: String,
    val neighbourhoodLabel: String,
    val activePlanTitle: String?,
    val maxDistanceKm: Float,
    val confirmedFacts: List<String>,
    val inferredHints: List<String>,
)

data class ApprovalRequest(
    val id: String,
    val title: String,
    val description: String,
    val toolId: String,
    val payloadKey: String,
    val payloadValue: String,
    val sideEffectNote: String,
    val state: ExecutionState = ExecutionState.AWAITING_APPROVAL,
    val createdAt: Long = System.currentTimeMillis(),
)

data class ActivityLogRecord(
    val id: String,
    val title: String,
    val detail: String,
    val agentName: String,
    val toolId: String?,
    val state: ExecutionState,
    val evidence: String?,
    val modelUsed: String?,
    val durationMs: Long,
    val timestamp: Long = System.currentTimeMillis(),
)

/**
 * Strict allowlist of prebuilt Adaptive UI components that the Brain may emit.
 * The AI selects component types and validated data only — never arbitrary UI code.
 */
sealed interface AdaptiveBlock {
    val blockId: String

    data class RecommendationCardsBlock(
        override val blockId: String,
        val places: List<NeighbourhoodPlace>,
        val rationaleByPlaceId: Map<String, String>,
    ) : AdaptiveBlock

    data class ComparisonTableBlock(
        override val blockId: String,
        val places: List<NeighbourhoodPlace>,
        val bestMatchId: String?,
        val summaryNote: String,
    ) : AdaptiveBlock

    data class PlanPreviewBlock(
        override val blockId: String,
        val plan: ConciergePlan,
    ) : AdaptiveBlock

    data class ResearchSummaryBlock(
        override val blockId: String,
        val title: String,
        val body: String,
        val keyPoints: List<String>,
        val provenance: List<ProvenanceItem>,
    ) : AdaptiveBlock

    data class ApprovalCardBlock(
        override val blockId: String,
        val request: ApprovalRequest,
    ) : AdaptiveBlock

    data class TaskChecklistBlock(
        override val blockId: String,
        val title: String,
        val items: List<String>,
    ) : AdaptiveBlock

    data class FollowUpChipsBlock(
        override val blockId: String,
        val chips: List<String>,
    ) : AdaptiveBlock
}

data class BrainTurnResponse(
    val id: String,
    val userQuery: String,
    val summary: String,
    val intent: IntentObjective,
    val agentsInvoked: List<AgentId>,
    val lifecycleTrace: List<BrainLifecycleStage>,
    val blocks: List<AdaptiveBlock>,
    val provenance: List<ProvenanceItem>,
    val providerLabel: String,
    val modelLabel: String,
    val isLiveModel: Boolean,
    val usedFallbackModel: Boolean = false,
    val userRating: Int = 0, // -1 rejected, 0 none, +1 helpful
    val timestamp: Long = System.currentTimeMillis(),
)

data class ModelGatewayMetrics(
    val activeProvider: String = "Firebase AI Logic (Gemini)",
    val primaryModel: String = "gemini-4-hydrogen",
    val fallbackModel: String = "gemini-3.5-flash-lite",
    val configuredProviders: List<String> = listOf(
        "Google Gemini (Active)",
        "OpenAI (Adapter ready)",
        "Anthropic Claude (Adapter ready)",
        "Local / Open-Source (Adapter ready)",
    ),
    val totalRequests: Int = 0,
    val cacheHits: Int = 0,
    val fallbackCount: Int = 0,
    val estimatedTokensUsed: Int = 0,
    val lastLatencyMs: Long = 0L,
)

data class ProactiveSuggestion(
    val id: String,
    val title: String,
    val reason: String,
    val basisLabel: String, // e.g., "Confirmed: Active draft plan" or "Inferred: Morning focus window"
    val isConfirmedBasis: Boolean,
    val actionLabel: String,
    val targetPrompt: String? = null,
    val opensScreen: PlatformScreen? = null,
)

data class AuthorizedReminder(
    val id: String,
    val text: String,
    val approvedAt: Long = System.currentTimeMillis(),
)

/**
 * 7 primary screens of the Natural AI Intelligence Platform.
 */
enum class PlatformScreen(val title: String) {
    HOME("Home"),
    DEALS("Offers"),
    MERCHANT("Merchant"),
    WORKSPACE("Workspace"),
    DISCOVER("Discover"),
    PLANS("My Plans"),
    ACTIVITY("Admin"),
    BRAIN("Haggler Brain"),
    PERSONAL("Personal Space"),
}
