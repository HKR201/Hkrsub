package com.subtkr.collector.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.subtkr.collector.ui.theme.SubStyleDimens
import com.subtkr.collector.ui.theme.SubStyleMotion
import com.subtkr.collector.ui.theme.SubStyleTheme
import com.subtkr.collector.ui.theme.microTapClickable
import com.subtkr.collector.ui.theme.resolveSyncPillColors

@Composable
fun TopCaptureBar(
    isManualMode: Boolean,
    isOnline: Boolean,
    pendingCount: Int,
    isSyncing: Boolean,
    onModeChange: (Boolean) -> Unit,
    onSyncClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SubStyleTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = SubStyleDimens.ScreenHorizontalPadding,
                vertical = 8.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // [ SRT | Manual ] Pill Switcher
        ModePillSwitcher(
            isManualMode = isManualMode,
            onModeChange = onModeChange
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 4-State Semantic Sync Pill Button
            SyncStatusPillButton(
                isOnline = isOnline,
                pendingCount = pendingCount,
                isSyncing = isSyncing,
                onClick = onSyncClick
            )

            // More (⋮) Icon Button
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.bgSurface)
                    .border(1.dp, colors.borderSubtle, CircleShape)
                    .microTapClickable(onClick = onMoreClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "More",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ModePillSwitcher(
    isManualMode: Boolean,
    onModeChange: (Boolean) -> Unit
) {
    val colors = SubStyleTheme.colors

    Row(
        modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(SubStyleDimens.RadiusPill))
            .background(colors.bgSurface)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(SubStyleDimens.RadiusPill))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ModeSegment(
            label = "SRT",
            selected = !isManualMode,
            onClick = { onModeChange(false) }
        )
        ModeSegment(
            label = "Manual",
            selected = isManualMode,
            onClick = { onModeChange(true) }
        )
    }
}

@Composable
private fun ModeSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = SubStyleTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) colors.accentPrimary else Color.Transparent,
        animationSpec = SubStyleMotion.stateTransitionSpec(),
        label = "modeSegmentBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else colors.textSecondary,
        animationSpec = SubStyleMotion.stateTransitionSpec(),
        label = "modeSegmentText"
    )

    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(SubStyleDimens.RadiusPill))
            .background(bg)
            .microTapClickable(showRipple = false, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun SyncStatusPillButton(
    isOnline: Boolean,
    pendingCount: Int,
    isSyncing: Boolean,
    onClick: () -> Unit
) {
    val colors = SubStyleTheme.colors
    val pillColors = resolveSyncPillColors(
        isOnline = isOnline,
        pendingCount = pendingCount,
        isDark = colors.isDark
    )

    val animatedContainer by animateColorAsState(
        targetValue = pillColors.container,
        animationSpec = SubStyleMotion.stateTransitionSpec(),
        label = "syncPillBg"
    )
    val animatedContent by animateColorAsState(
        targetValue = pillColors.content,
        animationSpec = SubStyleMotion.stateTransitionSpec(),
        label = "syncPillText"
    )

    val label = when {
        isSyncing -> "Syncing..."
        pendingCount > 0 && isOnline -> "Sync ($pendingCount)"
        pendingCount > 0 && !isOnline -> "Offline ($pendingCount)"
        isOnline -> "Synced"
        else -> "Offline"
    }

    val icon = when {
        !isOnline -> Icons.Rounded.CloudOff
        pendingCount > 0 -> Icons.Rounded.CloudUpload
        else -> Icons.Rounded.CloudDone
    }

    Row(
        modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(SubStyleDimens.RadiusPill))
            .background(animatedContainer)
            .microTapClickable(enabled = !isSyncing, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSyncing) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = animatedContent
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = animatedContent,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = animatedContent,
            maxLines = 1
        )
    }
}
