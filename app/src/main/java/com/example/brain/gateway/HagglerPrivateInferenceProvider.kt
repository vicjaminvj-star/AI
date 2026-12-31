package com.example.brain.gateway

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Adapter for Haggler-controlled private inference.
 *
 * This adapter deliberately has no vendor endpoint, API key, or external-provider
 * fallback baked in. Configure it only with an HTTPS endpoint operated/controlled
 * by Haggler after the inference service, model license, auth and privacy controls
 * have been reviewed. An empty endpoint fails closed instead of silently routing
 * prompts to a hosted third-party model.
 *
 * Expected service contract:
 * POST /v1/generate-structured
 * JSON request: { "tier": "...", "systemInstruction": "...", "prompt": "..." }
 * JSON response: { "output": "...", "model": "...", "latencyMs": 123 }
 */
class HagglerPrivateInferenceProvider(
    private val endpoint: String = "",
    private val bearerToken: (() -> String?) = { null },
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build(),
) : AiModelProvider {
    override val providerId: String = "haggler_private_inference"
    override val displayName: String = "Haggler Private Inference (not yet configured)"

    override suspend fun generateStructuredJson(
        tier: RoutingTier,
        systemInstructionText: String,
        prompt: String,
    ): GatewayResponse = withContext(Dispatchers.IO) {
        require(endpoint.startsWith("https://")) {
            "Haggler private inference is not configured. No external AI provider fallback is permitted."
        }

        val payload = JSONObject()
            .put("tier", tier.name)
            .put("systemInstruction", systemInstructionText)
            .put("prompt", prompt)
            .toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())

        val requestBuilder = Request.Builder()
            .url(endpoint.trimEnd('/') + "/v1/generate-structured")
            .post(payload)
            .header("Accept", "application/json")
        bearerToken()?.takeIf { it.isNotBlank() }?.let {
            requestBuilder.header("Authorization", "Bearer $it")
        }

        client.newCall(requestBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Haggler private inference returned HTTP ${response.code}.")
            }
            val body = response.body?.string().orEmpty()
            val json = JSONObject(body)
            val output = json.optString("output").trim()
            require(output.isNotEmpty()) { "Haggler private inference returned an empty output." }
            GatewayResponse(
                rawJson = output,
                providerLabel = displayName,
                modelLabel = json.optString("model", "haggler-private-model"),
                usedFallback = false,
                fromCache = false,
                latencyMs = json.optLong("latencyMs", 0L),
            )
        }
    }
}
