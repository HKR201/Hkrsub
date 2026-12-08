package com.subtkr.collector.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.subtkr.collector.data.local.AppDatabase
import com.subtkr.collector.data.local.AppSettings
import com.subtkr.collector.data.local.LocalSyncQueueEntity
import com.subtkr.collector.data.local.PresetFieldType
import com.subtkr.collector.data.local.SettingsStore
import com.subtkr.collector.data.local.SourceType
import com.subtkr.collector.data.local.SrtSessionStateEntity
import com.subtkr.collector.data.local.SuggestionPresetEntity
import com.subtkr.collector.data.local.SyncStatus
import com.subtkr.collector.data.sync.CapturePayload
import com.subtkr.collector.data.sync.NetworkMonitor
import com.subtkr.collector.data.sync.SheetsSyncEngine
import com.subtkr.collector.data.sync.SyncPushResult
import com.subtkr.collector.domain.srt.SrtLine
import com.subtkr.collector.domain.srt.SrtParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CollectorUiState(
    val isManualMode: Boolean = false,
    val originalFilePath: String = "",
    val originalFileName: String = "",
    val mmFilePath: String = "",
    val mmFileName: String = "",
    val originalLines: List<SrtLine> = emptyList(),
    val mmLines: List<SrtLine> = emptyList(),
    val currentOriginalIndex: Int = 0,
    val mmNudgeOffset: Int = 0,
    val searchQuery: String = "",
    val manualOriginalText: String = "",
    val customStyleText: String = "",
    val contextText: String = "",
    val toneText: String = "",
    val showPreSubmitSheet: Boolean = false,
    val includePrevLine: Boolean = false,
    val includeNextLine: Boolean = false,
    val isSyncing: Boolean = false,
    val statusBanner: String? = null
) {
    val currentOriginalLine: SrtLine?
        get() = originalLines.getOrNull(currentOriginalIndex)

    val prevOriginalLine: SrtLine?
        get() = originalLines.getOrNull(currentOriginalIndex - 1)

    val nextOriginalLine: SrtLine?
        get() = originalLines.getOrNull(currentOriginalIndex + 1)

    val currentMmLine: SrtLine?
        get() {
            if (mmLines.isEmpty()) return null
            val orig = currentOriginalLine
            return if (orig != null) {
                val alignedIdx = SrtParser.findAlignedMmIndex(
                    mmLines = mmLines,
                    targetStartMs = orig.startMs,
                    nudgeOffset = mmNudgeOffset
                )
                mmLines.getOrNull(alignedIdx)
            } else {
                val fallbackIdx = (currentOriginalIndex + mmNudgeOffset).coerceIn(0, mmLines.lastIndex)
                mmLines.getOrNull(fallbackIdx)
            }
        }

    val effectiveOriginalText: String
        get() = if (isManualMode) manualOriginalText.trim() else currentOriginalLine?.text.orEmpty().trim()

    val currentLineLabel: String
        get() = currentOriginalLine?.let { "#${it.sequenceNumber}" }
            ?: if (originalLines.isEmpty()) "#--" else "#${currentOriginalIndex + 1}"

    val canGoPrev: Boolean
        get() = originalLines.isNotEmpty() && currentOriginalIndex > 0

    val canGoNext: Boolean
        get() = originalLines.isNotEmpty() && currentOriginalIndex < originalLines.lastIndex

    val canOpenSubmit: Boolean
        get() = effectiveOriginalText.isNotEmpty() && customStyleText.trim().isNotEmpty()
}

class CollectorViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val syncQueueDao = db.syncQueueDao()
    private val presetDao = db.suggestionPresetDao()
    private val sessionDao = db.srtSessionDao()

    private val settingsStore = SettingsStore(application)
    private val networkMonitor = NetworkMonitor(application)
    private val syncEngine = SheetsSyncEngine()

    private val _uiState = MutableStateFlow(CollectorUiState())
    val uiState: StateFlow<CollectorUiState> = _uiState.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings()
    )

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = networkMonitor.checkCurrentlyOnline()
    )

    val pendingCount: StateFlow<Int> = syncQueueDao.observePendingCount().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 0
    )

    val queueItems: StateFlow<List<LocalSyncQueueEntity>> = syncQueueDao.observeAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val contextPresets: StateFlow<List<SuggestionPresetEntity>> =
        presetDao.observeByType(PresetFieldType.CONTEXT).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val tonePresets: StateFlow<List<SuggestionPresetEntity>> =
        presetDao.observeByType(PresetFieldType.TONE).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        restoreLastSrtSession()
        observeAutoSyncOnReconnect()
    }

    private fun restoreLastSrtSession() {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) { sessionDao.getSession() } ?: return@launch
            val parsedOrig = withContext(Dispatchers.IO) { SrtParser.parseFile(saved.originalFilePath) }
            val parsedMm = withContext(Dispatchers.IO) { SrtParser.parseFile(saved.mmFilePath) }

            val safeIndex = if (parsedOrig.isNotEmpty()) {
                saved.currentOriginalIndex.coerceIn(0, parsedOrig.lastIndex)
            } else {
                0
            }

            _uiState.update {
                it.copy(
                    originalFilePath = saved.originalFilePath,
                    originalFileName = saved.originalFileName,
                    mmFilePath = saved.mmFilePath,
                    mmFileName = saved.mmFileName,
                    originalLines = parsedOrig,
                    mmLines = parsedMm,
                    currentOriginalIndex = safeIndex,
                    mmNudgeOffset = saved.mmNudgeOffset
                )
            }
        }
    }

    private fun observeAutoSyncOnReconnect() {
        viewModelScope.launch {
            combine(isOnline, pendingCount, settings) { online, pending, cfg ->
                Triple(online, pending, cfg.appsScriptUrl.isNotBlank())
            }
                .distinctUntilChanged()
                .collect { (online, pending, hasUrl) ->
                    if (online && pending > 0 && hasUrl && !_uiState.value.isSyncing) {
                        triggerManualSync(silent = true)
                    }
                }
        }
    }

    fun setManualMode(manual: Boolean) {
        _uiState.update {
            it.copy(
                isManualMode = manual,
                showPreSubmitSheet = false
            )
        }
    }

    fun loadOriginalSrt(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val (path, displayName) = SrtParser.copyUriToInternalCache(
                        context = getApplication(),
                        uri = uri,
                        cacheFileName = "original_cached.srt"
                    )
                    val lines = SrtParser.parseFile(path)
                    Triple(path, displayName, lines)
                }
            }

            result.onSuccess { (path, displayName, lines) ->
                if (lines.isEmpty()) {
                    emitBanner("No valid subtitle lines found in Original SRT.")
                    return@onSuccess
                }
                _uiState.update {
                    it.copy(
                        originalFilePath = path,
                        originalFileName = displayName,
                        originalLines = lines,
                        currentOriginalIndex = 0,
                        mmNudgeOffset = 0,
                        statusBanner = "Loaded Original: $displayName (${lines.size} lines)"
                    )
                }
                persistCurrentSession()
            }.onFailure { ex ->
                emitBanner("Failed to load Original SRT: ${ex.message ?: "Unknown error"}")
            }
        }
    }

    fun loadMmSrt(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val (path, displayName) = SrtParser.copyUriToInternalCache(
                        context = getApplication(),
                        uri = uri,
                        cacheFileName = "mmsub_cached.srt"
                    )
                    val lines = SrtParser.parseFile(path)
                    Triple(path, displayName, lines)
                }
            }

            result.onSuccess { (path, displayName, lines) ->
                if (lines.isEmpty()) {
                    emitBanner("No valid subtitle lines found in MM SRT.")
                    return@onSuccess
                }
                _uiState.update {
                    it.copy(
                        mmFilePath = path,
                        mmFileName = displayName,
                        mmLines = lines,
                        mmNudgeOffset = 0,
                        statusBanner = "Loaded MM Sub: $displayName (${lines.size} lines)"
                    )
                }
                persistCurrentSession()
            }.onFailure { ex ->
                emitBanner("Failed to load MM SRT: ${ex.message ?: "Unknown error"}")
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun executeSearch() {
        val state = _uiState.value
        if (state.originalLines.isEmpty()) {
            emitBanner("Load original.srt first to search.")
            return
        }
        val targetIndex = SrtParser.resolveSearchQuery(state.originalLines, state.searchQuery)
        if (targetIndex == null) {
            emitBanner("Use timestamp (01:12:05 / 12:05) or line number (#42).")
            return
        }
        _uiState.update {
            it.copy(
                currentOriginalIndex = targetIndex,
                searchQuery = ""
            )
        }
        persistCurrentSession()
    }

    fun navigatePrevLine() {
        val state = _uiState.value
        if (!state.canGoPrev) return
        _uiState.update { it.copy(currentOriginalIndex = it.currentOriginalIndex - 1) }
        persistCurrentSession()
    }

    fun navigateNextLine() {
        val state = _uiState.value
        if (!state.canGoNext) return
        _uiState.update { it.copy(currentOriginalIndex = it.currentOriginalIndex + 1) }
        persistCurrentSession()
    }

    fun nudgeMm(delta: Int) {
        val state = _uiState.value
        if (state.mmLines.isEmpty()) return
        _uiState.update { it.copy(mmNudgeOffset = it.mmNudgeOffset + delta) }
        persistCurrentSession()
    }

    fun resetMmNudge() {
        _uiState.update { it.copy(mmNudgeOffset = 0) }
        persistCurrentSession()
    }

    fun onManualOriginalChange(value: String) {
        _uiState.update { it.copy(manualOriginalText = value) }
    }

    fun onCustomStyleChange(value: String) {
        _uiState.update { it.copy(customStyleText = value) }
    }

    fun onContextChange(value: String) {
        _uiState.update { it.copy(contextText = value) }
    }

    fun onToneChange(value: String) {
        _uiState.update { it.copy(toneText = value) }
    }

    fun openPreSubmitSheet() {
        val state = _uiState.value
        when {
            state.effectiveOriginalText.isEmpty() -> {
                emitBanner(
                    if (state.isManualMode) "Original Word/Phrase is required."
                    else "Load original.srt first to capture."
                )
            }
            state.customStyleText.trim().isEmpty() -> {
                emitBanner("Custom Style (Burmese) is required.")
            }
            else -> {
                _uiState.update {
                    it.copy(
                        showPreSubmitSheet = true,
                        includePrevLine = false,
                        includeNextLine = false
                    )
                }
            }
        }
    }

    fun dismissPreSubmitSheet() {
        _uiState.update { it.copy(showPreSubmitSheet = false) }
    }

    fun toggleIncludePrevLine(enabled: Boolean) {
        _uiState.update { it.copy(includePrevLine = enabled) }
    }

    fun toggleIncludeNextLine(enabled: Boolean) {
        _uiState.update { it.copy(includeNextLine = enabled) }
    }

    fun confirmSubmit() {
        val state = _uiState.value
        val original = state.effectiveOriginalText
        val customStyle = state.customStyleText.trim()

        if (original.isEmpty() || customStyle.isEmpty()) {
            dismissPreSubmitSheet()
            emitBanner("Original text and Custom Style are required.")
            return
        }

        val sourceType = if (state.isManualMode) SourceType.MANUAL else SourceType.SRT
        val baseMm = if (state.isManualMode) "" else state.currentMmLine?.text.orEmpty().trim()
        val prevOrig = if (!state.isManualMode && state.includePrevLine) {
            state.prevOriginalLine?.text.orEmpty().trim()
        } else {
            ""
        }
        val nextOrig = if (!state.isManualMode && state.includeNextLine) {
            state.nextOriginalLine?.text.orEmpty().trim()
        } else {
            ""
        }

        val contextVal = state.contextText.trim()
        val toneVal = state.toneText.trim()

        val payload = CapturePayload(
            sourceType = sourceType,
            originalText = original,
            baseMmSub = baseMm,
            customStyleSub = customStyle,
            contextSituation = contextVal,
            toneOrRule = toneVal,
            prevOriginalLine = prevOrig,
            nextOriginalLine = nextOrig
        )
        val payloadJson = payload.toSheetJsonString()

        // Clear form immediately for zero-friction next capture
        _uiState.update {
            it.copy(
                showPreSubmitSheet = false,
                customStyleText = "",
                contextText = "",
                toneText = "",
                manualOriginalText = if (it.isManualMode) "" else it.manualOriginalText,
                includePrevLine = false,
                includeNextLine = false
            )
        }

        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                syncQueueDao.insert(
                    LocalSyncQueueEntity(
                        entryId = payload.entryId,
                        sourceType = sourceType,
                        originalPreview = original,
                        customStylePreview = customStyle,
                        entryPayloadJson = payloadJson,
                        syncStatus = SyncStatus.PENDING
                    )
                )
                if (contextVal.isNotEmpty()) {
                    presetDao.recordUsageOrCreate(PresetFieldType.CONTEXT, contextVal)
                }
                if (toneVal.isNotEmpty()) {
                    presetDao.recordUsageOrCreate(PresetFieldType.TONE, toneVal)
                }
            }

            val cfg = settings.value
            val onlineNow = networkMonitor.checkCurrentlyOnline()

            if (!onlineNow || cfg.appsScriptUrl.isBlank()) {
                val msg = if (cfg.appsScriptUrl.isBlank()) {
                    "Saved offline (Sheet URL not set yet)."
                } else {
                    "Saved to Offline Queue."
                }
                emitBanner(msg)
                return@launch
            }

            _uiState.update { it.copy(isSyncing = true) }
            val pushResult = syncEngine.pushEntryJson(
                scriptUrl = cfg.appsScriptUrl,
                apiSecret = cfg.apiSecret,
                payloadJson = payloadJson,
                isOnline = true
            )

            withContext(Dispatchers.IO) {
                when (pushResult) {
                    is SyncPushResult.Success -> {
                        syncQueueDao.updateStatus(payload.entryId, SyncStatus.SYNCED, null)
                    }
                    is SyncPushResult.Failure -> {
                        syncQueueDao.updateStatus(payload.entryId, SyncStatus.FAILED, pushResult.reason)
                    }
                    else -> Unit
                }
            }

            _uiState.update {
                it.copy(
                    isSyncing = false,
                    statusBanner = when (pushResult) {
                        is SyncPushResult.Success -> "Synced to Google Sheets."
                        is SyncPushResult.Failure -> "Saved locally (Sync failed: ${pushResult.reason})"
                        is SyncPushResult.Offline -> "Saved to Offline Queue."
                        is SyncPushResult.NotConfigured -> "Saved locally (Configure Sheet URL in More)."
                    }
                )
            }
        }
    }

    fun triggerManualSync(silent: Boolean = false) {
        if (_uiState.value.isSyncing) return

        viewModelScope.launch {
            val onlineNow = networkMonitor.checkCurrentlyOnline()
            val cfg = settings.value
            val currentPending = pendingCount.value

            if (!onlineNow) {
                if (!silent) emitBanner("Offline — entries safely stored in local queue.")
                return@launch
            }
            if (cfg.appsScriptUrl.isBlank()) {
                if (!silent) emitBanner("Offline mode ready. Add Apps Script URL in More to sync.")
                return@launch
            }
            if (currentPending == 0) {
                if (!silent) emitBanner("All entries are already synced.")
                return@launch
            }

            _uiState.update { it.copy(isSyncing = true) }
            val summary = syncEngine.syncPendingQueue(
                dao = syncQueueDao,
                scriptUrl = cfg.appsScriptUrl,
                apiSecret = cfg.apiSecret,
                isOnline = true
            )

            _uiState.update { it.copy(isSyncing = false) }
            if (!silent || summary.syncedCount > 0) {
                val message = when {
                    summary.failedCount == 0 && summary.syncedCount > 0 ->
                        "Synced ${summary.syncedCount} entr${if (summary.syncedCount == 1) "y" else "ies"}."
                    summary.failedCount > 0 ->
                        "Synced ${summary.syncedCount}, Failed ${summary.failedCount}."
                    else -> null
                }
                if (message != null) emitBanner(message)
            }
        }
    }

    // --- More Screen Actions: Appearance, Typography, Presets CRUD & Queue ---

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDarkMode(enabled) }
    }

    fun setTextScale(scale: Float) {
        viewModelScope.launch { settingsStore.setTextScale(scale) }
    }

    fun saveSyncConfig(url: String, secret: String) {
        viewModelScope.launch {
            settingsStore.setSyncConfig(url, secret)
            emitBanner("Sync settings saved.")
        }
    }

    fun addPreset(fieldType: String, value: String) {
        val cleaned = value.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            presetDao.recordUsageOrCreate(fieldType, cleaned)
        }
    }

    fun updatePreset(preset: SuggestionPresetEntity, newText: String) {
        val cleaned = newText.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            presetDao.update(preset.copy(textValue = cleaned))
        }
    }

    fun deletePreset(presetId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            presetDao.deleteById(presetId)
        }
    }

    fun deleteQueueItem(entryId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            syncQueueDao.deleteById(entryId)
        }
    }

    fun clearSyncedHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            syncQueueDao.clearSyncedHistory()
            emitBanner("Cleared synced history.")
        }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    private fun emitBanner(message: String) {
        _uiState.update { it.copy(statusBanner = message) }
    }

    private fun persistCurrentSession() {
        val s = _uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            sessionDao.saveSession(
                SrtSessionStateEntity(
                    sessionId = 1,
                    originalFilePath = s.originalFilePath,
                    originalFileName = s.originalFileName,
                    mmFilePath = s.mmFilePath,
                    mmFileName = s.mmFileName,
                    currentOriginalIndex = s.currentOriginalIndex,
                    mmNudgeOffset = s.mmNudgeOffset
                )
            )
        }
    }
}
