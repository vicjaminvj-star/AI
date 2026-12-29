package com.example.data.repository

import android.util.Log
import com.example.data.model.ConciergePlan
import com.example.data.model.ConversationEntry
import com.example.data.model.NeighbourhoodPlace
import com.example.data.model.PlanStop
import com.example.data.model.UserPreferences
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "FirebaseAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val STRUCTURED_MAX_OUTPUT_TOKENS = 4096

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

/**
 * Live Gemini concierge implementation powered by Firebase AI Logic.
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic transient failover
 * to gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) and strict structured JSON schemas.
 * Grounds all place selections strictly in [DemoCatalogue] so live business claims
 * are never fabricated.
 */
class FirebaseAiRepository : AiRepository {
    override val isLiveAiConnected: Boolean = true

    private val catalogueSummary: String by lazy {
        DemoCatalogue.allPlaces.joinToString("\n") { p ->
            "- id=${p.id} | name=${p.name} | category=${p.category.label} | distance=${p.distanceLabel} " +
                "| rating=${p.rating} (${p.reviewCount}) | noise=${p.noiseLevel} | wifi=${p.wifiInfo} " +
                "| offer=${p.offer.badgeValue} ${p.offer.badgeSuffix} | verified=${p.offer.verifiedVisit} " +
                "| stay=${p.suggestedStayLabel} (${p.suggestedStayMinutes}m) | tags=${p.tags.joinToString(",")}"
        }
    }

    private val sharedSystemInstruction by lazy {
        content {
            text(
                "You are Ask Haggler, a calm, refined neighbourhood AI concierge. " +
                    "Write concise, warm, human-friendly summaries (1-2 short sentences max). " +
                    "CRITICAL: Only recommend place IDs that exist verbatim in the provided sample neighbourhood catalogue. " +
                    "Never invent places, ratings, prices, or live offers. Make clear when helpful that listings are sample data.",
            )
        }
    }

