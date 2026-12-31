package com.example.data.remote

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Thin, opt-in transport adapter for Haggler's existing Ask Haggler API.
 *
 * The caller supplies the approved staging/production base URL; no endpoint is
 * hardcoded and this adapter never falls back to the demo catalogue on errors.
 * Call from Dispatchers.IO. Auth/session integration is intentionally left to
 * the app's approved Firebase identity/API gateway contract.
 */
data class HagglerAskResponse(
    val ok: Boolean,
    val source: String?,
    val matchedPlaceIds: List<String>,
    val payload: JSONObject,
)

class HagglerApiException(message: String, cause: Throwable? = null) : IOException(message, cause)

class HagglerApiClient(
    private val baseUrl: String,
    private val connectTimeoutMs: Int = 8_000,
    private val readTimeoutMs: Int = 12_000,
) {
    fun ask(query: String, areaSlug: String): HagglerAskResponse {
        require(query.length <= 500) { "Query is too long" }
        require(areaSlug.isNotBlank() && areaSlug.length <= 120) { "Invalid area" }
        val root = baseUrl.trimEnd('/')
        require(root.startsWith("https://")) { "Haggler API must use HTTPS" }

        val connection = (URL("$root/api/ask-haggler").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            doOutput = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        try {
            val request = JSONObject().put("query", query).put("areaSlug", areaSlug)
            connection.outputStream.use { it.write(request.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw HagglerApiException("Haggler inventory request failed (HTTP $status)")
            }
            val json = try {
                JSONObject(body)
            } catch (e: Exception) {
                throw HagglerApiException("Haggler returned an invalid response", e)
            }
            if (json.optBoolean("ok", true).not()) {
                throw HagglerApiException("Haggler inventory is unavailable")
            }
            val places = json.optJSONArray("matchedPlaces")
                ?: throw HagglerApiException("Haggler response is missing matchedPlaces")
            val ids = buildList {
                for (i in 0 until places.length()) {
                    val place = places.optJSONObject(i)
                        ?: throw HagglerApiException("Haggler returned an invalid place")
                    val id = place.optString("id", "")
                    if (id.isBlank()) throw HagglerApiException("Haggler returned a place without an ID")
                    add(id)
                }
            }
            return HagglerAskResponse(
                ok = true,
                source = json.optString("source").takeIf { it.isNotBlank() },
                matchedPlaceIds = ids,
                payload = json,
            )
        } finally {
            connection.disconnect()
        }
    }
}
