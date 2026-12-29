package com.example.brain.blueprint

/**
 * Structured registry backing the in-app AI Brain v1.0 Blueprint inspector.
 * Keeps UI status honest and synchronized with real implementation reality.
 */
data class BrainLayerSpec(
    val number: String,
    val title: String,
    val responsibility: String,
)

enum class ModuleStatus(val label: String) {
    IMPLEMENTED("Implemented"),
    LOCAL_DEMO("Local / Demo"),
    PARTIAL("Partial"),
    PLANNED("Planned"),
}

data class BrainModuleSpec(
    val id: String,
    val name: String,
    val priority: String,
    val status: ModuleStatus,
    val note: String,
)

data class MilestoneSpec(
    val code: String,
    val title: String,
    val status: ModuleStatus,
)

object BrainBlueprintRegistry {
    val layers: List<BrainLayerSpec> = listOf(
        BrainLayerSpec("01", "Perception Layer", "Intent detection, context snapshot, and prompt-injection checks"),
        BrainLayerSpec("02", "Cognitive Layer", "Structured memory, knowledge graph, ranking, and reasoning"),
        BrainLayerSpec("03", "Executive Layer", "Planning, 11 specialised agents, model gateway, and gated tools"),
        BrainLayerSpec("04", "Verification Layer", "JSON schema check, catalogue ID verification, and audit evidence"),
        BrainLayerSpec("05", "Adaptation Layer", "User feedback weights, memory confirmation, and on-open cues"),
    )

    val modules: List<BrainModuleSpec> = listOf(
        BrainModuleSpec("BRAIN-01", "Central orchestrator", "P0", ModuleStatus.IMPLEMENTED, "AiBrainOrchestrator lifecycle"),
        BrainModuleSpec("BRAIN-02", "Intent recognition", "P0", ModuleStatus.IMPLEMENTED, "Deterministic objective parser"),
        BrainModuleSpec("BRAIN-03", "Context intelligence", "P0", ModuleStatus.IMPLEMENTED, "Confirmed vs inferred snapshot"),
        BrainModuleSpec("BRAIN-04", "Model-independent gateway", "P0", ModuleStatus.IMPLEMENTED, "Gemini live + LocalMock test adapter"),
        BrainModuleSpec("BRAIN-05", "Adaptive UI engine", "P0", ModuleStatus.IMPLEMENTED, "7 allowlisted Compose blocks"),
        BrainModuleSpec("BRAIN-06", "Personal memory", "P0", ModuleStatus.IMPLEMENTED, "Room v2 + interactive Knowledge Graph"),
        BrainModuleSpec("BRAIN-07", "Knowledge retrieval", "P1", ModuleStatus.LOCAL_DEMO, "Deterministic sample catalogue ranker"),
        BrainModuleSpec("BRAIN-08", "Planning engine", "P1", ModuleStatus.IMPLEMENTED, "Ordered stops + edit & refine"),
        BrainModuleSpec("BRAIN-09", "Agent coordination", "P1", ModuleStatus.PARTIAL, "11 specs routed per intent"),
        BrainModuleSpec("BRAIN-10", "Tool execution", "P1", ModuleStatus.LOCAL_DEMO, "8 scoped local tools w/ approval gates"),
        BrainModuleSpec("BRAIN-11", "Predictive intelligence", "P2", ModuleStatus.PARTIAL, "On-open permission-gated cues"),
        BrainModuleSpec("BRAIN-12", "Background automation", "P2", ModuleStatus.PLANNED, "Requires OS/backend scheduler"),
        BrainModuleSpec("BRAIN-13", "Learning & adaptation", "P2", ModuleStatus.PARTIAL, "Session thumbs-up/down ranking"),
        BrainModuleSpec("BRAIN-14", "Security & governance", "P0", ModuleStatus.IMPLEMENTED, "App Check, injection & consent gates"),
        BrainModuleSpec("BRAIN-15", "Observability & verification", "P0", ModuleStatus.IMPLEMENTED, "Execution trace & audit trail"),
    )

    val milestones: List<MilestoneSpec> = listOf(
        MilestoneSpec("M1", "Working application shell", ModuleStatus.IMPLEMENTED),
        MilestoneSpec("M2", "Central Brain operational", ModuleStatus.IMPLEMENTED),
        MilestoneSpec("M3", "Persistent personal memory", ModuleStatus.IMPLEMENTED),
        MilestoneSpec("M4", "Adaptive visual intelligence", ModuleStatus.IMPLEMENTED),
        MilestoneSpec("M5", "Specialised AI agents", ModuleStatus.PARTIAL),
        MilestoneSpec("M6", "Planning & authorised execution", ModuleStatus.PARTIAL),
        MilestoneSpec("M7", "Proactive intelligence", ModuleStatus.PARTIAL),
        MilestoneSpec("M8", "Security & pilot readiness", ModuleStatus.PLANNED),
    )
}
