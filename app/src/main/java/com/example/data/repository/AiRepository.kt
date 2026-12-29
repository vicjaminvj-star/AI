package com.example.data.repository

import com.example.data.model.ConciergePlan
import com.example.data.model.ConversationEntry
import com.example.data.model.NeighbourhoodPlace
import com.example.data.model.UserPreferences

/**
 * Single repository boundary for all AI concierge interactions.
 * Currently backed by [PlaceholderAiRepository] because Firebase AI Logic setup
 * was declined; can be swapped with a Firebase.ai implementation later without
 * touching UI or ViewModel layers.
 */
interface AiRepository {
    val isLiveAiConnected: Boolean

    suspend fun interpretQuery(
        query: String,
        preferences: UserPreferences,
        previousEntry: ConversationEntry? = null,
    ): ConversationEntry

    suspend fun buildPlan(
        queryContext: String,
        places: List<NeighbourhoodPlace>,
        preferences: UserPreferences,
    ): ConciergePlan

    suspend fun refinePlan(
        currentPlan: ConciergePlan,
        instruction: String,
        preferences: UserPreferences,
    ): ConciergePlan
}
