package com.subtkr.collector.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncQueueDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: LocalSyncQueueEntity)

    @Query("SELECT * FROM local_sync_queue ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<LocalSyncQueueEntity>>

    @Query("SELECT COUNT(*) FROM local_sync_queue WHERE syncStatus != 'Synced'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM local_sync_queue WHERE syncStatus != 'Synced' ORDER BY createdAt ASC")
    suspend fun getPendingEntriesChronological(): List<LocalSyncQueueEntity>

    @Query("UPDATE local_sync_queue SET syncStatus = :status, lastError = :error WHERE entryId = :entryId")
    suspend fun updateStatus(entryId: String, status: String, error: String? = null)

    @Query("DELETE FROM local_sync_queue WHERE entryId = :entryId")
    suspend fun deleteById(entryId: String)

    @Query("DELETE FROM local_sync_queue WHERE syncStatus = 'Synced'")
    suspend fun clearSyncedHistory()
}

@Dao
interface SuggestionPresetDao {

    @Query(
        """
        SELECT * FROM suggestion_presets 
        WHERE fieldType = :fieldType 
        ORDER BY usageFrequency DESC, textValue ASC
        """
    )
    fun observeByType(fieldType: String): Flow<List<SuggestionPresetEntity>>

    @Query("SELECT * FROM suggestion_presets ORDER BY fieldType ASC, usageFrequency DESC, textValue ASC")
    fun observeAll(): Flow<List<SuggestionPresetEntity>>

    @Query("SELECT * FROM suggestion_presets WHERE fieldType = :fieldType AND LOWER(textValue) = LOWER(:textValue) LIMIT 1")
    suspend fun findExact(fieldType: String, textValue: String): SuggestionPresetEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(preset: SuggestionPresetEntity): Long

    @Update
    suspend fun update(preset: SuggestionPresetEntity)

    @Query("UPDATE suggestion_presets SET usageFrequency = usageFrequency + 1 WHERE presetId = :presetId")
    suspend fun incrementUsage(presetId: Long)

    @Query("DELETE FROM suggestion_presets WHERE presetId = :presetId")
    suspend fun deleteById(presetId: Long)

    @Query("DELETE FROM suggestion_presets WHERE fieldType = :fieldType")
    suspend fun deleteAllByType(fieldType: String)

    @Transaction
    suspend fun recordUsageOrCreate(fieldType: String, rawValue: String) {
        val cleaned = rawValue.trim()
        if (cleaned.isEmpty()) return

        val existing = findExact(fieldType, cleaned)
        if (existing != null) {
            incrementUsage(existing.presetId)
        } else {
            insert(
                SuggestionPresetEntity(
                    fieldType = fieldType,
                    textValue = cleaned,
                    usageFrequency = 1
                )
            )
        }
    }
}

@Dao
interface SrtSessionDao {

    @Query("SELECT * FROM srt_session_state WHERE sessionId = 1 LIMIT 1")
    fun observeSession(): Flow<SrtSessionStateEntity?>

    @Query("SELECT * FROM srt_session_state WHERE sessionId = 1 LIMIT 1")
    suspend fun getSession(): SrtSessionStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSession(state: SrtSessionStateEntity)

    @Query("DELETE FROM srt_session_state")
    suspend fun clearSession()
}
