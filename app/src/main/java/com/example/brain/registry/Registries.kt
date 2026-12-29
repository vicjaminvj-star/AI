package com.example.brain.registry

import com.example.brain.models.AgentId
import com.example.brain.models.AgentSpec
import com.example.brain.models.ToolSpec

/**
 * Registry of all 11 specialised AI agents operating under the Central AI Brain.
 */
object AgentRegistry {
    val allSpecs: List<AgentSpec> = listOf(
        AgentSpec(
            id = AgentId.RESEARCH,
            responsibility = "Synthesises concise summaries, highlights trade-offs, and attaches source provenance.",
            permittedTools = listOf("search_catalogue"),
            maxSteps = 3,
        ),
        AgentSpec(
            id = AgentId.DISCOVERY,
            responsibility = "Finds relevant nearby places, offers, and local events within user radius.",
            permittedTools = listOf("search_catalogue", "open_map"),
            maxSteps = 3,
        ),
        AgentSpec(
            id = AgentId.PERSONAL_ASSISTANT,
            responsibility = "Handles personal reminders, follow-ups, and conversational continuity.",
            permittedTools = listOf("save_memory", "schedule_reminder_preview"),
            maxSteps = 2,
        ),
        AgentSpec(
            id = AgentId.PLANNING,
            responsibility = "Transforms goals into editable multi-stop routes and sequenced checklists.",
            permittedTools = listOf("build_plan", "refine_plan"),
            maxSteps = 4,
        ),
        AgentSpec(
            id = AgentId.ANALYSIS,
            responsibility = "Compares options deterministically across distance, acoustics, rating, and rewards.",
            permittedTools = listOf("compare_options"),
            maxSteps = 2,
        ),
        AgentSpec(
            id = AgentId.RECOMMENDATION,
            responsibility = "Ranks and tailors suggestions using confirmed preferences and explicit feedback.",
            permittedTools = listOf("search_catalogue", "bookmark_place"),
            maxSteps = 2,
        ),
        AgentSpec(
            id = AgentId.COMMUNICATION,
            responsibility = "Formats calm, adaptive summaries respecting tone and quiet-hour policies.",
            permittedTools = listOf("schedule_reminder_preview"),
            maxSteps = 1,
            requiresSupervisor = true,
        ),
        AgentSpec(
            id = AgentId.EXECUTION,
            responsibility = "Runs explicitly approved state-changing tools with evidence capture.",
            permittedTools = listOf("bookmark_place", "save_memory", "schedule_reminder_preview"),
            maxSteps = 2,
            requiresSupervisor = true,
        ),
        AgentSpec(
            id = AgentId.VERIFICATION,
            responsibility = "Validates returned place IDs, constraints, and execution evidence before display.",
            permittedTools = listOf("search_catalogue"),
            maxSteps = 1,
        ),
        AgentSpec(
            id = AgentId.MEMORY,
            responsibility = "Retrieves only relevant enabled memories and proposes updates for user consent.",
            permittedTools = listOf("save_memory"),
            maxSteps = 2,
            requiresSupervisor = true,
        ),
        AgentSpec(
            id = AgentId.SECURITY_POLICY,
            responsibility = "Checks prompt-injection risk, least-privilege permissions, and approval gates.",
            permittedTools = emptyList(),
            maxSteps = 1,
        ),
    )

    fun byId(id: AgentId): AgentSpec = allSpecs.first { it.id == id }
}

/**
 * Registry of all authorised tools available to Brain-coordinated agents.
 */
object ToolRegistry {
    val allTools: List<ToolSpec> = listOf(
        ToolSpec(
            toolId = "search_catalogue",
            name = "Search Neighbourhood Guide",
            capability = "Read-only lookup across sample local places, deals, and events.",
            requiredPermission = "knowledge.read",
            sideEffectSummary = "None (read-only)",
            requiresApproval = false,
            executionLimitPerSession = 100,
        ),
        ToolSpec(
            toolId = "compare_options",
            name = "Deterministic Option Comparator",
            capability = "Scores candidate places across quietness, proximity, rating, and rewards.",
            requiredPermission = "analysis.read",
            sideEffectSummary = "None (pure calculation)",
            requiresApproval = false,
            executionLimitPerSession = 100,
        ),
        ToolSpec(
            toolId = "build_plan",
            name = "Itinerary & Plan Builder",
            capability = "Creates a structured multi-stop plan with stay durations and travel tips.",
            requiredPermission = "plans.write",
            sideEffectSummary = "Creates editable draft plan in workspace",
            requiresApproval = false,
            executionLimitPerSession = 30,
        ),
        ToolSpec(
            toolId = "refine_plan",
            name = "Plan Refiner",
            capability = "Updates an active plan from natural-language constraints.",
            requiredPermission = "plans.write",
            sideEffectSummary = "Modifies active draft plan",
            requiresApproval = false,
            executionLimitPerSession = 40,
        ),
        ToolSpec(
            toolId = "open_map",
            name = "Schematic Map Inspector",
            capability = "Displays selected places and route lines on interactive map.",
            requiredPermission = "ui.navigate",
            sideEffectSummary = "None (visual presentation)",
            requiresApproval = false,
            executionLimitPerSession = 100,
        ),
        ToolSpec(
            toolId = "bookmark_place",
            name = "Save Place to Personal Space",
            capability = "Persists a place bookmark into local Room storage.",
            requiredPermission = "storage.bookmarks.write",
            sideEffectSummary = "Adds or updates a local bookmark",
            requiresApproval = true,
            executionLimitPerSession = 20,
        ),
        ToolSpec(
            toolId = "save_memory",
            name = "Store Personal Memory",
            capability = "Proposes saving a preference or goal record into persistent AI memory.",
            requiredPermission = "memory.write",
            sideEffectSummary = "Adds persistent memory item visible in My AI Brain",
            requiresApproval = true,
            executionLimitPerSession = 15,
        ),
        ToolSpec(
            toolId = "schedule_reminder_preview",
            name = "Draft Reminder Preview",
            capability = "Prepares an internal reminder note (does not send external notifications).",
            requiredPermission = "reminders.draft",
            sideEffectSummary = "Adds task reminder record to Activity Center",
            requiresApproval = true,
            executionLimitPerSession = 10,
        ),
    )

    fun byId(id: String): ToolSpec? = allTools.find { it.toolId == id }
}
