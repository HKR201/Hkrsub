package com.subtkr.collector.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.subtkr.collector.data.local.AppSettings
import com.subtkr.collector.data.local.LocalSyncQueueEntity
import com.subtkr.collector.data.local.SyncStatus
import com.subtkr.collector.data.local.ThemeMode
import com.subtkr.collector.ui.theme.SubStyleDimens
import com.subtkr.collector.ui.theme.SubStyleMotion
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
    isMarkingDone: Boolean,
    pendingCount: Int,
    queueItems: List<LocalSyncQueueEntity>,
    contextPresetCount: Int,
    tonePresetCount: Int,
    onBack: () -> Unit,
    onOpenPresetManager: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onTextScaleChange: (Float) -> Unit,
    onSaveSyncConfig: (String, String) -> Unit,
    onTriggerSync: () -> Unit,
    onMarkAllToLearnDone: () -> Unit,
    onDeleteQueueItem: (String) -> Unit,
    onClearSyncedHistory: () -> Unit
) {
    val colors = SubStyleTheme.colors
    val scrollState = rememberScrollState()

    var showConnectionDialog by remember { mutableStateOf(false) }
    var showMarkDoneDialog by remember { mutableStateOf(false) }

    val initialScaleIndex = remember(settings.textScale) {
        TEXT_SCALE_STEPS.indices.minByOrNull { idx ->
            kotlin.math.abs(TEXT_SCALE_STEPS[idx].first - settings.textScale)
        } ?: 1
    }
    var sliderIndex by remember(initialScaleIndex) { mutableIntStateOf(initialScaleIndex) }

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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = SubStyleDimens.ScreenHorizontalPadding)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            // 1. Appearance Section: [ System | Light | Dark ] Segmented Pill
            SettingsSectionCard(title = "APPEARANCE") {
                Text(
                    text = "Theme Mode",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Text(
                    text = when (settings.themeMode) {
                        ThemeMode.SYSTEM -> "Follows your phone's system Dark/Light setting"
                        ThemeMode.LIGHT -> "Always Light Mode (Deep Teal accent)"
                        ThemeMode.DARK -> "Always Dark Mode (Deep Teal accent)"
                    },
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(SubStyleDimens.RadiusPill))
                        .background(colors.bgPrimary)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusPill))
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ThemeModeSegment(
                        label = "System",
                        icon = Icons.Rounded.BrightnessAuto,
                        selected = settings.themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                        modifier = Modifier.weight(1f)
                    )
                    ThemeModeSegment(
                        label = "Light",
                        icon = Icons.Rounded.LightMode,
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                        modifier = Modifier.weight(1f)
                    )
                    ThemeModeSegment(
                        label = "Dark",
                        icon = Icons.Rounded.DarkMode,
                        selected = settings.themeMode == ThemeMode.DARK,
                        onClick = { onThemeModeChange(ThemeMode.DARK) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2. Dynamic Typography Scale Section
            SettingsSectionCard(title = "BURMESE TYPOGRAPHY SCALE") {
                val activeStep = TEXT_SCALE_STEPS[sliderIndex.coerceIn(0, TEXT_SCALE_STEPS.lastIndex)]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Subtitle & Input Size",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${activeStep.second} (${activeStep.first}x)",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentSecondary,
                        maxLines = 1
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

            // 3. Dedicated Smart Suggestions Manager Navigation Card
            SettingsSectionCard(title = "SMART SUGGESTIONS DICTIONARY") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
                        .background(colors.bgPrimary)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusInput))
                        .microTapClickable(onClick = onOpenPresetManager)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.accentPrimary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.accentSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Manage Presets",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Context ($contextPresetCount) • Tone / Rule ($tonePresetCount)",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open Presets",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 4. Sync, Remote To_Learn Done & Masked Google Sheets Bridge Section
            SettingsSectionCard(title = "OFFLINE QUEUE & GOOGLE SHEETS") {
                val syncedCount = queueItems.count { it.syncStatus == SyncStatus.SYNCED }
                val failedCount = queueItems.count { it.syncStatus == SyncStatus.FAILED }
                val isConnected = settings.appsScriptUrl.isNotBlank()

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

                Spacer(modifier = Modifier.height(8.dp))

                // Remote Trigger: Mark all pending To_Learn rows as Done in Google Sheet
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(SubStyleDimens.RadiusButton))
                        .background(colors.bgElevated)
                        .border(
                            width = 1.dp,
                            color = if (isConnected && isOnline) colors.accentPrimary.copy(alpha = 0.65f) else colors.borderSubtle,
                            shape = RoundedCornerShape(SubStyleDimens.RadiusButton)
                        )
                        .microTapClickable(enabled = !isMarkingDone) {
                            if (isConnected && isOnline) {
                                showMarkDoneDialog = true
                            } else {
                                onMarkAllToLearnDone()
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isMarkingDone) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colors.accentSecondary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = null,
                            tint = if (isConnected && isOnline) colors.accentSecondary else colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isMarkingDone) "Updating Sheet..." else "Mark To_Learn as Done",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isConnected && isOnline) colors.textPrimary else colors.textSecondary
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = colors.borderSubtle
                )

                // Compact, Private Sheet Connection Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
                        .background(colors.bgPrimary)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusInput))
                        .microTapClickable { showConnectionDialog = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isConnected) Icons.Rounded.Link else Icons.Rounded.LinkOff,
                        contentDescription = null,
                        tint = if (isConnected) Color(0xFF059669) else colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Google Sheet Endpoint",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (isConnected) "Connected • Credentials hidden" else "Offline Mode • Tap to configure",
                            fontSize = 11.5.sp,
                            color = if (isConnected) Color(0xFF059669) else colors.textSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(SubStyleDimens.RadiusPill))
                            .background(colors.bgElevated)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusPill))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "Configure",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accentSecondary
                        )
                    }
                }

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

    if (showConnectionDialog) {
        SheetConnectionDialog(
            initialUrl = settings.appsScriptUrl,
            initialSecret = settings.apiSecret,
            onDismiss = { showConnectionDialog = false },
            onSave = { url, secret ->
                onSaveSyncConfig(url, secret)
                showConnectionDialog = false
            }
        )
    }

    if (showMarkDoneDialog) {
        AlertDialog(
            onDismissRequest = { showMarkDoneDialog = false },
            containerColor = colors.bgSurface,
            title = {
                Text(
                    text = "Mark all To_Learn as Done?",
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = "This will set Status = Done for all pending rows in Dialogue_Style and clear your To_Learn tab. Use this after Gemini finishes updating your Taste Skill.",
                    color = colors.textSecondary,
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showMarkDoneDialog = false
                        onMarkAllToLearnDone()
                    }
                ) {
                    Text("Mark Done", color = colors.accentSecondary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showMarkDoneDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun ThemeModeSegment(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SubStyleTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) colors.accentPrimary else Color.Transparent,
        animationSpec = SubStyleMotion.stateTransitionSpec(),
        label = "themeSegmentBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else colors.textSecondary,
        animationSpec = SubStyleMotion.stateTransitionSpec(),
        label = "themeSegmentText"
    )

    Row(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(SubStyleDimens.RadiusPill))
            .background(bg)
            .microTapClickable(showRipple = false, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun SheetConnectionDialog(
    initialUrl: String,
    initialSecret: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val colors = SubStyleTheme.colors
    var urlDraft by remember { mutableStateOf(initialUrl) }
    var secretDraft by remember { mutableStateOf(initialSecret) }
    var showSecret by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.bgSurface,
        title = {
            Text(
                text = "Google Sheet Connection",
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Apps Script Web App URL",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
                        .background(colors.bgPrimary)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusInput))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (urlDraft.isEmpty()) {
                        Text(
                            text = "https://script.google.com/macros/s/.../exec",
                            fontSize = 12.sp,
                            color = colors.textSecondary.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        singleLine = true,
                        textStyle = burmeseTextStyle(12.5f, colors.textPrimary, applyDynamicScale = false),
                        cursorBrush = SolidColor(colors.accentPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = "API Secret Token (Optional)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
                        .background(colors.bgPrimary)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusInput))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (secretDraft.isEmpty()) {
                            Text(
                                text = "Optional secret key",
                                fontSize = 12.sp,
                                color = colors.textSecondary.copy(alpha = 0.6f)
                            )
                        }
                        BasicTextField(
                            value = secretDraft,
                            onValueChange = { secretDraft = it },
                            singleLine = true,
                            visualTransformation = if (showSecret) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            textStyle = burmeseTextStyle(12.5f, colors.textPrimary, applyDynamicScale = false),
                            cursorBrush = SolidColor(colors.accentPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .microTapClickable { showSecret = !showSecret },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (showSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showSecret) "Hide Secret" else "Show Secret",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(urlDraft, secretDraft) }) {
                Text("Save", color = colors.accentSecondary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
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
