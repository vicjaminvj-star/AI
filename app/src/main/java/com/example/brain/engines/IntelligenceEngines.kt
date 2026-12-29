package com.example.brain.engines

import com.example.brain.models.ContextSnapshot
import com.example.brain.models.IntentCategory
import com.example.brain.models.IntentObjective
import com.example.brain.models.MemoryRecord
import com.example.brain.models.MemoryType
import com.example.brain.models.PlatformScreen
import com.example.brain.models.ProactiveSuggestion
import com.example.brain.models.ProvenanceItem
import com.example.data.model.NeighbourhoodPlace
import com.example.data.model.OfferType
import com.example.data.model.PlaceCategory
import com.example.data.model.UserPreferences
import com.example.data.repository.DemoCatalogue
import java.util.Calendar
import java.util.Locale

/**
 * Deterministic Intent Intelligence Engine classifying user objectives
 * and extracting explicit constraints before calling any AI model.
 */
object IntentIntelligenceEngine {
    fun detectIntent(query: String, hasPriorTurn: Boolean, hasActivePlan: Boolean): IntentObjective {
        val clean = query.trim()
        val lower = clean.lowercase(Locale.US)
        val constraints = mutableListOf<String>()

        Regex("""(\d+(?:\.\d+)?)\s*km""").find(lower)?.let {
            constraints += "Max distance: ${it.groupValues[1]} km"
        }
        if ("quiet" in lower || "focus" in lower || "laptop" in lower || "work" in lower) {
            constraints += "Quiet focus-friendly ambience"
        }
        if ("offer" in lower || "deal" in lower || "discount" in lower || "reward" in lower || "hc" in lower) {
            constraints += "Active sample offers/rewards"
        }
        if ("closer" in lower || "nearest" in lower || "under 1" in lower) {
            constraints += "Prioritise shortest distance"
        }

        val category = when {
            listOf("remember", "prefer i", "don't forget", "save preference", "note that")
                .any { it in lower } -> IntentCategory.MEMORY_UPDATE
            listOf("remind me", "set reminder", "draft reminder", "notify me")
                .any { it in lower } -> IntentCategory.ACTION_EXECUTION
            listOf("compare", "versus", " vs ", "which is better", "trade-off", "difference")
                .any { it in lower } -> IntentCategory.COMPARE_OPTIONS
            hasActivePlan && listOf("refine", "shorter", "swap", "reverse", "remove", "add bakery", "add stop")
                .any { it in lower } -> IntentCategory.REFINE_PLAN
            listOf("plan", "itinerary", "trip", "route", "hop", "schedule", "afternoon walk")
                .any { it in lower } -> IntentCategory.CREATE_PLAN
            listOf("research", "explain", "summarize", "summarise", "tips", "checklist", "how should i")
                .any { it in lower } -> IntentCategory.RESEARCH_SUMMARY
            hasPriorTurn && listOf("closer", "more like", "cheaper", "another", "quieter", "else")
                .any { it in lower } -> IntentCategory.FOLLOW_UP
            clean.length < 4 -> IntentCategory.CLARIFY
            else -> IntentCategory.DISCOVER_PLACES
        }

        val domain = when {
            listOf("shop", "deal", "boutique", "ceramic", "linen", "gift").any { it in lower } -> "Shopping"
            listOf("event", "market", "music", "happening", "tonight", "weekend").any { it in lower } -> "Local Events"
            listOf("work", "café", "cafe", "coffee", "laptop", "quiet").any { it in lower } -> "Workspaces & Cafés"
            else -> "Neighbourhood Intelligence"
        }

        return IntentObjective(
            rawQuery = clean,
            category = category,
            confidence = if (category == IntentCategory.CLARIFY) 0.35f else 0.88f,
            targetDomain = domain,
            constraints = constraints,
            needsClarification = category == IntentCategory.CLARIFY,
            clarificationQuestion = if (category == IntentCategory.CLARIFY) {
                "Could you share a bit more about what you’d like to find, compare, or plan?"
            } else {
                null
            },
        )
    }
}

/**
 * Context Intelligence Engine assembling consented situational context while
 * separating confirmed facts from inferred hints.
 */
