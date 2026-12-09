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
import com.subtkr.collector.data.local.ThemeMode
import com.subtkr.collector.data.sync.CapturePayload
import com.subtkr.collector.data.sync.MarkDoneResult
import com.subtkr.collector.data.sync.NetworkMonitor
import com.subtkr.collector.data.sync.SheetsSyncEngine
import com.subtkr.collector.data.sync.SyncPushResult
import com.subtkr.collector.domain.srt.SrtLine
import com.subtkr.collector.domain.srt.SrtParser
import com.subtkr.collector.ui.components.ToastMessage
import com.subtkr.collector.ui.components.ToastType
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
    val srtMovieTitle: String = "",
    val manualMovieTitle: String = "",
    val searchQuery: String = "",
    val manualOriginalText: String = "",
    val customStyleText: String = "",
    val contextText: String = "",
    val toneText: String = "",
    val showPreSubmitSheet: Boolean = false,
    val includePrevLine: Boolean = false,
    val includeNextLine: Boolean = false,
    val isSyncing: Boolean = false,
    val isMarkingDone: Boolean = false,
    val toastMessage: ToastMessage? = null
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

    val activeMovieTitle: String
        get() = if (isManualMode) manualMovieTitle else srtMovieTitle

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

            val restoredTitle = saved.movieTitle.ifBlank {
                extractMovieTitleFromFileName(saved.originalFileName)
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
                    mmNudgeOffset = saved.mmNudgeOffset,
                    srtMovieTitle = restoredTitle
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
                    showToast("No valid subtitle lines found in Original SRT.", ToastType.WARNING)
                    return@onSuccess
                }
                val autoTitle = extractMovieTitleFromFileName(displayName)
                _uiState.update {
                    it.copy(
                        originalFilePath = path,
                        originalFileName = displayName,
                        originalLines = lines,
                        currentOriginalIndex = 0,
                        mmNudgeOffset = 0,
                        srtMovieTitle = autoTitle,
                        toastMessage = ToastMessage(
                            text = "Loaded Original (${lines.size} lines): $displayName",
                            type = ToastType.SUCCESS
                        )
                    )
                }
                persistCurrentSession()
            }.onFailure { ex ->
                showToast("Failed to load Original SRT: ${ex.message ?: "Unknown error"}", ToastType.ERROR)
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
                    showToast("No valid subtitle lines found in MM SRT.", ToastType.WARNING)
                    return@onSuccess
                }
                _uiState.update {
                    it.copy(
                        mmFilePath = path,
                        mmFileName = displayName,
                        mmLines = lines,
                        mmNudgeOffset = 0,
                        toastMessage = ToastMessage(
                            text = "Loaded MM Sub (${lines.size} lines): $displayName",
                            type = ToastType.SUCCESS
                        )
                    )
                }
                persistCurrentSession()
            }.onFailure { ex ->
                showToast("Failed to load MM SRT: ${ex.message ?: "Unknown error"}", ToastType.ERROR)
            }
        }
    }

    fun onMovieTitleChange(value: String) {
        if (_uiState.value.isManualMode) {
            _uiState.update { it.copy(manualMovieTitle = value) }
        } else {
            _uiState.update { it.copy(srtMovieTitle = value) }
            persistCurrentSession()
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun executeSearch() {
        val state = _uiState.value
        if (state.originalLines.isEmpty()) {
            showToast("Load original.srt first to search.", ToastType.WARNING)
            return
        }
        val targetIndex = SrtParser.resolveSearchQuery(state.originalLines, state.searchQuery)
        if (targetIndex == null) {
            showToast("Use time (12.05 / 1.12.05) or line no (42).", ToastType.WARNING)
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
                showToast(
                    text = if (state.isManualMode) "Original Word/Phrase is required."
                    else "Load original.srt first to capture.",
                    type = ToastType.WARNING
                )
            }
            state.customStyleText.trim().isEmpty() -> {
                showToast("Custom Style (Burmese) is required.", ToastType.WARNING)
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
            showToast("Original text and Custom Style are required.", ToastType.WARNING)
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
        val movieTitleVal = state.activeMovieTitle.trim()

        val payload = CapturePayload(
            sourceType = sourceType,
            originalText = original,
            baseMmSub = baseMm,
            customStyleSub = customStyle,
            contextSituation = contextVal,
            toneOrRule = toneVal,
            prevOriginalLine = prevOrig,
            nextOriginalLine = nextOrig,
            movieTitle = movieTitleVal,
            status = ""
        )
        val payloadJson = payload.toSheetJsonString()

        _uiState.update {
            it.copy(
                showPreSubmitSheet = false,
                customStyleText = "",
                contextText = "",
                toneText = "",
                manualOriginalText = if (it.isManualMode) "" else it.manualOriginalText,
                manualMovieTitle = if (it.isManualMode) "" else it.manualMovieTitle,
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
                    "Saved to Offline Queue (Sheet URL not set)."
                } else {
                    "Saved to Offline Queue."
                }
                showToast(msg, ToastType.SUCCESS)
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

            val feedback = when (pushResult) {
                is SyncPushResult.Success ->
                    ToastMessage(text = "Synced to Google Sheets.", type = ToastType.SUCCESS)
                is SyncPushResult.Failure ->
                    ToastMessage(text = "Saved locally (Sync failed: ${pushResult.reason})", type = ToastType.ERROR)
                is SyncPushResult.Offline ->
                    ToastMessage(text = "Saved to Offline Queue.", type = ToastType.INFO)
                is SyncPushResult.NotConfigured ->
                    ToastMessage(text = "Saved locally (Configure Sheet URL in More).", type = ToastType.INFO)
            }

            _uiState.update {
                it.copy(
                    isSyncing = false,
                    toastMessage = feedback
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
                if (!silent) showToast("Offline — entries safely stored in local queue.", ToastType.INFO)
                return@launch
            }
            if (cfg.appsScriptUrl.isBlank()) {
                if (!silent) showToast("Offline mode ready. Add Sheet URL in More to sync.", ToastType.INFO)
                return@launch
            }
            if (currentPending == 0) {
                if (!silent) showToast("All entries are already synced.", ToastType.SUCCESS)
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
                when {
                    summary.failedCount == 0 && summary.syncedCount > 0 ->
                        showToast(
                            "Synced ${summary.syncedCount} entr${if (summary.syncedCount == 1) "y" else "ies"}.",
                            ToastType.SUCCESS
                        )
                    summary.failedCount > 0 ->
                        showToast(
                            "Synced ${summary.syncedCount}, Failed ${summary.failedCount}.",
                            ToastType.ERROR
                        )
                }
            }
        }
    }

    fun markAllToLearnDoneInSheet() {
        if (_uiState.value.isMarkingDone) return

        viewModelScope.launch {
            val onlineNow = networkMonitor.checkCurrentlyOnline()
            val cfg = settings.value

            if (!onlineNow) {
                showToast("Offline — internet required to update Sheet.", ToastType.WARNING)
                return@launch
            }
            if (cfg.appsScriptUrl.isBlank()) {
                showToast("Configure Google Sheet URL first.", ToastType.WARNING)
                return@launch
            }

            _uiState.update { it.copy(isMarkingDone = true) }
            val result = syncEngine.markAllToLearnDone(
                scriptUrl = cfg.appsScriptUrl,
                apiSecret = cfg.apiSecret,
                isOnline = true
            )
            _uiState.update { it.copy(isMarkingDone = false) }

            when (result) {
                is MarkDoneResult.Success -> {
                    if (result.updatedCount > 0) {
                        showToast(
                            "Marked ${result.updatedCount} row${if (result.updatedCount == 1) "" else "s"} as Done in Sheet.",
                            ToastType.SUCCESS
                        )
                    } else {
                        showToast("No pending rows in To_Learn.", ToastType.INFO)
                    }
                }
                is MarkDoneResult.Failure -> {
                    showToast("Mark Done failed: ${result.reason}", ToastType.ERROR)
                }
                is MarkDoneResult.Offline -> {
                    showToast("Offline — internet required to update Sheet.", ToastType.WARNING)
                }
                is MarkDoneResult.NotConfigured -> {
                    showToast("Configure Google Sheet URL first.", ToastType.WARNING)
                }
            }
        }
    }

    // --- More Screen & Preset Manager Actions ---

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setTextScale(scale: Float) {
        viewModelScope.launch { settingsStore.setTextScale(scale) }
    }

    fun saveSyncConfig(url: String, secret: String) {
        viewModelScope.launch {
            settingsStore.setSyncConfig(url, secret)
            showToast("Google Sheet connection saved.", ToastType.SUCCESS)
        }
    }

    fun addPreset(fieldType: String, value: String) {
        val cleaned = value.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            presetDao.recordUsageOrCreate(fieldType, cleaned)
        }
        showToast("Preset added.", ToastType.SUCCESS)
    }

    fun updatePreset(preset: SuggestionPresetEntity, newText: String) {
        val cleaned = newText.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            presetDao.update(preset.copy(textValue = cleaned))
        }
        showToast("Preset updated.", ToastType.SUCCESS)
    }

    fun deletePreset(presetId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            presetDao.deleteById(presetId)
        }
        showToast("Preset deleted.", ToastType.INFO)
    }

    fun wipePresetsByType(fieldType: String) {
        viewModelScope.launch(Dispatchers.IO) {
            presetDao.deleteAllByType(fieldType)
        }
        val label = if (fieldType == PresetFieldType.CONTEXT) "Context" else "Tone / Rule"
        showToast("Wiped all $label presets.", ToastType.SUCCESS)
    }

    fun deleteQueueItem(entryId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            syncQueueDao.deleteById(entryId)
        }
        showToast("Queue entry removed.", ToastType.INFO)
    }

    fun clearSyncedHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            syncQueueDao.clearSyncedHistory()
        }
        showToast("Cleared synced history.", ToastType.SUCCESS)
    }

    fun showToast(text: String, type: ToastType = ToastType.INFO) {
        _uiState.update {
            it.copy(toastMessage = ToastMessage(text = text, type = type))
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun extractMovieTitleFromFileName(displayName: String): String {
        if (displayName.isBlank()) return ""
        return displayName
            .replace(Regex("""\.srt$""", RegexOption.IGNORE_CASE), "")
            .replace("_", " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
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
                    mmNudgeOffset = s.mmNudgeOffset,
                    movieTitle = s.srtMovieTitle
                )
            )
        }
    }
}
