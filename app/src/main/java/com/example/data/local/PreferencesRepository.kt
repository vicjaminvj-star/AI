package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.conciergePrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ask_haggler_prefs",
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MAX_DISTANCE = floatPreferencesKey("max_distance_km")
        val QUIET_WORK = booleanPreferencesKey("prefer_quiet_workspaces")
        val PRIORITISE_REWARDS = booleanPreferencesKey("prioritise_rewards")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val PROACTIVE_SUGGESTIONS = booleanPreferencesKey("proactive_suggestions_enabled")
        val NEIGHBOURHOOD = stringPreferencesKey("neighbourhood_label")
        val RSVPED_EVENT_IDS = stringSetPreferencesKey("rsvped_community_event_ids")
        val CLAIMED_DEAL_IDS = stringSetPreferencesKey("claimed_coupon_deal_ids")
    }

    val preferencesFlow: Flow<UserPreferences> = context.conciergePrefsDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val theme = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.DARK)
        UserPreferences(
            themeMode = theme,
            maxDistanceKm = prefs[Keys.MAX_DISTANCE] ?: 2.5f,
            preferQuietWorkspaces = prefs[Keys.QUIET_WORK] ?: true,
            prioritiseRewards = prefs[Keys.PRIORITISE_REWARDS] ?: true,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            proactiveSuggestionsEnabled = prefs[Keys.PROACTIVE_SUGGESTIONS] ?: true,
            neighbourhoodLabel = prefs[Keys.NEIGHBOURHOOD] ?: "Central District (Demo)",
        )
    }

    val rsvpedEventIdsFlow: Flow<Set<String>> = context.conciergePrefsDataStore.data.map { prefs ->
        prefs[Keys.RSVPED_EVENT_IDS] ?: emptySet()
    }

    val claimedDealIdsFlow: Flow<Set<String>> = context.conciergePrefsDataStore.data.map { prefs ->
        prefs[Keys.CLAIMED_DEAL_IDS] ?: emptySet()
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.conciergePrefsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setMaxDistance(km: Float) {
        context.conciergePrefsDataStore.edit { it[Keys.MAX_DISTANCE] = km.coerceIn(0.8f, 5.0f) }
    }

    suspend fun setPreferQuietWorkspaces(enabled: Boolean) {
        context.conciergePrefsDataStore.edit { it[Keys.QUIET_WORK] = enabled }
    }

    suspend fun setPrioritiseRewards(enabled: Boolean) {
        context.conciergePrefsDataStore.edit { it[Keys.PRIORITISE_REWARDS] = enabled }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.conciergePrefsDataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setProactiveSuggestionsEnabled(enabled: Boolean) {
        context.conciergePrefsDataStore.edit { it[Keys.PROACTIVE_SUGGESTIONS] = enabled }
    }

    suspend fun setNeighbourhood(label: String) {
        context.conciergePrefsDataStore.edit { it[Keys.NEIGHBOURHOOD] = label }
    }

    suspend fun setEventRsvped(eventId: String, rsvped: Boolean) {
        context.conciergePrefsDataStore.edit { prefs ->
            val current = prefs[Keys.RSVPED_EVENT_IDS] ?: emptySet()
            prefs[Keys.RSVPED_EVENT_IDS] = if (rsvped) current + eventId else current - eventId
        }
    }

    suspend fun setDealClaimed(dealId: String, claimed: Boolean) {
        context.conciergePrefsDataStore.edit { prefs ->
            val current = prefs[Keys.CLAIMED_DEAL_IDS] ?: emptySet()
            prefs[Keys.CLAIMED_DEAL_IDS] = if (claimed) current + dealId else current - dealId
        }
    }
}