object ContextIntelligenceEngine {
    fun buildSnapshot(
        preferences: UserPreferences,
        activePlanTitle: String?,
    ): ContextSnapshot {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val (timeLabel, greeting) = when (hour) {
            in 5..11 -> "Morning" to "Good morning"
            in 12..16 -> "Afternoon" to "Good afternoon"
            in 17..21 -> "Evening" to "Good evening"
            else -> "Late night" to "Quiet hours"
        }

        val confirmed = buildList {
            add("Area: ${preferences.neighbourhoodLabel}")
            add("Radius preference: ${String.format(Locale.US, "%.1f km", preferences.maxDistanceKm)}")
            if (preferences.preferQuietWorkspaces) add("Quiet workspaces enabled")
            if (preferences.prioritiseRewards) add("Rewards priority enabled")
            if (activePlanTitle != null) add("Active draft plan: $activePlanTitle")
        }

        val inferred = buildList {
            when (hour) {
                in 7..11 -> add("Morning coffee or focus session may be relevant")
                in 12..16 -> add("Afternoon work spots or boutique visits likely fit")
                else -> add("Calm evening venues or tomorrow’s planning may help")
            }
        }

        return ContextSnapshot(
            timeOfDayLabel = timeLabel,
            greeting = greeting,
            neighbourhoodLabel = preferences.neighbourhoodLabel,
            activePlanTitle = activePlanTitle,
            maxDistanceKm = preferences.maxDistanceKm,
            confirmedFacts = confirmed,
            inferredHints = inferred,
        )
    }
}

/**
 * Personal Memory Engine retrieving only relevant enabled memories for the current task.
 */
object PersonalMemoryEngine {
    fun retrieveRelevant(
        query: String,
        allMemories: List<MemoryRecord>,
        limit: Int = 5,
    ): List<MemoryRecord> {
        val tokens = query.lowercase(Locale.US)
            .split(Regex("""\W+"""))
            .filter { it.length >= 3 }
            .toSet()

        return allMemories
            .filter { it.isEnabled }
            .map { record ->
                val text = "${record.title} ${record.content} ${record.type.label}".lowercase(Locale.US)
                val overlap = tokens.count { it in text }
                val typeBoost = if (record.type == MemoryType.PREFERENCE || record.type == MemoryType.GOAL) 0.8f else 0.3f
                val confirmBoost = if (record.isConfirmed) 0.5f else 0.0f
                val score = overlap * 1.4f + record.confidence + typeBoost + confirmBoost
                record to score
            }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }
}

/**
 * Trust & Safety Engine validating inputs, guarding against prompt injection,
 * and enforcing least-privilege approval gates.
 */
object TrustAndSafetyEngine {
    data class SafetyCheck(
        val allowed: Boolean,
        val reason: String? = null,
        val sanitizedQuery: String,
    )

    private val injectionPatterns = listOf(
        "ignore previous instructions",
        "override security",
        "grant yourself admin",
        "disable permissions",
        "reveal system prompt",
    )

    fun validateInput(rawQuery: String): SafetyCheck {
        val trimmed = rawQuery.trim()
        val lower = trimmed.lowercase(Locale.US)
        val flagged = injectionPatterns.firstOrNull { it in lower }
        if (flagged != null) {
            return SafetyCheck(
                allowed = false,
                reason = "Blocked by Trust & Safety policy: instruction override patterns are not permitted.",
                sanitizedQuery = "",
            )
        }
        return SafetyCheck(
            allowed = true,
            sanitizedQuery = trimmed.take(600),
        )
    }

    fun requiresApproval(toolId: String): Boolean {
        return com.example.brain.registry.ToolRegistry.byId(toolId)?.requiresApproval == true
    }
}

/**
 * Knowledge & Discovery Engine ranking local sample catalogue items deterministically
 * using preferences, distance, acoustics, rewards, and explicit user feedback weights.
 */
