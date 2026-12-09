package com.subtkr.collector.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object SyncStatus {
    const val PENDING = "Pending"
    const val SYNCED = "Synced"
    const val FAILED = "Failed"
}

object PresetFieldType {
    const val CONTEXT = "Context"
    const val TONE = "Tone"
}

object SourceType {
    const val SRT = "SRT"
    const val MANUAL = "Manual"
}

@Entity(tableName = "local_sync_queue")
data class LocalSyncQueueEntity(
    @PrimaryKey
    val entryId: String,
    val sourceType: String,
    val originalPreview: String,
    val customStylePreview: String,
    val entryPayloadJson: String,
    val syncStatus: String = SyncStatus.PENDING,
    val lastError: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "suggestion_presets",
    indices = [Index(value = ["fieldType", "textValue"], unique = true)]
)
data class SuggestionPresetEntity(
    @PrimaryKey(autoGenerate = true)
    val presetId: Long = 0L,
    val fieldType: String,
    val textValue: String,
    val usageFrequency: Int = 1
)

@Entity(tableName = "srt_session_state")
data class SrtSessionStateEntity(
    @PrimaryKey
    val sessionId: Int = 1,
    val originalFilePath: String = "",
    val originalFileName: String = "",
    val mmFilePath: String = "",
    val mmFileName: String = "",
    val currentOriginalIndex: Int = 0,
    val mmNudgeOffset: Int = 0,
    val movieTitle: String = ""
)
