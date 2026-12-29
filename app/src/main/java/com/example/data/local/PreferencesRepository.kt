package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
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
    }

    val preferencesFlow: Flow<UserPreferences> = context.conciergePrefsDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name
        val theme = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.LIGHT)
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
}