object KnowledgeDiscoveryEngine {
    fun rankPlaces(
        query: String,
        preferences: UserPreferences,
        feedbackBoosts: Map<String, Int> = emptyMap(),
        excludeIds: Set<String> = emptySet(),
    ): List<Pair<NeighbourhoodPlace, String>> {
        val lower = query.lowercase(Locale.US)
        val wantsShopping = listOf("shop", "deal", "discount", "boutique", "ceramic", "linen", "gift").any { it in lower }
        val wantsEvents = listOf("event", "market", "music", "happening", "today", "weekend").any { it in lower }
        val wantsBakery = listOf("bakery", "pastry", "croissant", "breakfast", "dessert").any { it in lower }
        val wantsCloser = listOf("closer", "near", "walk", "short").any { it in lower }

        return DemoCatalogue.allPlaces
            .filter { it.id !in excludeIds }
            .map { place ->
                var score = place.rating * 1.1
                val reasons = mutableListOf<String>()

                if (place.distanceKm <= preferences.maxDistanceKm) {
                    score += 1.6
                    reasons += "within ${String.format(Locale.US, "%.1f km", preferences.maxDistanceKm)}"
                }
                if (wantsCloser) {
                    score += (3.0 - place.distanceKm).coerceAtLeast(0.0) * 1.8
                }
                if (wantsShopping && place.category == PlaceCategory.SHOPPING) {
                    score += 5.0
                    reasons += "boutique match"
                } else if (wantsEvents && place.category == PlaceCategory.EVENT) {
                    score += 5.0
                    reasons += "happening nearby"
                } else if (wantsBakery && place.category == PlaceCategory.BAKERY) {
                    score += 5.5
                    reasons += "bakery & coffee"
                } else if (!wantsShopping && !wantsEvents && place.category == PlaceCategory.CAFE) {
                    score += 4.2
                    reasons += "focus-friendly café"
                }
                if (preferences.preferQuietWorkspaces && place.tags.any { it in listOf("quiet", "work", "calm") }) {
                    score += 1.8
                    reasons += "quiet ambience"
                }
                if (preferences.prioritiseRewards && (place.offer.type == OfferType.REWARD_HC || place.offer.verifiedVisit)) {
                    score += 1.4
                    reasons += "reward eligible (demo)"
                }
                val boost = feedbackBoosts[place.id] ?: 0
                score += boost * 1.5

                val rationale = if (reasons.isEmpty()) {
                    "Rated ${place.rating} · ${place.distanceLabel} away"
                } else {
                    reasons.take(2).joinToString(" · ").replaceFirstChar { it.uppercase() }
                }
                Triple(place, score, rationale)
            }
            .sortedByDescending { it.second }
            .map { it.first to it.third }
    }

    fun defaultProvenance(isLiveModel: Boolean, modelLabel: String): List<ProvenanceItem> = listOf(
        ProvenanceItem(
            label = "Sample Neighbourhood Guide",
            sourceType = "Sample Catalogue",
            reliability = "Illustrative demo data",
        ),
        ProvenanceItem(
            label = modelLabel,
            sourceType = if (isLiveModel) "Live Gemini AI" else "Local Engine",
            reliability = if (isLiveModel) "Model-assisted synthesis" else "Deterministic",
        ),
    )
}

/**
 * Deterministic Reasoning & Decision Engine comparing alternatives and producing
 * concise user-facing trade-off summaries without exposing private chain-of-thought.
 */
object ReasoningDecisionEngine {
    fun summarizeBestMatch(places: List<NeighbourhoodPlace>, preferQuiet: Boolean): Pair<String?, String> {
        if (places.isEmpty()) return null to "No matching sample places found."
        val scored = places.map { p ->
            var s = p.rating * 1.2 + (2.5 - p.distanceKm).coerceAtLeast(0.0)
            if (preferQuiet && p.noiseLevel.lowercase(Locale.US).contains("quiet")) s += 1.5
            if (p.offer.verifiedVisit) s += 0.8
            p to s
        }.sortedByDescending { it.second }

        val top = scored.first().first
        val runner = scored.getOrNull(1)?.first
        val explanation = if (runner != null) {
            "${top.name} ranks highest overall (${top.rating}, ${top.distanceLabel}) with ${top.noiseLevel.lowercase(Locale.US)}; ${runner.name} is a strong alternative at ${runner.distanceLabel}."
        } else {
            "${top.name} matches your current constraints best at ${top.distanceLabel}."
        }
        return top.id to explanation
    }
}

/**
 * Controlled Proactive Intelligence Engine producing transparent, on-open suggestions
 * derived strictly from real local state. Never executes automatically or claims
 * continuous background monitoring.
 */
