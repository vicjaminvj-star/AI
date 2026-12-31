package com.example.brain.gateway

import android.util.Log
import com.example.brain.models.ModelGatewayMetrics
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeout

private const val TAG = "ModelGateway"
private const val HYDROGEN_MODEL = "gemini-4-hydrogen"
private const val FLASH_LITE_MODEL = "gemini-3.5-flash-lite"

// Split budgets tuned for responsive interactive UX (<= 45s worst case)
private const val FAST_PRIMARY_TIMEOUT_MS = 12_000L
private const val FAST_FALLBACK_TIMEOUT_MS = 20_000L
private const val REASONING_PRIMARY_TIMEOUT_MS = 18_000L
private const val REASONING_FALLBACK_TIMEOUT_MS = 25_000L
private const val MAX_OUTPUT_TOKENS = 4096

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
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

enum class RoutingTier {
    RECOMMENDATION,
    PLAN,
    RESEARCH,
}

data class GatewayResponse(
    val rawJson: String,
    val providerLabel: String,
    val modelLabel: String,
    val usedFallback: Boolean,
    val fromCache: Boolean,
    val latencyMs: Long,
)

/**
 * Model-independent AI provider contract.
 * Keeps the Central AI Brain decoupled from any single LLM vendor or proprietary session state.
 */
interface AiModelProvider {
    val providerId: String
    val displayName: String

    suspend fun generateStructuredJson(
        tier: RoutingTier,
        systemInstructionText: String,
        prompt: String,
    ): GatewayResponse
}

/**
 * Firebase AI Logic (Gemini) implementation of [AiModelProvider].
 *
 * Intelligent speed/quality routing:
 * - [RoutingTier.RECOMMENDATION] (interactive discovery/compare): routes directly to
 *   gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) for ultra-fast interactive latency,
 *   with automatic transient failover to gemini-4-hydrogen (ThinkingLevel.LOW).
 * - [RoutingTier.PLAN] & [RoutingTier.RESEARCH] (multi-step reasoning): routes to
 *   gemini-4-hydrogen (ThinkingLevel.LOW) with automatic transient failover to
 *   gemini-3.5-flash-lite (ThinkingLevel.MINIMAL).
 */
class GeminiFirebaseProvider : AiModelProvider {
    override val providerId: String = "firebase_gemini"
    override val displayName: String = "Firebase AI Logic (Gemini)"

    private val sharedSystemText =
        "You are Ask Haggler's AI concierge core. Reply concisely and warmly. " +
            "Use ONLY exact place IDs from the supplied catalogue. " +
            "Never invent live business facts, prices, or completed external actions."

