package com.subtkr.collector

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.subtkr.collector.data.local.ThemeMode
import com.subtkr.collector.ui.components.SubStyleToastHost
import com.subtkr.collector.ui.components.ToastType
import com.subtkr.collector.ui.screens.CaptureScreen
import com.subtkr.collector.ui.screens.MoreScreen
import com.subtkr.collector.ui.screens.PresetManagerScreen
import com.subtkr.collector.ui.theme.SubStyleAppTheme
import com.subtkr.collector.ui.theme.SubStyleTheme
import com.subtkr.collector.viewmodel.CollectorViewModel

private enum class AppRoute(val depth: Int) {
    CAPTURE(0),
    MORE(1),
    PRESET_MANAGER(2)
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )

        setContent {
            val viewModel: CollectorViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()

            val resolvedDarkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(resolvedDarkTheme) {
                val barStyle = if (resolvedDarkTheme) {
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
                darkTheme = resolvedDarkTheme,
                textScale = settings.textScale
            ) {
                SubStyleCollectorRoot(
                    viewModel = viewModel,
                    onExitApp = { finish() }
                )
            }
        }
    }
}

@Composable
private fun SubStyleCollectorRoot(
    viewModel: CollectorViewModel,
    onExitApp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val pendingCount by viewModel.pendingCount.collectAsStateWithLifecycle()
    val queueItems by viewModel.queueItems.collectAsStateWithLifecycle()
    val contextPresets by viewModel.contextPresets.collectAsStateWithLifecycle()
    val tonePresets by viewModel.tonePresets.collectAsStateWithLifecycle()

    var currentRoute by rememberSaveable { mutableStateOf(AppRoute.CAPTURE) }
    var lastBackPressTime by remember { mutableLongStateOf(0L) }

    // Sub-page back navigation
    BackHandler(enabled = currentRoute != AppRoute.CAPTURE) {
        currentRoute = when (currentRoute) {
            AppRoute.PRESET_MANAGER -> AppRoute.MORE
            AppRoute.MORE -> AppRoute.CAPTURE
            AppRoute.CAPTURE -> AppRoute.CAPTURE
        }
    }

    // Home screen double-back to exit protection (2-second window)
    BackHandler(enabled = currentRoute == AppRoute.CAPTURE) {
        val now = System.currentTimeMillis()
        if (now - lastBackPressTime <= 2_000L) {
            onExitApp()
        } else {
            lastBackPressTime = now
            viewModel.showToast("Press back again to exit", ToastType.INFO)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SubStyleTheme.colors.bgPrimary)
    ) {
        AnimatedContent(
            targetState = currentRoute,
            transitionSpec = {
                val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(
                    durationMillis = 320,
                    easing = FastOutSlowInEasing
                )
                val fadeSpec = tween<Float>(
                    durationMillis = 240,
                    easing = FastOutSlowInEasing
                )

                val transform = if (targetState.depth > initialState.depth) {
                    // Forward: incoming slides in full-width over outgoing parallax-retreating -25%
                    (slideInHorizontally(slideSpec) { fullWidth -> fullWidth } + fadeIn(fadeSpec)) togetherWith
                        (slideOutHorizontally(slideSpec) { fullWidth -> -(fullWidth * 0.25f).toInt() } + fadeOut(fadeSpec))
                } else {
                    // Back: outgoing slides out full-width while underlying glides back from -25%
                    (slideInHorizontally(slideSpec) { fullWidth -> -(fullWidth * 0.25f).toInt() } + fadeIn(fadeSpec)) togetherWith
                        (slideOutHorizontally(slideSpec) { fullWidth -> fullWidth } + fadeOut(fadeSpec))
                }
                transform.apply {
                    targetContentZIndex = targetState.depth.toFloat()
                }
            },
            label = "parallaxScreenTransition"
        ) { route ->
            when (route) {
                AppRoute.CAPTURE -> {
                    CaptureScreen(
                        uiState = uiState,
                        isOnline = isOnline,
                        pendingCount = pendingCount,
                        contextPresets = contextPresets,
                        tonePresets = tonePresets,
                        onModeChange = viewModel::setManualMode,
                        onSyncClick = { viewModel.triggerManualSync(silent = false) },
                        onMoreClick = { currentRoute = AppRoute.MORE },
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
                        onConfirmSubmit = viewModel::confirmSubmit
                    )
                }
                AppRoute.MORE -> {
                    MoreScreen(
                        settings = settings,
                        isOnline = isOnline,
                        isSyncing = uiState.isSyncing,
                        pendingCount = pendingCount,
                        queueItems = queueItems,
                        contextPresetCount = contextPresets.size,
                        tonePresetCount = tonePresets.size,
                        onBack = { currentRoute = AppRoute.CAPTURE },
                        onOpenPresetManager = { currentRoute = AppRoute.PRESET_MANAGER },
                        onThemeModeChange = viewModel::setThemeMode,
                        onTextScaleChange = viewModel::setTextScale,
                        onSaveSyncConfig = viewModel::saveSyncConfig,
                        onTriggerSync = { viewModel.triggerManualSync(silent = false) },
                        onDeleteQueueItem = viewModel::deleteQueueItem,
                        onClearSyncedHistory = viewModel::clearSyncedHistory
                    )
                }
                AppRoute.PRESET_MANAGER -> {
                    PresetManagerScreen(
                        contextPresets = contextPresets,
                        tonePresets = tonePresets,
                        onBack = { currentRoute = AppRoute.MORE },
                        onAddPreset = viewModel::addPreset,
                        onUpdatePreset = viewModel::updatePreset,
                        onDeletePreset = viewModel::deletePreset
                    )
                }
            }
        }

        // Unified App-Wide Bottom-Center Toast Host
        SubStyleToastHost(
            message = uiState.toastMessage,
            onDismiss = viewModel::clearToast,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
