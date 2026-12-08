package com.subtkr.collector.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.subtkr.collector.data.local.AppSettings
import com.subtkr.collector.data.local.LocalSyncQueueEntity
import com.subtkr.collector.data.local.PresetFieldType
import com.subtkr.collector.data.local.SuggestionPresetEntity
import com.subtkr.collector.data.local.SyncStatus
import com.subtkr.collector.ui.theme.SubStyleDimens
import com.subtkr.collector.ui.theme.SubStyleTheme
import com.subtkr.collector.ui.theme.burmeseTextStyle
import com.subtkr.collector.ui.theme.microTapClickable
import kotlin.math.roundToInt

private val TEXT_SCALE_STEPS = listOf(
    0.85f to "Small",
    1.00f to "Default",
    1.15f to "Large",
    1.30f to "XL"
)

@Composable
fun MoreScreen(
    settings: AppSettings,
    isOnline: Boolean,
    isSyncing: Boolean,
    pendingCount: Int,
    queueItems: List<LocalSyncQueueEntity>,
    contextPresets: List<SuggestionPresetEntity>,
    tonePresets: List<SuggestionPresetEntity>,
    statusBanner: String?,
    onBack: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onTextScaleChange: (Float) -> Unit,
    onAddPreset: (String, String) -> Unit,
    onUpdatePreset: (SuggestionPresetEntity, String) -> Unit,
    onDeletePreset: (Long) -> Unit,
    onSaveSyncConfig: (String, String) -> Unit,
    onTriggerSync: () -> Unit,
    onDeleteQueueItem: (String) -> Unit,
    onClearSyncedHistory: () -> Unit,
    onClearBanner: () -> Unit
) {
    val colors = SubStyleTheme.colors
    val scrollState = rememberScrollState()

    var selectedPresetTab by remember { mutableStateOf(PresetFieldType.CONTEXT) }
    var newPresetInput by remember { mutableStateOf("") }
    var editingPreset by remember { mutableStateOf<SuggestionPresetEntity?>(null) }
    var editPresetDraft by remember { mutableStateOf("") }

    var urlInput by remember(settings.appsScriptUrl) { mutableStateOf(settings.appsScriptUrl) }
    var secretInput by remember(settings.apiSecret) { mutableStateOf(settings.apiSecret) }

    val initialScaleIndex = remember(settings.textScale) {
        TEXT_SCALE_STEPS.indices.minByOrNull { idx ->
            kotlin.math.abs(TEXT_SCALE_STEPS[idx].first - settings.textScale)
        } ?: 1
    }
    var sliderIndex by remember(initialScaleIndex) { mutableIntStateOf(initialScaleIndex) }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            kotlinx.coroutines.delay(2_400)
            onClearBanner()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
            .statusBarsPadding()
    ) {
        // Top Header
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
            Column {
                Text(
                    text = "More & Settings",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "Appearance, Presets & Offline Sync Engine",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }
        }

        if (statusBanner != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SubStyleDimens.ScreenHorizontalPadding, vertical = 4.dp)
                    .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
                    .background(colors.accentPrimary.copy(alpha = 0.16f))
                    .border(1.dp, colors.accentPrimary, RoundedCornerShape(SubStyleDimens.RadiusInput))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = statusBanner,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = SubStyleDimens.ScreenHorizontalPadding)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            // 1. Appearance Section
            SettingsSectionCard(title = "APPEARANCE") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (settings.isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = colors.accentSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (settings.isDarkMode) "Dark Mode" else "Light Mode",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Deep Teal Material 3 Expressive palette",
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                        }
                    }

                    Switch(
                        checked = settings.isDarkMode,
                        onCheckedChange = onToggleDarkMode,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colors.accentPrimary,
                            uncheckedThumbColor = colors.textSecondary,
                            uncheckedTrackColor = colors.bgElevated
                        )
                    )
                }
            }

            // 2. Dynamic Typography Scale Section
            SettingsSectionCard(title = "BURMESE TYPOGRAPHY SCALE") {
                val activeStep = TEXT_SCALE_STEPS[sliderIndex.coerceIn(0, TEXT_SCALE_STEPS.lastIndex)]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Subtitle & Input Text Size",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${activeStep.second} (${activeStep.first}x)",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentSecondary
                    )
                }

                Slider(
                    value = sliderIndex.toFloat(),
                    onValueChange = { raw ->
                        val nextIdx = raw.roundToInt().coerceIn(0, TEXT_SCALE_STEPS.lastIndex)
                        if (nextIdx != sliderIndex) {
                            sliderIndex = nextIdx
                            onTextScaleChange(TEXT_SCALE_STEPS[nextIdx].first)
                        }
                    },
                    valueRange = 0f..3f,
                    steps = 2,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accentPrimary,
                        activeTrackColor = colors.accentPrimary,
                        inactiveTrackColor = colors.bgElevated
                    )
                )

                // Live Burmese Box-Lock Preview
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
                        .background(colors.bgPrimary)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusInput))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "LIVE PREVIEW (1.55x Line Height)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ကျွန်တော် ကြိုက်တဲ့ မြန်မာစကားအာဘော် စမ်းသပ်ပြသခြင်း — ယပင့်၊ ရရစ်၊ အောက်မြစ် မပြတ်စေရ။",
                        style = burmeseTextStyle(baseSizeSp = 15f)
                    )
                }
            }

            // 3. Smart Suggestions CRUD Section
            SettingsSectionCard(title = "SMART SUGGESTIONS PRESETS") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(SubStyleDimens.RadiusPill))
                        .background(colors.bgPrimary)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusPill))
                        .padding(3.dp)
                ) {
                    PresetTabChip(
                        label = "Context (${contextPresets.size})",
                        selected = selectedPresetTab == PresetFieldType.CONTEXT,
                        onClick = { selectedPresetTab = PresetFieldType.CONTEXT },
                        modifier = Modifier.weight(1f)
                    )
                    PresetTabChip(
                        label = "Tone / Rule (${tonePresets.size})",
                        selected = selectedPresetTab == PresetFieldType.TONE,
                        onClick = { selectedPresetTab = PresetFieldType.TONE },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Add New Preset Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
                            .background(colors.bgPrimary)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusInput))
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (newPresetInput.isEmpty()) {
                            Text(
                                text = "Add new ${if (selectedPresetTab == PresetFieldType.CONTEXT) "Context" else "Tone / Rule"}...",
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
                            .size(42.dp)
                            .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
                            .background(colors.accentPrimary)
                            .microTapClickable {
                                if (newPresetInput.isNotBlank()) {
                                    onAddPreset(selectedPresetTab, newPresetInput)
                                    newPresetInput = ""
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add preset",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val activeList = if (selectedPresetTab == PresetFieldType.CONTEXT) contextPresets else tonePresets
                if (activeList.isEmpty()) {
                    Text(
                        text = "No presets yet. Typing new values in Capture Screen will also auto-save them here.",
                        fontSize = 12.5.sp,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeList.forEach { preset ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.bgPrimary)
                                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.textValue,
                                        style = burmeseTextStyle(13.5f, colors.textPrimary, applyDynamicScale = false),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Used ${preset.usageFrequency}x",
                                        fontSize = 11.sp,
                                        color = colors.textSecondary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .microTapClickable {
                                            editingPreset = preset
                                            editPresetDraft = preset.textValue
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
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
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

            // 4. Sync & Google Sheets Bridge Section
            SettingsSectionCard(title = "OFFLINE QUEUE & GOOGLE SHEETS SYNC") {
                val syncedCount = queueItems.count { it.syncStatus == SyncStatus.SYNCED }
                val failedCount = queueItems.count { it.syncStatus == SyncStatus.FAILED }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QueueStatBadge("Pending", pendingCount.toString(), colors.accentSecondary, Modifier.weight(1f))
                    QueueStatBadge("Synced", syncedCount.toString(), Color(0xFF059669), Modifier.weight(1f))
                    QueueStatBadge("Failed", failedCount.toString(), colors.error, Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(SubStyleDimens.RadiusButton))
                            .background(colors.accentPrimary)
                            .microTapClickable(enabled = !isSyncing, onClick = onTriggerSync),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isSyncing) "Syncing..." else "Manual Sync / Retry",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }

                    if (syncedCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(SubStyleDimens.RadiusButton))
                                .background(colors.bgElevated)
                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusButton))
                                .microTapClickable(onClick = onClearSyncedHistory),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear Synced",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = colors.borderSubtle
                )

                Text(
                    text = "Google Apps Script Web App URL (Optional until ready)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))

                StyledConfigField(
                    value = urlInput,
                    placeholder = "https://script.google.com/macros/s/.../exec",
                    onValueChange = { urlInput = it }
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "API Secret Token (Optional)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))

                StyledConfigField(
                    value = secretInput,
                    placeholder = "Leave blank if Apps Script has no token check",
                    onValueChange = { secretInput = it }
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(SubStyleDimens.RadiusButton))
                        .background(colors.bgElevated)
                        .border(1.dp, colors.accentPrimary.copy(alpha = 0.6f), RoundedCornerShape(SubStyleDimens.RadiusButton))
                        .microTapClickable {
                            onSaveSyncConfig(urlInput, secretInput)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        tint = colors.accentSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Save Sheet Connection",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                }

                // Recent Local Queue Entries (inspect offline captures)
                if (queueItems.isNotEmpty()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = colors.borderSubtle
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LOCAL QUEUE (${queueItems.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textSecondary
                        )
                        Text(
                            text = if (isOnline) "Network: Online" else "Network: Offline",
                            fontSize = 11.sp,
                            color = if (isOnline) colors.accentSecondary else colors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        queueItems.take(15).forEach { entry ->
                            QueueEntryRow(
                                entry = entry,
                                onDelete = { onDeleteQueueItem(entry.entryId) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Edit Preset Modal Dialog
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
                StyledConfigField(
                    value = editPresetDraft,
                    placeholder = "Preset text",
                    onValueChange = { editPresetDraft = it }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdatePreset(activeEdit, editPresetDraft)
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
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = SubStyleTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SubStyleDimens.RadiusCard))
            .background(colors.bgSurface)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusCard))
            .padding(14.dp)
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = colors.accentSecondary,
            letterSpacing = 0.6.sp
        )
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun PresetTabChip(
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

@Composable
private fun QueueStatBadge(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = SubStyleTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.bgPrimary)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun StyledConfigField(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit
) {
    val colors = SubStyleTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
            .background(colors.bgPrimary)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusInput))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                fontSize = 12.5.sp,
                color = colors.textSecondary.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = burmeseTextStyle(13f, colors.textPrimary, applyDynamicScale = false),
            cursorBrush = SolidColor(colors.accentPrimary),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun QueueEntryRow(
    entry: LocalSyncQueueEntity,
    onDelete: () -> Unit
) {
    val colors = SubStyleTheme.colors
    val statusIcon = when (entry.syncStatus) {
        SyncStatus.SYNCED -> Icons.Rounded.CheckCircle
        SyncStatus.FAILED -> Icons.Rounded.ErrorOutline
        else -> Icons.Rounded.CloudOff
    }
    val statusTint = when (entry.syncStatus) {
        SyncStatus.SYNCED -> Color(0xFF059669)
        SyncStatus.FAILED -> colors.error
        else -> colors.accentSecondary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.bgPrimary)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = statusIcon,
            contentDescription = entry.syncStatus,
            tint = statusTint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.customStylePreview,
                style = burmeseTextStyle(13f, colors.textPrimary, FontWeight.Medium, applyDynamicScale = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "[${entry.sourceType}] ${entry.originalPreview}",
                fontSize = 11.sp,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!entry.lastError.isNullOrBlank()) {
                Text(
                    text = entry.lastError,
                    fontSize = 10.5.sp,
                    color = colors.error,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .microTapClickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = "Delete queue entry",
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
