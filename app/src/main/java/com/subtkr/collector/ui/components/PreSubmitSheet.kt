package com.subtkr.collector.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.subtkr.collector.ui.theme.SubStyleDimens
import com.subtkr.collector.ui.theme.SubStyleTheme
import com.subtkr.collector.ui.theme.burmeseTextStyle
import com.subtkr.collector.ui.theme.microTapClickable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreSubmitContextSheet(
    isManualMode: Boolean,
    originalPreview: String,
    customStylePreview: String,
    prevOriginalLineText: String?,
    nextOriginalLineText: String?,
    includePrevLine: Boolean,
    includeNextLine: Boolean,
    onTogglePrevLine: (Boolean) -> Unit,
    onToggleNextLine: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onConfirmSubmit: () -> Unit
) {
    val colors = SubStyleTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bgSurface,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(
            topStart = SubStyleDimens.RadiusCard,
            topEnd = SubStyleDimens.RadiusCard
        ),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = colors.borderSubtle)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isManualMode) "Confirm Manual Entry" else "Context Window & Submit",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            // Entry Preview Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
                    .background(colors.bgElevated)
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusInput))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = originalPreview,
                    style = burmeseTextStyle(
                        baseSizeSp = 13f,
                        color = colors.textSecondary,
                        applyDynamicScale = false
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = customStylePreview,
                    style = burmeseTextStyle(
                        baseSizeSp = 14.5f,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Medium,
                        applyDynamicScale = false
                    ),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Prev / Next Original Line Toggles (Hidden in Manual Mode)
            if (!isManualMode) {
                ContextToggleRow(
                    title = "Include Prev Original Line",
                    preview = prevOriginalLineText,
                    checked = includePrevLine && !prevOriginalLineText.isNullOrBlank(),
                    enabled = !prevOriginalLineText.isNullOrBlank(),
                    onCheckedChange = onTogglePrevLine
                )

                ContextToggleRow(
                    title = "Include Next Original Line",
                    preview = nextOriginalLineText,
                    checked = includeNextLine && !nextOriginalLineText.isNullOrBlank(),
                    enabled = !nextOriginalLineText.isNullOrBlank(),
                    onCheckedChange = onToggleNextLine
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Primary Confirm Submit Action
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(SubStyleDimens.RadiusButton))
                    .background(colors.accentPrimary)
                    .microTapClickable(onClick = onConfirmSubmit),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Confirm Submit",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ContextToggleRow(
    title: String,
    preview: String?,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = SubStyleTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SubStyleDimens.RadiusInput))
            .background(colors.bgPrimary)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusInput))
            .microTapClickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) colors.textPrimary else colors.textSecondary.copy(alpha = 0.5f)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = preview ?: "No adjacent subtitle line",
                style = burmeseTextStyle(
                    baseSizeSp = 12f,
                    color = colors.textSecondary,
                    applyDynamicScale = false
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.accentPrimary,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.bgElevated
            )
        )
    }
}
