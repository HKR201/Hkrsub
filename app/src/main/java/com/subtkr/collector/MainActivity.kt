package com.subtkr.collector

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.subtkr.collector.ui.screens.CaptureScreen
import com.subtkr.collector.ui.screens.MoreScreen
import com.subtkr.collector.ui.theme.SubStyleAppTheme
import com.subtkr.collector.ui.theme.SubStyleMotion
import com.subtkr.collector.viewmodel.CollectorViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            val viewModel: CollectorViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            // Dynamically keep transparent Edge-to-Edge system bar icons legible in Dark/Light mode
            LaunchedEffect(settings.isDarkMode) {
                val barStyle = if (settings.isDarkMode) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            SubStyleAppTheme(
                darkTheme = settings.isDarkMode,
                textScale = settings.textScale
            ) {
                SubStyleCollectorRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun SubStyleCollectorRoot(viewModel: CollectorViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val pendingCount by viewModel.pendingCount.collectAsStateWithLifecycle()
    val queueItems by viewModel.queueItems.collectAsStateWithLifecycle()
    val contextPresets by viewModel.contextPresets.collectAsStateWithLifecycle()
    val tonePresets by viewModel.tonePresets.collectAsStateWithLifecycle()

    var showMoreScreen by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = showMoreScreen) {
        showMoreScreen = false
    }

    AnimatedContent(
        targetState = showMoreScreen,
        transitionSpec = {
            if (targetState) {
                // Capture -> More (280ms Expressive Overlay Slide)
                (slideInHorizontally(SubStyleMotion.overlayMotionSpec()) { it / 4 } +
                    fadeIn(SubStyleMotion.overlayMotionSpec())) togetherWith
                    fadeOut(SubStyleMotion.overlayMotionSpec())
            } else {
                // More -> Capture
                fadeIn(SubStyleMotion.overlayMotionSpec()) togetherWith
                    (slideOutHorizontally(SubStyleMotion.overlayMotionSpec()) { it / 4 } +
                        fadeOut(SubStyleMotion.overlayMotionSpec()))
            }
        },
        label = "screenNavigationTransition"
    ) { isMore ->
        if (isMore) {
            MoreScreen(
                settings = settings,
                isOnline = isOnline,
                isSyncing = uiState.isSyncing,
                pendingCount = pendingCount,
                queueItems = queueItems,
                contextPresets = contextPresets,
                tonePresets = tonePresets,
                statusBanner = uiState.statusBanner,
                onBack = { showMoreScreen = false },
                onToggleDarkMode = viewModel::setDarkMode,
                onTextScaleChange = viewModel::setTextScale,
                onAddPreset = viewModel::addPreset,
                onUpdatePreset = viewModel::updatePreset,
                onDeletePreset = viewModel::deletePreset,
                onSaveSyncConfig = viewModel::saveSyncConfig,
                onTriggerSync = { viewModel.triggerManualSync(silent = false) },
                onDeleteQueueItem = viewModel::deleteQueueItem,
                onClearSyncedHistory = viewModel::clearSyncedHistory,
                onClearBanner = viewModel::clearStatusBanner
            )
        } else {
            CaptureScreen(
                uiState = uiState,
                isOnline = isOnline,
                pendingCount = pendingCount,
                contextPresets = contextPresets,
                tonePresets = tonePresets,
                onModeChange = viewModel::setManualMode,
                onSyncClick = { viewModel.triggerManualSync(silent = false) },
                onMoreClick = { showMoreScreen = true },
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onExecuteSearch = viewModel::executeSearch,
                onPrevLine = viewModel::navigatePrevLine,
                onNextLine = viewModel::navigateNextLine,
                onPickOriginalSrt = viewModel::loadOriginalSrt,
                onPickMmSrt = viewModel::loadMmSrt,
                onNudgeMm = viewModel::nudgeMm,
                onResetNudge = viewModel::resetMmNudge,
                onManualOriginalChange = viewModel::onManualOriginalChange,
                onCustomStyleChange = viewModel::onCustomStyleChange,
                onContextChange = viewModel::onContextChange,
                onToneChange = viewModel::onToneChange,
                onSubmitClick = viewModel::openPreSubmitSheet,
                onDismissPreSubmit = viewModel::dismissPreSubmitSheet,
                onTogglePrevLine = viewModel::toggleIncludePrevLine,
                onToggleNextLine = viewModel::toggleIncludeNextLine,
                onConfirmSubmit = viewModel::confirmSubmit,
                onClearBanner = viewModel::clearStatusBanner
            )
        }
    }
}
