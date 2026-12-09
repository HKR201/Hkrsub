package com.subtkr.collector.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.subtkr.collector.domain.srt.SrtLine
import com.subtkr.collector.ui.theme.SubStyleDimens
import com.subtkr.collector.ui.theme.SubStyleMotion
import com.subtkr.collector.ui.theme.SubStyleTheme
import com.subtkr.collector.ui.theme.burmeseTextStyle
import com.subtkr.collector.ui.theme.microTapClickable

@Composable
fun SrtSearchAndNavStrip(
    searchQuery: String,
    currentLineLabel: String,
    canGoPrev: Boolean,
    canGoNext: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSearchFocusChanged: (Boolean) -> Unit,
    onExecuteSearch: () -> Unit,
    onPrevClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SubStyleTheme.colors
    val focusManager = LocalFocusManager.current
    val searchFocusRequester = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SubStyleDimens.ScreenHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Number Pad Timestamp / Line Search Input
        Row(
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
                .background(colors.bgSurface)
                .border(
                    width = if (isFocused) 1.5.dp else 1.dp,
                    color = if (isFocused) colors.accentPrimary else colors.borderSubtle,
                    shape = RoundedCornerShape(SubStyleDimens.RadiusInput)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    runCatching { searchFocusRequester.requestFocus() }
                }
                .padding(start = 10.dp, end = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = if (isFocused) colors.accentSecondary else colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "12.05 or #42",
                        fontSize = 12.5.sp,
                        color = colors.textSecondary.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = burmeseTextStyle(
                        baseSizeSp = 13f,
                        color = colors.textPrimary,
                        applyDynamicScale = false
                    ),
                    cursorBrush = SolidColor(colors.accentPrimary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Search
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            onExecuteSearch()
                            focusManager.clearFocus()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFocusRequester)
                        .onFocusChanged { state ->
                            isFocused = state.isFocused
                            onSearchFocusChanged(state.isFocused)
                        }
                )
            }
            if (searchQuery.isNotEmpty()) {
                Spacer(modifier = Modifier.width(4.dp))
                // Crisp Rounded Box Go Button matching Input/Nav geometry
                Box(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.accentPrimary)
                        .microTapClickable {
                            onExecuteSearch()
                            focusManager.clearFocus()
                        }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Go",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }

        // [ < Prev ] [ #LineNo ] [ Next > ]
        Row(
            modifier = Modifier
                .height(40.dp)
                .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
                .background(colors.bgSurface)
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusInput))
                .padding(horizontal = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .microTapClickable(enabled = canGoPrev, onClick = onPrevClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Previous line",
                    tint = if (canGoPrev) colors.textPrimary else colors.textSecondary.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = currentLineLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.accentSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
                maxLines = 1
            )

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .microTapClickable(enabled = canGoNext, onClick = onNextClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Next line",
                    tint = if (canGoNext) colors.textPrimary else colors.textSecondary.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private enum class DeckModeState {
    MANUAL,
    SRT_EXPANDED,
    SRT_UNIFIED_KEYBOARD
}

@Composable
fun LockedComparisonDeck(
    isManualMode: Boolean,
    isKeyboardUnified: Boolean,
    originalLine: SrtLine?,
    mmLine: SrtLine?,
    originalFileName: String,
    mmFileName: String,
    mmNudgeOffset: Int,
    manualOriginalText: String,
    onManualOriginalChange: (String) -> Unit,
    onPickOriginalSrt: () -> Unit,
    onPickMmSrt: () -> Unit,
    onNudgeMm: (Int) -> Unit,
    onResetNudge: () -> Unit,
    modifier: Modifier = Modifier
) {
    val deckState = when {
        isManualMode -> DeckModeState.MANUAL
        isKeyboardUnified -> DeckModeState.SRT_UNIFIED_KEYBOARD
        else -> DeckModeState.SRT_EXPANDED
    }

    AnimatedContent(
        targetState = deckState,
        transitionSpec = {
            fadeIn(animationSpec = SubStyleMotion.stateTransitionSpec()) togetherWith
                fadeOut(animationSpec = SubStyleMotion.stateTransitionSpec())
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SubStyleDimens.ScreenHorizontalPadding),
        label = "comparisonDeckTransition"
    ) { state ->
        when (state) {
            DeckModeState.MANUAL -> {
                ManualOriginalInputCard(
                    text = manualOriginalText,
                    onTextChange = onManualOriginalChange,
                    modifier = Modifier.fillMaxSize()
                )
            }
            DeckModeState.SRT_UNIFIED_KEYBOARD -> {
                UnifiedComparisonBox(
                    originalLine = originalLine,
                    mmLine = mmLine,
                    mmNudgeOffset = mmNudgeOffset,
                    onNudgeMm = onNudgeMm,
                    modifier = Modifier.fillMaxSize()
                )
            }
            DeckModeState.SRT_EXPANDED -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SubtitleLockedCard(
                        title = "ORIGINAL",
                        timestamp = originalLine?.startTimestamp,
                        fileName = originalFileName,
                        bodyText = originalLine?.text,
                        emptyActionLabel = "Tap to load original.srt",
                        onPickFile = onPickOriginalSrt,
                        trailingHeader = null,
                        modifier = Modifier.weight(1f)
                    )

                    SubtitleLockedCard(
                        title = "MM SUB",
                        timestamp = mmLine?.startTimestamp,
                        fileName = mmFileName,
                        bodyText = mmLine?.text,
                        emptyActionLabel = "Tap to load mmsub.srt",
                        onPickFile = onPickMmSrt,
                        trailingHeader = {
                            ManualNudgeControls(
                                nudgeOffset = mmNudgeOffset,
                                enabled = mmLine != null,
                                onNudge = onNudgeMm,
                                onReset = onResetNudge
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SubtitleLockedCard(
    title: String,
    timestamp: String?,
    fileName: String,
    bodyText: String?,
    emptyActionLabel: String,
    onPickFile: () -> Unit,
    trailingHeader: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier
) {
    val colors = SubStyleTheme.colors
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SubStyleDimens.RadiusCard))
            .background(colors.bgSurface)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusCard))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.accentSecondary,
                    letterSpacing = 0.6.sp
                )
                if (!timestamp.isNullOrBlank()) {
                    Text(
                        text = timestamp,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.bgElevated)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(SubStyleDimens.RadiusPill))
                        .background(colors.bgElevated)
                        .microTapClickable(onClick = onPickFile)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = "Load SRT",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    if (fileName.isNotBlank()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = fileName,
                            fontSize = 10.5.sp,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (trailingHeader != null) {
                Spacer(modifier = Modifier.width(6.dp))
                trailingHeader()
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
            contentAlignment = if (bodyText == null) Alignment.Center else Alignment.TopStart
        ) {
            if (bodyText == null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(SubStyleDimens.RadiusPill))
                        .background(colors.bgElevated)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusPill))
                        .microTapClickable(onClick = onPickFile)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = emptyActionLabel,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.accentSecondary
                    )
                }
            } else {
                SelectionContainer {
                    Text(
                        text = bodyText,
                        style = burmeseTextStyle(
                            baseSizeSp = 15f,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Normal
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun ManualNudgeControls(
    nudgeOffset: Int,
    enabled: Boolean,
    onNudge: (Int) -> Unit,
    onReset: () -> Unit
) {
    val colors = SubStyleTheme.colors

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (nudgeOffset != 0) {
            val offsetText = if (nudgeOffset > 0) "+$nudgeOffset" else "$nudgeOffset"
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(SubStyleDimens.RadiusPill))
                    .background(colors.accentPrimary.copy(alpha = 0.2f))
                    .microTapClickable(enabled = enabled, onClick = onReset)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = offsetText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.accentSecondary
                )
            }
        }

        NudgeChip(label = "-1", enabled = enabled, onClick = { onNudge(-1) })
        NudgeChip(label = "+1", enabled = enabled, onClick = { onNudge(1) })
    }
}

@Composable
private fun NudgeChip(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = SubStyleTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(SubStyleDimens.RadiusPill))
            .background(colors.bgElevated)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusPill))
            .microTapClickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) colors.textPrimary else colors.textSecondary.copy(alpha = 0.4f)
        )
    }
}