    private val recommendationSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(
                description = "A concise 1-2 sentence warm concierge response summarizing why these places fit the user's request.",
            ),
            "placeIds" to Schema.array(
                items = Schema.string(),
                description = "Between 2 and 4 exact place IDs from the provided catalogue ordered by best match.",
            ),
            "followUpChips" to Schema.array(
                items = Schema.string(),
                description = "Exactly 3 concise action chip labels (2-4 words each), first one starting a plan (e.g. 'Plan a café hop').",
            ),
        ),
    )

    private val planStopSchema = Schema.obj(
        properties = mapOf(
            "placeId" to Schema.string(description = "Exact place ID from the provided catalogue."),
            "stayMinutes" to Schema.integer(description = "Suggested visit duration in minutes."),
            "travelTip" to Schema.string(description = "Short 1-line helpful arrival or walking tip (max 10 words)."),
        ),
    )

    private val planSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short elegant plan title (2-4 words, e.g. 'Your Café Plan')."),
            "subtitle" to Schema.string(description = "Short warm subtitle (5-9 words)."),
            "categoryLabel" to Schema.string(description = "Category label such as 'Café Hop', 'Shopping', or 'Local Events'."),
            "stops" to Schema.array(
                items = planStopSchema,
                description = "Ordered itinerary stops (1 to 5 items) using only exact IDs from the provided catalogue.",
            ),
        ),
    )

    private fun structuredConfig(schema: Schema, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = STRUCTURED_MAX_OUTPUT_TOKENS
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryRecModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = structuredConfig(recommendationSchema, ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction,
        )
    }

    private val fallbackRecModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = structuredConfig(recommendationSchema, ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction,
        )
    }

    private val primaryPlanModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = structuredConfig(planSchema, ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction,
        )
    }

    private val fallbackPlanModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = structuredConfig(planSchema, ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String,
    ): String {
        val raw = runWithFallback(primary = primary, fallback = fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }
        if (raw.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
        return raw
    }

    override suspend fun interpretQuery(
        query: String,
        preferences: UserPreferences,
        previousEntry: ConversationEntry?,
    ): ConversationEntry {
        val contextLine = previousEntry?.let {
            "Previous turn: user asked \"${it.query}\" and saw IDs [${it.recommendedPlaceIds.joinToString(", ")}]."
        } ?: "No prior turn in this session."

        val prompt = """
            User request: "$query"
            $contextLine
            User preferences: maxRadius=${preferences.maxDistanceKm}km, preferQuietWorkspaces=${preferences.preferQuietWorkspaces}, prioritiseRewards=${preferences.prioritiseRewards}, area=${preferences.neighbourhoodLabel}.

            Available sample neighbourhood catalogue (pick IDs ONLY from this list):
            $catalogueSummary

            Select the 3 best matching place IDs (or 2-4 if strongly requested) and write a crisp concierge summary plus 3 short follow-up chip labels.
        """.trimIndent()

        val jsonText = streamJson(primaryRecModel, fallbackRecModel, prompt)
        val json = JSONObject(jsonText)
        val summary = json.getString("summary").trim()

        val rawIds = json.getJSONArray("placeIds")
        val validIds = buildList {
            for (i in 0 until rawIds.length()) {
                val id = rawIds.getString(i).trim()
                if (DemoCatalogue.byId(id) != null && id !in this) {
                    add(id)
                }
            }
        }
        if (validIds.isEmpty()) {
            throw IllegalStateException("Gemini did not return any matching catalogue places.")
        }

        val rawChips = json.optJSONArray("followUpChips")
        val chips = buildList {
            if (rawChips != null) {
                for (i in 0 until rawChips.length()) {
                    val label = rawChips.optString(i).trim()
                    if (label.isNotEmpty()) add(label)
                }
            }
        }.ifEmpty { listOf("Create a plan", "More like this", "Show on map") }

        return ConversationEntry(
            id = UUID.randomUUID().toString(),
            query = query.trim(),
            responseSummary = summary,
            recommendedPlaceIds = validIds,
            followUpChips = chips.take(3),
            isDemoResponse = false,
        )
    }

    override suspend fun buildPlan(
        queryContext: String,
        places: List<NeighbourhoodPlace>,
        preferences: UserPreferences,
    ): ConciergePlan {
        val candidateIds = places.joinToString(", ") { it.id }
        val prompt = """
            Build an ordered multi-stop neighbourhood itinerary based on context: "$queryContext".
            Recommended starting places: [$candidateIds].
            Preferences: preferQuietWorkspaces=${preferences.preferQuietWorkspaces}, prioritiseRewards=${preferences.prioritiseRewards}.

            Available sample neighbourhood catalogue (use ONLY exact IDs from here):
            $catalogueSummary

            Order 2 to 4 cohesive stops for a pleasant route with realistic stay minutes and a short travelTip for each stop.
        """.trimIndent()

        return parsePlanResponse(streamJson(primaryPlanModel, fallbackPlanModel, prompt))
    }

    override suspend fun refinePlan(
        currentPlan: ConciergePlan,
        instruction: String,
        preferences: UserPreferences,
    ): ConciergePlan {
        val currentStopsDesc = currentPlan.stops.mapIndexed { idx, s ->
            "${idx + 1}. id=${s.place.id} (${s.place.name}, stay=${s.estimatedStayMinutes}m)"
        }.joinToString("\n")

        val prompt = """
            Refine this existing itinerary according to the user's instruction.
            Current plan title: "${currentPlan.title}"
            Current stops:
            $currentStopsDesc

            User refinement instruction: "$instruction"
            Preferences: maxRadius=${preferences.maxDistanceKm}km, preferQuietWorkspaces=${preferences.preferQuietWorkspaces}, prioritiseRewards=${preferences.prioritiseRewards}.

            Available sample neighbourhood catalogue (use ONLY exact IDs from here):
            $catalogueSummary

            Return the updated plan JSON with cohesive ordering, title, subtitle, categoryLabel, and stops.
        """.trimIndent()

        return parsePlanResponse(streamJson(primaryPlanModel, fallbackPlanModel, prompt))
    }

    private fun parsePlanResponse(jsonText: String): ConciergePlan {
        val json = JSONObject(jsonText)
        val title = json.getString("title").trim()
        val subtitle = json.getString("subtitle").trim()
        val categoryLabel = json.optString("categoryLabel", "Plan").trim().ifEmpty { "Plan" }
        val stopsArray = json.getJSONArray("stops")

        val stops = buildList {
            for (i in 0 until stopsArray.length()) {
                val obj = stopsArray.getJSONObject(i)
                val placeId = obj.getString("placeId").trim()
                val place = DemoCatalogue.byId(placeId) ?: continue
                val stayMinutes = obj.optInt("stayMinutes", place.suggestedStayMinutes)
                    .coerceIn(15, 180)
                val tip = obj.optString("travelTip", "").trim()
                    .ifEmpty {
                        if (size == 0) "Start here · ${place.hours}" else "Short walk from stop $size"
                    }
                add(
                    PlanStop(
                        stopId = "${place.id}_${size}_${System.currentTimeMillis()}",
                        place = place,
                        estimatedLegKm = place.distanceKm,
                        estimatedStayMinutes = stayMinutes,
                        stayLabel = "$stayMinutes min",
                        travelTip = tip,
                    ),
                )
            }
        }

        if (stops.isEmpty()) {
            throw IllegalStateException("Gemini did not return valid stops for the plan.")
        }

        return ConciergePlan(
            id = "plan_${System.currentTimeMillis()}",
            title = title,
            subtitle = subtitle,
            categoryLabel = categoryLabel,
            stops = stops,
            isSaved = false,
            isDemoAiGenerated = false,
        )
    }
}