    private val recommendationSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Crisp 1-sentence answer."),
            "placeIds" to Schema.array(
                items = Schema.string(),
                description = "2-3 exact catalogue IDs ranked best-first.",
            ),
            "followUpChips" to Schema.array(
                items = Schema.string(),
                description = "3 short chips (2-3 words).",
            ),
            "insightTitle" to Schema.string(description = "Short rationale title."),
            "keyTakeaways" to Schema.array(
                items = Schema.string(),
                description = "2 crisp bullet points.",
            ),
        ),
    )

    private val planStopSchema = Schema.obj(
        properties = mapOf(
            "placeId" to Schema.string(description = "Exact catalogue ID."),
            "stayMinutes" to Schema.integer(description = "Stay duration in minutes."),
            "travelTip" to Schema.string(description = "Tip (max 8 words)."),
        ),
    )

    private val planSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short title (2-4 words)."),
            "subtitle" to Schema.string(description = "Warm subtitle (4-8 words)."),
            "categoryLabel" to Schema.string(description = "Short category label."),
            "stops" to Schema.array(
                items = planStopSchema,
                description = "2-4 ordered catalogue stops.",
            ),
        ),
    )

    private val researchSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise insight heading."),
            "summary" to Schema.string(description = "2 crisp sentences."),
            "keyPoints" to Schema.array(
                items = Schema.string(),
                description = "3 short takeaway points.",
            ),
            "checklist" to Schema.array(
                items = Schema.string(),
                description = "2-3 short next steps.",
            ),
            "followUpChips" to Schema.array(
                items = Schema.string(),
                description = "3 short follow-up chips.",
            ),
        ),
    )

    private fun configFor(schema: Schema, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = MAX_OUTPUT_TOKENS
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun modelFor(name: String, schema: Schema, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = name,
            generationConfig = configFor(schema, level),
            systemInstruction = content { text(sharedSystemText) },
        )

    // Lazy initialization preserves Firebase startup safety
    private val recFastPrimary by lazy { modelFor(FLASH_LITE_MODEL, recommendationSchema, ThinkingLevel.MINIMAL) }
    private val recFallback by lazy { modelFor(HYDROGEN_MODEL, recommendationSchema, ThinkingLevel.LOW) }
    private val planPrimary by lazy { modelFor(HYDROGEN_MODEL, planSchema, ThinkingLevel.LOW) }
    private val planFallback by lazy { modelFor(FLASH_LITE_MODEL, planSchema, ThinkingLevel.MINIMAL) }
    private val researchPrimary by lazy { modelFor(HYDROGEN_MODEL, researchSchema, ThinkingLevel.LOW) }
    private val researchFallback by lazy { modelFor(FLASH_LITE_MODEL, researchSchema, ThinkingLevel.MINIMAL) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    override suspend fun generateStructuredJson(
        tier: RoutingTier,
        systemInstructionText: String,
        prompt: String,
    ): GatewayResponse {
        val primaryModel: GenerativeModel
        val primaryName: String
        val primaryTimeout: Long
        val fallbackModel: GenerativeModel
        val fallbackName: String
        val fallbackTimeout: Long

        when (tier) {
            RoutingTier.RECOMMENDATION -> {
                primaryModel = recFastPrimary
                primaryName = FLASH_LITE_MODEL
                primaryTimeout = FAST_PRIMARY_TIMEOUT_MS
                fallbackModel = recFallback
                fallbackName = HYDROGEN_MODEL
                fallbackTimeout = FAST_FALLBACK_TIMEOUT_MS
            }
            RoutingTier.PLAN -> {
                primaryModel = planPrimary
                primaryName = HYDROGEN_MODEL
                primaryTimeout = REASONING_PRIMARY_TIMEOUT_MS
                fallbackModel = planFallback
                fallbackName = FLASH_LITE_MODEL
                fallbackTimeout = REASONING_FALLBACK_TIMEOUT_MS
            }
            RoutingTier.RESEARCH -> {
                primaryModel = researchPrimary
                primaryName = HYDROGEN_MODEL
                primaryTimeout = REASONING_PRIMARY_TIMEOUT_MS
                fallbackModel = researchFallback
                fallbackName = FLASH_LITE_MODEL
                fallbackTimeout = REASONING_FALLBACK_TIMEOUT_MS
            }
        }

        val combinedPrompt = if (systemInstructionText.isNotBlank()) {
            "$systemInstructionText\n\n$prompt"
        } else {
            prompt
        }

        val startMs = System.currentTimeMillis()
        var usedFallback = false
        val rawText = try {
            withTimeout(primaryTimeout) { streamCollect(primaryModel, combinedPrompt) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($primaryName) timed out; failing over to $fallbackName", e)
            usedFallback = true
            withTimeout(fallbackTimeout) { streamCollect(fallbackModel, combinedPrompt) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Transient failure on $primaryName; failing over to $fallbackName", e)
            usedFallback = true
            withTimeout(fallbackTimeout) { streamCollect(fallbackModel, combinedPrompt) }
        }

        if (rawText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }

        return GatewayResponse(
            rawJson = rawText,
            providerLabel = displayName,
            modelLabel = if (usedFallback) fallbackName else primaryName,
            usedFallback = usedFallback,
            fromCache = false,
            latencyMs = System.currentTimeMillis() - startMs,
        )
    }

    private suspend fun streamCollect(model: GenerativeModel, prompt: String): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        return buffer.toString()
    }
}

/**
 * Deterministic local mock [AiModelProvider] used strictly for offline automated testing
 * and verifying the model-independent gateway contract without paid API calls.
 * The running app defaults to Haggler-controlled private inference; Gemini remains an explicit opt-in adapter.
 */
class LocalMockAiProvider(
    private val customResponder: ((RoutingTier, String) -> String)? = null,
    private val shouldFailWith: Exception? = null,
) : AiModelProvider {
    override val providerId: String = "local_mock_test"
    override val displayName: String = "Local Mock Provider (Test Adapter)"

    override suspend fun generateStructuredJson(
        tier: RoutingTier,
        systemInstructionText: String,
        prompt: String,
    ): GatewayResponse {
        shouldFailWith?.let { throw it }
        val json = customResponder?.invoke(tier, prompt) ?: when (tier) {
            RoutingTier.RECOMMENDATION ->
                """{"summary":"Mock recommendation verified.","placeIds":["brewlane_cafe","hallucinated_id","daily_bean"],"followUpChips":["Create a plan","Show on map","Compare options"],"insightTitle":"Test Insight","keyTakeaways":["Quiet focus","Sample reward"]}"""
            RoutingTier.PLAN ->
                """{"title":"Test Café Loop","subtitle":"Mock plan verified locally","categoryLabel":"Café Hop","stops":[{"placeId":"brewlane_cafe","stayMinutes":40,"travelTip":"Start here"},{"placeId":"bad_id","stayMinutes":20,"travelTip":"Should be filtered"}]}"""
            RoutingTier.RESEARCH ->
                """{"title":"Test Research Brief","summary":"Synthesized deterministically.","keyPoints":["Point one","Point two"],"checklist":["Step one"],"followUpChips":["Plan a trip","Quiet spots","Compare deals"]}"""
        }
        return GatewayResponse(
            rawJson = json,
            providerLabel = displayName,
            modelLabel = "local-mock",
            usedFallback = false,
            fromCache = false,
            latencyMs = 1L,
        )
    }
}

/**
 * Central Model Gateway handling intelligent routing, normalized LRU response caching,
 * usage monitoring, and provider abstraction.
 */
class ModelGateway(
    private val activeProvider: AiModelProvider = HagglerPrivateInferenceProvider(),
) {
    private val responseCache = LinkedHashMap<String, GatewayResponse>(32, 0.75f, true)

    private val _metrics = MutableStateFlow(
        ModelGatewayMetrics(
            activeProvider = activeProvider.displayName,
            primaryModel = "$FLASH_LITE_MODEL (fast) / $HYDROGEN_MODEL (plan)",
            fallbackModel = "Auto-failover",
        ),
    )
    val metrics: StateFlow<ModelGatewayMetrics> = _metrics.asStateFlow()

    private fun normalizeKey(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

    suspend fun routeStructuredRequest(
        tier: RoutingTier,
        cacheKey: String,
        systemContext: String,
        prompt: String,
        allowCache: Boolean = true,
    ): GatewayResponse {
        val key = "${tier.name}:${normalizeKey(cacheKey)}"
        if (allowCache) {
            synchronized(responseCache) {
                responseCache[key]?.let { cached ->
                    _metrics.update { it.copy(cacheHits = it.cacheHits + 1, lastLatencyMs = 2L) }
                    return cached.copy(fromCache = true, latencyMs = 2L)
                }
            }
        }

        val response = activeProvider.generateStructuredJson(
            tier = tier,
            systemInstructionText = systemContext,
            prompt = prompt,
        )

        val estimatedTokens = ((prompt.length + response.rawJson.length) / 4).coerceAtLeast(1)
        _metrics.update {
            it.copy(
                totalRequests = it.totalRequests + 1,
                fallbackCount = it.fallbackCount + if (response.usedFallback) 1 else 0,
                estimatedTokensUsed = it.estimatedTokensUsed + estimatedTokens,
                lastLatencyMs = response.latencyMs,
            )
        }

        if (allowCache) {
            synchronized(responseCache) {
                if (responseCache.size >= 40) {
                    val first = responseCache.entries.firstOrNull()?.key
                    if (first != null) responseCache.remove(first)
                }
                responseCache[key] = response
            }
        }
        return response
    }

    fun clearCache() {
        synchronized(responseCache) { responseCache.clear() }
    }
}
