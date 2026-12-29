package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ConciergeDao {
    // Saved Places
    @Query("SELECT * FROM saved_places ORDER BY savedAt DESC")
    fun observeSavedPlaces(): Flow<List<SavedPlaceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedPlace(entity: SavedPlaceEntity)

    @Query("DELETE FROM saved_places WHERE placeId = :placeId")
    suspend fun deleteSavedPlace(placeId: String)

    // Saved Plans
    @Query("SELECT * FROM saved_plans ORDER BY createdAt DESC")
    fun observeSavedPlans(): Flow<List<SavedPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedPlan(entity: SavedPlanEntity)

    @Query("DELETE FROM saved_plans WHERE planId = :planId")
    suspend fun deleteSavedPlan(planId: String)

    // Conversation History
    @Query("SELECT * FROM conversation_history ORDER BY timestamp DESC LIMIT 30")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(entity: ConversationEntity)

    @Query("DELETE FROM conversation_history")
    suspend fun clearConversations()

    // Personal Memory Engine
    @Query("SELECT * FROM memory_records ORDER BY timestamp DESC")
    fun observeMemories(): Flow<List<MemoryRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(entity: MemoryRecordEntity)

    @Query("UPDATE memory_records SET isEnabled = :enabled WHERE id = :id")
    suspend fun setMemoryEnabled(id: String, enabled: Boolean)

    @Query("UPDATE memory_records SET title = :title, content = :content, isConfirmed = 1 WHERE id = :id")
    suspend fun updateMemoryContent(id: String, title: String, content: String)

    @Query("DELETE FROM memory_records WHERE id = :id")
    suspend fun deleteMemory(id: String)

    @Query("DELETE FROM memory_records")
    suspend fun clearAllMemories()

    // Intelligence Activity / Audit Log
    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC LIMIT 60")
    fun observeActivityLogs(): Flow<List<ActivityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLog(entity: ActivityLogEntity)

    @Query("DELETE FROM activity_logs")
    suspend fun clearActivityLogs()
}
