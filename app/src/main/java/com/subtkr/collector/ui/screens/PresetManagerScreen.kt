package com.subtkr.collector.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.subtkr.collector.data.local.PresetFieldType
import com.subtkr.collector.data.local.SuggestionPresetEntity
import com.subtkr.collector.ui.theme.SubStyleDimens
import com.subtkr.collector.ui.theme.SubStyleTheme
import com.subtkr.collector.ui.theme.burmeseTextStyle
import com.subtkr.collector.ui.theme.microTapClickable

@Composable
fun PresetManagerScreen(
    contextPresets: List<SuggestionPresetEntity>,
    tonePresets: List<SuggestionPresetEntity>,
    onBack: () -> Unit,
    onAddPreset: (String, String) -> Unit,
    onUpdatePreset: (SuggestionPresetEntity, String) -> Unit,
    onDeletePreset: (Long) -> Unit,
    onWipeTab: (String) -> Unit
) {
    val colors = SubStyleTheme.colors

    var selectedTab by remember { mutableStateOf(PresetFieldType.CONTEXT) }
    var searchQuery by remember { mutableStateOf("") }
    var newPresetInput by remember { mutableStateOf("") }
    var editingPreset by remember { mutableStateOf<SuggestionPresetEntity?>(null) }
    var editDraft by remember { mutableStateOf("") }
    var showWipeConfirmDialog by remember { mutableStateOf(false) }

    val activeSource = if (selectedTab == PresetFieldType.CONTEXT) contextPresets else tonePresets
    val activeTabLabel = if (selectedTab == PresetFieldType.CONTEXT) "Context" else "Tone / Rule"

    val filteredList = remember(activeSource, searchQuery) {
        val q = searchQuery.trim().replace(" ", "").lowercase()
        if (q.isEmpty()) {
            activeSource
        } else {
            activeSource.filter {
                it.textValue.replace(" ", "").lowercase().contains(q)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
            .statusBarsPadding()
            .imePadding()
    ) {
        // Header with Back + One-Tap Tab Wipe Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SubStyleDimens.ScreenHorizontalPadding, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.bgSurface)
                    .border(1.dp, colors.borderSubtle, CircleShape)
                    .microTapClickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Smart Suggestions",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "Manage Context & Tone / Rule dictionary",
                    fontSize = 12.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (activeSource.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.error.copy(alpha = 0.12f))
                        .border(1.dp, colors.error.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .microTapClickable { showWipeConfirmDialog = true }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = "Wipe tab presets",
                        tint = colors.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Wipe",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.error
                    )
                }
            }
        }

        // Fixed Top Controls: Tabs + Add + Search
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SubStyleDimens.ScreenHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(SubStyleDimens.RadiusPill))
                    .background(colors.bgSurface)
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusPill))
                    .padding(3.dp)
            ) {
                ManagerTabChip(
                    label = "Context (${contextPresets.size})",
                    selected = selectedTab == PresetFieldType.CONTEXT,
                    onClick = { selectedTab = PresetFieldType.CONTEXT },
                    modifier = Modifier.weight(1f)
                )
                ManagerTabChip(
                    label = "Tone / Rule (${tonePresets.size})",
                    selected = selectedTab == PresetFieldType.TONE,
                    onClick = { selectedTab = PresetFieldType.TONE },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
                        .background(colors.bgSurface)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusInput))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (newPresetInput.isEmpty()) {
                        Text(
                            text = "Add new $activeTabLabel...",
                            fontSize = 13.sp,
                            color = colors.textSecondary.copy(alpha = 0.65f)
                        )
                    }
                    BasicTextField(
                        value = newPresetInput,
                        onValueChange = { newPresetInput = it },
                        singleLine = true,
                        textStyle = burmeseTextStyle(13.5f, colors.textPrimary, applyDynamicScale = false),
                        cursorBrush = SolidColor(colors.accentPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
                        .background(colors.accentPrimary)
                        .microTapClickable {
                            if (newPresetInput.isNotBlank()) {
                                onAddPreset(selectedTab, newPresetInput)
                                newPresetInput = ""
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add preset",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
                    .background(colors.bgElevated)
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusInput))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Filter saved presets...",
                            fontSize = 12.5.sp,
                            color = colors.textSecondary.copy(alpha = 0.7f)
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = burmeseTextStyle(13f, colors.textPrimary, applyDynamicScale = false),
                        cursorBrush = SolidColor(colors.accentPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .microTapClickable { searchQuery = "" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear filter",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (activeSource.isEmpty()) {
                        "No presets yet. Add above or type new ones during capture."
                    } else {
                        "No matching presets found."
                    },
                    fontSize = 13.sp,
                    color = colors.textSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(
                    start = SubStyleDimens.ScreenHorizontalPadding,
                    end = SubStyleDimens.ScreenHorizontalPadding,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = filteredList,
                    key = { it.presetId }
                ) { preset ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.bgSurface)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.textValue,
                                style = burmeseTextStyle(14f, colors.textPrimary, applyDynamicScale = false),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Used ${preset.usageFrequency}x",
                                fontSize = 11.sp,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.bgElevated)
                                .microTapClickable {
                                    editingPreset = preset
                                    editDraft = preset.textValue
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit",
                                tint = colors.accentSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.bgElevated)
                                .microTapClickable { onDeletePreset(preset.presetId) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete",
                                tint = colors.error,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Edit Preset Dialog
    val activeEdit = editingPreset
    if (activeEdit != null) {
        AlertDialog(
            onDismissRequest = { editingPreset = null },
            containerColor = colors.bgSurface,
            title = {
                Text(
                    text = "Edit Preset",
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
                        .background(colors.bgPrimary)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusInput))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    BasicTextField(
                        value = editDraft,
                        onValueChange = { editDraft = it },
                        singleLine = true,
                        textStyle = burmeseTextStyle(13.5f, colors.textPrimary, applyDynamicScale = false),
                        cursorBrush = SolidColor(colors.accentPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdatePreset(activeEdit, editDraft)
                        editingPreset = null
                    }
                ) {
                    Text("Save", color = colors.accentSecondary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPreset = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    // Wipe Tab Confirmation Dialog
    if (showWipeConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showWipeConfirmDialog = false },
            containerColor = colors.bgSurface,
            title = {
                Text(
                    text = "Wipe all $activeTabLabel presets?",
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = "This will permanently delete all ${activeSource.size} saved $activeTabLabel items from this device. Your Google Sheet data will not be affected.",
                    color = colors.textSecondary,
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onWipeTab(selectedTab)
                        searchQuery = ""
                        showWipeConfirmDialog = false
                    }
                ) {
                    Text("Wipe All", color = colors.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirmDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun ManagerTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SubStyleTheme.colors
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(SubStyleDimens.RadiusPill))
            .background(if (selected) colors.accentPrimary else Color.Transparent)
            .microTapClickable(showRipple = false, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Color.White else colors.textSecondary
        )
    }
}