@Composable
private fun UnifiedComparisonBox(
    originalLine: SrtLine?,
    mmLine: SrtLine?,
    mmNudgeOffset: Int,
    onNudgeMm: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SubStyleTheme.colors
    val origScroll = rememberScrollState()
    val mmScroll = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SubStyleDimens.RadiusCard))
            .background(colors.bgSurface)
            .border(1.dp, colors.accentPrimary.copy(alpha = 0.45f), RoundedCornerShape(SubStyleDimens.RadiusCard))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(origScroll)
        ) {
            SelectionContainer {
                Text(
                    text = originalLine?.text ?: "No Original SRT loaded",
                    style = burmeseTextStyle(
                        baseSizeSp = 13.5f,
                        color = if (originalLine != null) colors.textPrimary else colors.textSecondary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 6.dp),
            thickness = 1.dp,
            color = colors.borderSubtle
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .verticalScroll(mmScroll)
            ) {
                SelectionContainer {
                    Text(
                        text = mmLine?.text ?: "No MM SRT loaded",
                        style = burmeseTextStyle(
                            baseSizeSp = 13.5f,
                            color = if (mmLine != null) colors.accentSecondary else colors.textSecondary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (mmLine != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    val badge = if (mmNudgeOffset == 0) "MM" else if (mmNudgeOffset > 0) "+$mmNudgeOffset" else "$mmNudgeOffset"
                    Text(
                        text = badge,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        NudgeChip(label = "-1", enabled = true, onClick = { onNudgeMm(-1) })
                        NudgeChip(label = "+1", enabled = true, onClick = { onNudgeMm(1) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualOriginalInputCard(
    text: String,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SubStyleTheme.colors
    val clipboardManager = LocalClipboardManager.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SubStyleDimens.RadiusCard))
            .background(colors.bgSurface)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusCard))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "ORIGINAL WORD / PHRASE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.accentSecondary,
                    letterSpacing = 0.6.sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Required",
                    fontSize = 10.5.sp,
                    color = colors.textSecondary
                )
            }

            SnapPasteOrClearButton(
                hasText = text.isNotEmpty(),
                onPaste = {
                    val clip = clipboardManager.getText()?.text.orEmpty().trim()
                    if (clip.isNotEmpty()) onTextChange(clip)
                },
                onClear = { onTextChange("") }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.fillMaxSize()) {
            if (text.isEmpty()) {
                Text(
                    text = "Type or paste English word, slang, or phrase...",
                    style = burmeseTextStyle(
                        baseSizeSp = 15f,
                        color = colors.textSecondary.copy(alpha = 0.65f)
                    )
                )
            }
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                textStyle = burmeseTextStyle(
                    baseSizeSp = 15.5f,
                    color = colors.textPrimary
                ),
                cursorBrush = SolidColor(colors.accentPrimary),
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun SnapPasteOrClearButton(
    hasText: Boolean,
    onPaste: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SubStyleTheme.colors

    Box(
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(colors.bgElevated)
            .microTapClickable {
                if (hasText) onClear() else onPaste()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (hasText) Icons.Rounded.Close else Icons.Rounded.ContentPaste,
            contentDescription = if (hasText) "Clear" else "Snap Paste",
            tint = if (hasText) colors.textSecondary else colors.accentSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}
