package com.subtkr.collector.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.subtkr.collector.ui.theme.SubStyleMotion
import com.subtkr.collector.ui.theme.SubStyleTheme
import com.subtkr.collector.ui.theme.burmeseTextStyle
import com.subtkr.collector.ui.theme.microTapClickable
import kotlinx.coroutines.delay

enum class ToastType {
    INFO,
    SUCCESS,
    WARNING,
    ERROR
}

data class ToastMessage(
    val id: Long = System.nanoTime(),
    val text: String,
    val type: ToastType = ToastType.INFO
)

@Composable
fun SubStyleToastHost(
    message: ToastMessage?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SubStyleTheme.colors
    var lastRendered by remember { mutableStateOf<ToastMessage?>(null) }

    if (message != null) {
        lastRendered = message
    }

    LaunchedEffect(message?.id) {
        if (message != null) {
            delay(2_400L)
            onDismiss()
        }
    }

    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 84.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = message != null,
            enter = slideInVertically(
                animationSpec = SubStyleMotion.stateTransitionSpec(),
                initialOffsetY = { it / 2 }
            ) + fadeIn(SubStyleMotion.microTapSpec()),
            exit = slideOutVertically(
                animationSpec = SubStyleMotion.microTapSpec(),
                targetOffsetY = { it / 2 }
            ) + fadeOut(SubStyleMotion.microTapSpec())
        ) {
            val active = lastRendered ?: return@AnimatedVisibility

            // High-contrast expressive toast container matching Deep Teal design language
            val containerColor = if (colors.isDark) Color(0xFF223033) else Color(0xFF142124)
            val contentColor = Color(0xFFF2F7F7)
            val accentColor = when (active.type) {
                ToastType.SUCCESS -> Color(0xFF34D399)
                ToastType.INFO -> Color(0xFF4DB6AC)
                ToastType.WARNING -> Color(0xFFFBBF24)
                ToastType.ERROR -> Color(0xFFF87171)
            }
            val icon = when (active.type) {
                ToastType.SUCCESS -> Icons.Rounded.CheckCircle
                ToastType.INFO -> Icons.Rounded.Info
                ToastType.WARNING -> Icons.Rounded.WarningAmber
                ToastType.ERROR -> Icons.Rounded.ErrorOutline
            }

            Row(
                modifier = Modifier
                    .widthIn(min = 140.dp, max = 340.dp)
                    .shadow(elevation = 10.dp, shape = shape, clip = false)
                    .clip(shape)
                    .background(containerColor)
                    .border(
                        width = 1.dp,
                        color = accentColor.copy(alpha = 0.55f),
                        shape = shape
                    )
                    .microTapClickable(showRipple = false, onClick = onDismiss)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = active.type.name,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = active.text,
                    style = burmeseTextStyle(
                        baseSizeSp = 13f,
                        color = contentColor,
                        fontWeight = FontWeight.Medium,
                        applyDynamicScale = false
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
