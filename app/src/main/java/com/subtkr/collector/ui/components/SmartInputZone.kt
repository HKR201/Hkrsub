package com.subtkr.collector.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import com.subtkr.collector.data.local.SuggestionPresetEntity
import com.subtkr.collector.ui.theme.SubStyleDimens
import com.subtkr.collector.ui.theme.SubStyleMotion
import com.subtkr.collector.ui.theme.SubStyleTheme
import com.subtkr.collector.ui.theme.burmeseTextStyle
import com.subtkr.collector.ui.theme.microTapClickable

private enum class ExpandTarget { NONE, CONTEXT, TONE }

@Composable
fun SmartInputZone(
    customStyleText: String,
    contextText: String,
    toneText: String,
    contextPresets: List<SuggestionPresetEntity>,
    tonePresets: List<SuggestionPresetEntity>,
    isCustomStyleFocused: Boolean,
    onCustomStyleFocusChanged: (Boolean) -> Unit,
    onCustomStyleChange: (String) -> Unit,
    onContextChange: (String) -> Unit,
    onToneChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SubStyleTheme.colors
    val clipboardManager = LocalClipboardManager.current

    val contextFocusRequester = remember { FocusRequester() }
    val toneFocusRequester = remember { FocusRequester() }
    var pendingFocusTarget by remember { mutableStateOf(ExpandTarget.NONE) }

    // When pills expand back to full 50/50 boxes because user tapped one, auto-focus that input.
    LaunchedEffect(isCustomStyleFocused, pendingFocusTarget) {
        if (!isCustomStyleFocused && pendingFocusTarget != ExpandTarget.NONE) {
            when (pendingFocusTarget) {
                ExpandTarget.CONTEXT -> runCatching { contextFocusRequester.requestFocus() }
                ExpandTarget.TONE -> runCatching { toneFocusRequester.requestFocus() }
                ExpandTarget.NONE -> Unit
            }
            pendingFocusTarget = ExpandTarget.NONE
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SubStyleDimens.ScreenHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Custom Style Input Box (Required) with One-Tap Snap Paste / Clear
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
                .background(colors.bgSurface)
                .border(
                    width = if (isCustomStyleFocused) 1.5.dp else 1.dp,
                    color = if (isCustomStyleFocused) colors.accentPrimary else colors.borderSubtle,
                    shape = RoundedCornerShape(SubStyleDimens.RadiusInput)
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "CUSTOM STYLE (BURMESE)",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.accentSecondary,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = "Required",
                    fontSize = 10.sp,
                    color = colors.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp, max = 92.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (customStyleText.isEmpty()) {
                        Text(
                            text = "ကိုယ်ပိုင်အာဘော် မြန်မာစာတန်း ရိုက်ထည့်ပါ...",
                            style = burmeseTextStyle(
                                baseSizeSp = 14.5f,
                                color = colors.textSecondary.copy(alpha = 0.65f)
                            )
                        )
                    }
                    BasicTextField(
                        value = customStyleText,
                        onValueChange = onCustomStyleChange,
                        maxLines = 3,
                        textStyle = burmeseTextStyle(
                            baseSizeSp = 15f,
                            color = colors.textPrimary
                        ),
                        cursorBrush = SolidColor(colors.accentPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { state ->
                                onCustomStyleFocusChanged(state.isFocused)
                            }
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                SnapPasteOrClearButton(
                    hasText = customStyleText.isNotEmpty(),
                    onPaste = {
                        val clip = clipboardManager.getText()?.text.orEmpty().trim()
                        if (clip.isNotEmpty()) onCustomStyleChange(clip)
                    },
                    onClear = { onCustomStyleChange("") }
                )
            }
        }

        // 2. Context & Tone/Rule Focus-Collapse Zone (240ms Expressive Transition)
        AnimatedContent(
            targetState = isCustomStyleFocused,
            transitionSpec = {
                fadeIn(animationSpec = SubStyleMotion.stateTransitionSpec()) togetherWith
                    fadeOut(animationSpec = SubStyleMotion.stateTransitionSpec())
            },
            label = "contextToneCollapseTransition"
        ) { collapsedToPills ->
            if (collapsedToPills) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CollapsedMetadataPill(
                        placeholder = "+ Context",
                        currentValue = contextText,
                        onClick = {
                            pendingFocusTarget = ExpandTarget.CONTEXT
                            onCustomStyleFocusChanged(false)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    CollapsedMetadataPill(
                        placeholder = "+ Tone / Rule",
                        currentValue = toneText,
                        onClick = {
                            pendingFocusTarget = ExpandTarget.TONE
                            onCustomStyleFocusChanged(false)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SmartSuggestionBox(
                        label = "CONTEXT",
                        placeholder = "e.g. Argument",
                        value = contextText,
                        presets = contextPresets,
                        focusRequester = contextFocusRequester,
                        onValueChange = onContextChange,
                        modifier = Modifier.weight(1f)
                    )
                    SmartSuggestionBox(
                        label = "TONE / RULE",
                        placeholder = "e.g. Casual slang",
                        value = toneText,
                        presets = tonePresets,
                        focusRequester = toneFocusRequester,
                        onValueChange = onToneChange,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CollapsedMetadataPill(
    placeholder: String,
    currentValue: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SubStyleTheme.colors
    val hasValue = currentValue.isNotBlank()

    Row(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(SubStyleDimens.RadiusPill))
            .background(if (hasValue) colors.accentPrimary.copy(alpha = 0.16f) else colors.bgSurface)
            .border(
                width = 1.dp,
                color = if (hasValue) colors.accentPrimary else colors.borderSubtle,
                shape = RoundedCornerShape(SubStyleDimens.RadiusPill)
            )
            .microTapClickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (hasValue) Icons.Rounded.Check else Icons.Rounded.Add,
            contentDescription = null,
            tint = if (hasValue) colors.accentSecondary else colors.textSecondary,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = if (hasValue) currentValue else placeholder.removePrefix("+ "),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = if (hasValue) colors.textPrimary else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SmartSuggestionBox(
    label: String,
    placeholder: String,
    value: String,
    presets: List<SuggestionPresetEntity>,
    focusRequester: FocusRequester,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SubStyleTheme.colors
    val clipboardManager = LocalClipboardManager.current
    var isFocused by remember { mutableStateOf(false) }

    val filteredSuggestions = remember(value, presets) {
        val query = value.trim()
        val matches = if (query.isEmpty()) {
            presets
        } else {
            presets.filter { it.textValue.contains(query, ignoreCase = true) }
        }
        matches
            .filterNot { it.textValue.equals(query, ignoreCase = true) }
            .take(5)
    }

    val showDropdown = isFocused && filteredSuggestions.isNotEmpty()

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
                .background(colors.bgSurface)
                .border(
                    width = if (isFocused) 1.5.dp else 1.dp,
                    color = if (isFocused) colors.accentPrimary else colors.borderSubtle,
                    shape = RoundedCornerShape(SubStyleDimens.RadiusInput)
                )
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textSecondary,
                letterSpacing = 0.4.sp
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = burmeseTextStyle(
                                baseSizeSp = 12.5f,
                                color = colors.textSecondary.copy(alpha = 0.6f),
                                applyDynamicScale = false
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = burmeseTextStyle(
                            baseSizeSp = 13f,
                            color = colors.textPrimary,
                            applyDynamicScale = false
                        ),
                        cursorBrush = SolidColor(colors.accentPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onFocusChanged { isFocused = it.isFocused }
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                SnapPasteOrClearButton(
                    hasText = value.isNotEmpty(),
                    onPaste = {
                        val clip = clipboardManager.getText()?.text.orEmpty().trim()
                        if (clip.isNotEmpty()) onValueChange(clip)
                    },
                    onClear = { onValueChange("") },
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        DropdownMenu(
            expanded = showDropdown,
            onDismissRequest = { isFocused = false },
            properties = PopupProperties(focusable = false),
            modifier = Modifier
                .background(colors.bgElevated)
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp))
        ) {
            filteredSuggestions.forEach { preset ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = preset.textValue,
                            style = burmeseTextStyle(
                                baseSizeSp = 13f,
                                color = colors.textPrimary,
                                applyDynamicScale = false
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    onClick = {
                        onValueChange(preset.textValue)
                    }
                )
            }
        }
    }
}
