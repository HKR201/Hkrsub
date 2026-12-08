package com.subtkr.collector.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.subtkr.collector.data.local.SuggestionPresetEntity
import com.subtkr.collector.ui.components.LockedComparisonDeck
import com.subtkr.collector.ui.components.PreSubmitContextSheet
import com.subtkr.collector.ui.components.SmartInputZone
import com.subtkr.collector.ui.components.SrtSearchAndNavStrip
import com.subtkr.collector.ui.components.TopCaptureBar
import com.subtkr.collector.ui.theme.SubStyleDimens
import com.subtkr.collector.ui.theme.SubStyleMotion
import com.subtkr.collector.ui.theme.SubStyleTheme
import com.subtkr.collector.ui.theme.microTapClickable
import com.subtkr.collector.viewmodel.CollectorUiState
import kotlinx.coroutines.delay

@Composable
fun CaptureScreen(
    uiState: CollectorUiState,
    isOnline: Boolean,
    pendingCount: Int,
    contextPresets: List<SuggestionPresetEntity>,
    tonePresets: List<SuggestionPresetEntity>,
    onModeChange: (Boolean) -> Unit,
    onSyncClick: () -> Unit,
    onMoreClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onExecuteSearch: () -> Unit,
    onPrevLine: () -> Unit,
    onNextLine: () -> Unit,
    onPickOriginalSrt: (android.net.Uri) -> Unit,
    onPickMmSrt: (android.net.Uri) -> Unit,
    onNudgeMm: (Int) -> Unit,
    onResetNudge: () -> Unit,
    onManualOriginalChange: (String) -> Unit,
    onCustomStyleChange: (String) -> Unit,
    onContextChange: (String) -> Unit,
    onToneChange: (String) -> Unit,
    onSubmitClick: () -> Unit,
    onDismissPreSubmit: () -> Unit,
    onTogglePrevLine: (Boolean) -> Unit,
    onToggleNextLine: (Boolean) -> Unit,
    onConfirmSubmit: () -> Unit,
    onClearBanner: () -> Unit
) {
    val colors = SubStyleTheme.colors
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current

    var isCustomStyleFocused by remember { mutableStateOf(false) }
    var isSearchFocused by remember { mutableStateOf(false) }
    var wasImeVisible by remember { mutableStateOf(false) }

    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    // Auto-clear focus on keyboard dismiss (falling edge) so UI immediately restores default layout
    LaunchedEffect(isImeVisible) {
        if (wasImeVisible && !isImeVisible) {
            focusManager.clearFocus()
            isCustomStyleFocused = false
            isSearchFocused = false
        }
        wasImeVisible = isImeVisible
    }

    // Merge Original + MM into Unified Box while keyboard is active in SRT mode
    val isKeyboardUnified = !uiState.isManualMode && (isCustomStyleFocused || isImeVisible)

    // Keep Search Strip visible whenever Search box is focused so Number Pad never gets killed
    val showSearchStrip = !uiState.isManualMode && (!isKeyboardUnified || isSearchFocused)

    LaunchedEffect(uiState.statusBanner) {
        if (uiState.statusBanner != null) {
            delay(2_600)
            onClearBanner()
        }
    }

    val originalSrtPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickOriginalSrt(uri)
    }

    val mmSrtPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickMmSrt(uri)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                focusManager.clearFocus()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            // 1. Compact Top Bar
            TopCaptureBar(
                isManualMode = uiState.isManualMode,
                isOnline = isOnline,
                pendingCount = pendingCount,
                isSyncing = uiState.isSyncing,
                onModeChange = { manual ->
                    focusManager.clearFocus()
                    isCustomStyleFocused = false
                    isSearchFocused = false
                    onModeChange(manual)
                },
                onSyncClick = onSyncClick,
                onMoreClick = {
                    focusManager.clearFocus()
                    onMoreClick()
                }
            )

            // 2. Search & Nav Strip (Stays visible while searching with Number Pad)
            AnimatedVisibility(
                visible = showSearchStrip,
                enter = fadeIn(SubStyleMotion.stateTransitionSpec()) + expandVertically(SubStyleMotion.stateTransitionSpec()),
                exit = fadeOut(SubStyleMotion.stateTransitionSpec()) + shrinkVertically(SubStyleMotion.stateTransitionSpec())
            ) {
                Column {
                    SrtSearchAndNavStrip(
                        searchQuery = uiState.searchQuery,
                        currentLineLabel = uiState.currentLineLabel,
                        canGoPrev = uiState.canGoPrev,
                        canGoNext = uiState.canGoNext,
                        onSearchQueryChange = onSearchQueryChange,
                        onSearchFocusChanged = { focused ->
                            isSearchFocused = focused
                        },
                        onExecuteSearch = onExecuteSearch,
                        onPrevClick = onPrevLine,
                        onNextClick = onNextLine
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            // 3. Locked Comparison Deck
            LockedComparisonDeck(
                isManualMode = uiState.isManualMode,
                isKeyboardUnified = isKeyboardUnified,
                originalLine = uiState.currentOriginalLine,
                mmLine = uiState.currentMmLine,
                originalFileName = uiState.originalFileName,
                mmFileName = uiState.mmFileName,
                mmNudgeOffset = uiState.mmNudgeOffset,
                manualOriginalText = uiState.manualOriginalText,
                onManualOriginalChange = onManualOriginalChange,
                onPickOriginalSrt = { originalSrtPicker.launch(arrayOf("*/*")) },
                onPickMmSrt = { mmSrtPicker.launch(arrayOf("*/*")) },
                onNudgeMm = onNudgeMm,
                onResetNudge = onResetNudge,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 4. Input & Dynamic Smart Suggestions Zone
            SmartInputZone(
                customStyleText = uiState.customStyleText,
                contextText = uiState.contextText,
                toneText = uiState.toneText,
                contextPresets = contextPresets,
                tonePresets = tonePresets,
                isCustomStyleFocused = isCustomStyleFocused,
                onCustomStyleFocusChanged = { focused ->
                    isCustomStyleFocused = focused
                },
                onCustomStyleChange = onCustomStyleChange,
                onContextChange = onContextChange,
                onToneChange = onToneChange
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 5. Edge-to-Edge Full-Bleed Bottom Action Area (Zero Bottom Gap)
            val buttonEnabled = uiState.canOpenSubmit
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.bgSurface)
                    .border(
                        width = 0.5.dp,
                        color = colors.borderSubtle,
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                    )
                    .padding(
                        start = SubStyleDimens.ScreenHorizontalPadding,
                        end = SubStyleDimens.ScreenHorizontalPadding,
                        top = 10.dp,
                        bottom = if (isImeVisible) 8.dp else 10.dp
                    )
                    .then(
                        if (isImeVisible) Modifier else Modifier.navigationBarsPadding()
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(SubStyleDimens.RadiusButton))
                        .background(
                            if (buttonEnabled) colors.accentPrimary
                            else colors.bgElevated
                        )
                        .microTapClickable(enabled = true) {
                            focusManager.clearFocus()
                            isCustomStyleFocused = false
                            isSearchFocused = false
                            onSubmitClick()
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        tint = if (buttonEnabled) Color.White else colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Submit to Sheet",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (buttonEnabled) Color.White else colors.textSecondary
                    )
                }
            }
        }

        // Floating Status Pill
        AnimatedVisibility(
            visible = uiState.statusBanner != null,
            enter = fadeIn(SubStyleMotion.microTapSpec()),
            exit = fadeOut(SubStyleMotion.microTapSpec()),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 56.dp, start = 20.dp, end = 20.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(SubStyleDimens.RadiusPill))
                    .background(colors.bgElevated)
                    .border(1.dp, colors.accentPrimary.copy(alpha = 0.6f), RoundedCornerShape(SubStyleDimens.RadiusPill))
                    .microTapClickable { onClearBanner() }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = uiState.statusBanner.orEmpty(),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (uiState.showPreSubmitSheet) {
        PreSubmitContextSheet(
            isManualMode = uiState.isManualMode,
            originalPreview = uiState.effectiveOriginalText,
            customStylePreview = uiState.customStyleText.trim(),
            prevOriginalLineText = uiState.prevOriginalLine?.text,
            nextOriginalLineText = uiState.nextOriginalLine?.text,
            includePrevLine = uiState.includePrevLine,
            includeNextLine = uiState.includeNextLine,
            onTogglePrevLine = onTogglePrevLine,
            onToggleNextLine = onToggleNextLine,
            onDismiss = onDismissPreSubmit,
            onConfirmSubmit = onConfirmSubmit
        )
    }
}