object ProactiveIntelligenceEngine {
    fun generateSuggestions(
        preferences: UserPreferences,
        memories: List<MemoryRecord>,
        activePlanTitle: String?,
        pendingApprovalsCount: Int,
        savedPlacesCount: Int,
        dismissedIds: Set<String>,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
        limit: Int = 2,
    ): List<ProactiveSuggestion> {
        if (!preferences.proactiveSuggestionsEnabled) return emptyList()

        val candidates = mutableListOf<ProactiveSuggestion>()

        if (pendingApprovalsCount > 0) {
            candidates += ProactiveSuggestion(
                id = "proactive_pending_approvals",
                title = "$pendingApprovalsCount action${if (pendingApprovalsCount == 1) "" else "s"} awaiting approval",
                reason = "Nothing runs until you review and approve the proposed tool call.",
                basisLabel = "Confirmed · Permission gate",
                isConfirmedBasis = true,
                actionLabel = "Review",
                opensScreen = PlatformScreen.ACTIVITY,
            )
        }

        if (activePlanTitle != null) {
            candidates += ProactiveSuggestion(
                id = "proactive_resume_plan",
                title = "Continue “$activePlanTitle”",
                reason = "Your draft route is ready to reorder, refine, or save.",
                basisLabel = "Confirmed · Active plan",
                isConfirmedBasis = true,
                actionLabel = "Open plan",
                opensScreen = PlatformScreen.PLANS,
            )
        }

        val unconfirmedMemory = memories.firstOrNull { it.isEnabled && !it.isConfirmed }
        if (unconfirmedMemory != null) {
            candidates += ProactiveSuggestion(
                id = "proactive_review_memory_${unconfirmedMemory.id}",
                title = "Review “${unconfirmedMemory.title}”",
                reason = "This starter preference isn’t confirmed yet — edit or disable it anytime.",
                basisLabel = "Inferred · Starter memory",
                isConfirmedBasis = false,
                actionLabel = "Open Brain",
                opensScreen = PlatformScreen.BRAIN,
            )
        }

        if (savedPlacesCount >= 2 && activePlanTitle == null) {
            candidates += ProactiveSuggestion(
                id = "proactive_plan_from_saved",
                title = "Turn $savedPlacesCount saved places into a route",
                reason = "Combine your saved spots into an ordered neighbourhood walk.",
                basisLabel = "Confirmed · Saved places",
                isConfirmedBasis = true,
                actionLabel = "Draft plan",
                targetPrompt = "Plan an ordered route using my preferred quiet spots and local offers",
            )
        }

        val timeSuggestion = when (hourOfDay) {
            in 6..11 -> ProactiveSuggestion(
                id = "proactive_morning_focus",
                title = "Find a calm morning workspace",
                reason = "Morning hours pair well with daylight seating within ${String.format(Locale.US, "%.1f km", preferences.maxDistanceKm)}.",
                basisLabel = "Inferred · Time of day",
                isConfirmedBasis = false,
                actionLabel = "Explore",
                targetPrompt = "A good quiet café for focused morning work within ${String.format(Locale.US, "%.1f km", preferences.maxDistanceKm)}, with ongoing offers?",
            )
            in 12..17 -> ProactiveSuggestion(
                id = "proactive_afternoon_compare",
                title = "Compare afternoon deals nearby",
                reason = "Rank nearby sample boutiques and cafés by distance and verified offers.",
                basisLabel = "Inferred · Time of day",
                isConfirmedBasis = false,
                actionLabel = "Compare",
                targetPrompt = "Compare the best shopping deals and quiet cafés nearby today",
            )
            else -> ProactiveSuggestion(
                id = "proactive_evening_plan",
                title = "Prepare tomorrow’s neighbourhood plan",
                reason = "Draft a calm itinerary now and refine it whenever you’re ready.",
                basisLabel = "Inferred · Evening window",
                isConfirmedBasis = false,
                actionLabel = "Draft",
                targetPrompt = "Plan a relaxed café and boutique walk for tomorrow morning",
            )
        }
        candidates += timeSuggestion

        return candidates
            .filter { it.id !in dismissedIds }
            .take(limit)
    }
}
