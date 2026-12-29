package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_places")
data class SavedPlaceEntity(
    @PrimaryKey val placeId: String,
    val name: String,
    val categoryName: String,
    val savedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "saved_plans")
data class SavedPlanEntity(
    @PrimaryKey val planId: String,
    val title: String,
    val subtitle: String,
    val categoryLabel: String,
    val placeIdsCsv: String,
    val totalDistanceKm: Double,
    val totalDurationLabel: String,
    val statusLabel: String = "Active",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "conversation_history")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val query: String,
    val responseSummary: String,
    val placeIdsCsv: String,
    val chipsPipeSeparated: String,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "memory_records")
data class MemoryRecordEntity(
    @PrimaryKey val id: String,
    val typeName: String,
    val title: String,
    val content: String,
    val source: String,
    val timestamp: Long,
    val relevance: Float,
    val confidence: Float,
    val sensitivityName: String,
    val retentionPolicy: String,
    val isConfirmed: Boolean,
    val isEnabled: Boolean,
)

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey val id: String,
    val title: String,
    val detail: String,
    val agentName: String,
    val toolId: String?,
    val stateName: String,
    val evidence: String?,
    val modelUsed: String?,
    val durationMs: Long,
    val timestamp: Long,
)
