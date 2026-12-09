package com.subtkr.collector.data.sync

import com.subtkr.collector.data.local.SyncQueueDao
import com.subtkr.collector.data.local.SyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.concurrent.TimeUnit

data class CapturePayload(
    val entryId: String = UUID.randomUUID().toString(),
    val sourceType: String,
    val originalText: String,
    val baseMmSub: String = "",
    val customStyleSub: String,
    val contextSituation: String = "",
    val toneOrRule: String = "",
    val prevOriginalLine: String = "",
    val nextOriginalLine: String = "",
    val createdAtIso: String = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
    val movieTitle: String = "",
    val status: String = ""
) {
    /**
     * Exact 12-column schema for Google Sheets `Dialogue_Style` tab (A-L).
     */
    fun toSheetJsonString(): String {
        return JSONObject().apply {
            put("Entry_ID", entryId)
            put("Source_Type", sourceType)
            put("Original_Text", originalText.trim())
            put("Base_MM_Sub", baseMmSub.trim())
            put("Custom_Style_Sub", customStyleSub.trim())
            put("Context_Situation", contextSituation.trim())
            put("Tone_or_Rule", toneOrRule.trim())
            put("Prev_Original_Line", prevOriginalLine.trim())
            put("Next_Original_Line", nextOriginalLine.trim())
            put("Created_At", createdAtIso)
            put("Movie_Title", movieTitle.trim())
            put("Status", status.trim())
        }.toString()
    }
}

sealed class SyncPushResult {
    data object Success : SyncPushResult()
    data object NotConfigured : SyncPushResult()
    data object Offline : SyncPushResult()
    data class Failure(val reason: String) : SyncPushResult()
}

sealed class MarkDoneResult {
    data class Success(val updatedCount: Int) : MarkDoneResult()
    data object NotConfigured : MarkDoneResult()
    data object Offline : MarkDoneResult()
    data class Failure(val reason: String) : MarkDoneResult()
}

data class SyncBatchSummary(
    val syncedCount: Int,
    val failedCount: Int,
    val notConfigured: Boolean = false,
    val offline: Boolean = false
)

class SheetsSyncEngine {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun pushEntryJson(
        scriptUrl: String,
        apiSecret: String,
        payloadJson: String,
        isOnline: Boolean
    ): SyncPushResult = withContext(Dispatchers.IO) {
        if (!isOnline) return@withContext SyncPushResult.Offline

        val cleanUrl = scriptUrl.trim()
        if (cleanUrl.isEmpty() || !cleanUrl.startsWith("http")) {
            return@withContext SyncPushResult.NotConfigured
        }

        runCatching {
            val outgoingJson = JSONObject(payloadJson).apply {
                put("action", "append")
                if (apiSecret.isNotBlank()) {
                    put("api_secret", apiSecret.trim())
                }
            }.toString()

            val request = Request.Builder()
                .url(cleanUrl)
                .post(outgoingJson.toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyText = response.body?.string().orEmpty().trim()
                if (!response.isSuccessful) {
                    return@runCatching SyncPushResult.Failure("HTTP ${response.code}")
                }

                if (bodyText.startsWith("{")) {
                    val parsed = runCatching { JSONObject(bodyText) }.getOrNull()
                    val status = parsed?.optString("status", "ok")?.lowercase().orEmpty()
                    if (status == "error" || status == "unauthorized") {
                        val msg = parsed?.optString("message").orEmpty().ifBlank { status }
                        return@runCatching SyncPushResult.Failure(msg)
                    }
                }
                SyncPushResult.Success
            }
        }.getOrElse { ex ->
            SyncPushResult.Failure(ex.message ?: "Network error")
        }
    }

    suspend fun markAllToLearnDone(
        scriptUrl: String,
        apiSecret: String,
        isOnline: Boolean
    ): MarkDoneResult = withContext(Dispatchers.IO) {
        if (!isOnline) return@withContext MarkDoneResult.Offline

        val cleanUrl = scriptUrl.trim()
        if (cleanUrl.isEmpty() || !cleanUrl.startsWith("http")) {
            return@withContext MarkDoneResult.NotConfigured
        }

        runCatching {
            val outgoingJson = JSONObject().apply {
                put("action", "mark_all_done")
                if (apiSecret.isNotBlank()) {
                    put("api_secret", apiSecret.trim())
                }
            }.toString()

            val request = Request.Builder()
                .url(cleanUrl)
                .post(outgoingJson.toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyText = response.body?.string().orEmpty().trim()
                if (!response.isSuccessful) {
                    return@runCatching MarkDoneResult.Failure("HTTP ${response.code}")
                }

                if (!bodyText.startsWith("{")) {
                    return@runCatching MarkDoneResult.Failure("Unexpected response (Update Code.gs deployment)")
                }

                val parsed = runCatching { JSONObject(bodyText) }.getOrNull()
                    ?: return@runCatching MarkDoneResult.Failure("Invalid JSON response")

                val status = parsed.optString("status", "").lowercase()
                if (status == "error" || status == "unauthorized") {
                    val msg = parsed.optString("message").ifBlank { status }
                    return@runCatching MarkDoneResult.Failure(msg)
                }

                val updatedCount = parsed.optInt("updated_count", 0)
                MarkDoneResult.Success(updatedCount)
            }
        }.getOrElse { ex ->
            MarkDoneResult.Failure(ex.message ?: "Network error")
        }
    }

    suspend fun syncPendingQueue(
        dao: SyncQueueDao,
        scriptUrl: String,
        apiSecret: String,
        isOnline: Boolean
    ): SyncBatchSummary {
        if (!isOnline) {
            return SyncBatchSummary(syncedCount = 0, failedCount = 0, offline = true)
        }
        if (scriptUrl.trim().isEmpty()) {
            return SyncBatchSummary(syncedCount = 0, failedCount = 0, notConfigured = true)
        }

        val pending = dao.getPendingEntriesChronological()
        var synced = 0
        var failed = 0

        for (item in pending) {
            when (val result = pushEntryJson(scriptUrl, apiSecret, item.entryPayloadJson, true)) {
                is SyncPushResult.Success -> {
                    dao.updateStatus(item.entryId, SyncStatus.SYNCED, null)
                    synced++
                }
                is SyncPushResult.Failure -> {
                    dao.updateStatus(item.entryId, SyncStatus.FAILED, result.reason)
                    failed++
                }
                is SyncPushResult.NotConfigured -> {
                    return SyncBatchSummary(synced, failed, notConfigured = true)
                }
                is SyncPushResult.Offline -> {
                    return SyncBatchSummary(synced, failed, offline = true)
                }
            }
        }

        return SyncBatchSummary(syncedCount = synced, failedCount = failed)
    }
}
