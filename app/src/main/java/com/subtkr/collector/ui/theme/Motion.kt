package com.subtkr.collector.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

object SubStyleMotion {
    const val MICRO_TAP_MS = 140
    const val STATE_TRANSITION_MS = 240
    const val OVERLAY_MOTION_MS = 280
    const val PRESS_SCALE = 0.97f

    val MicroTapEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val StateTransitionEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1.0f)
    val OverlayMotionEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)

    fun <T> microTapSpec() = tween<T>(
        durationMillis = MICRO_TAP_MS,
        easing = MicroTapEasing
    )

    fun <T> stateTransitionSpec() = tween<T>(
        durationMillis = STATE_TRANSITION_MS,
        easing = StateTransitionEasing
    )

    fun <T> overlayMotionSpec() = tween<T>(
        durationMillis = OVERLAY_MOTION_MS,
        easing = OverlayMotionEasing
    )
}

object SubStyleDimens {
    val RadiusCard = 22.dp
    val RadiusInput = 16.dp
    val RadiusButton = 18.dp
    val RadiusPill = 999.dp

    val ScreenHorizontalPadding = 16.dp
    val InnerGap = 12.dp
    val CompactGap = 8.dp
}

/**
 * Tactile 140ms press-scale 0.97 clickable modifier for buttons, nudges, and pills.
 */
fun Modifier.microTapClickable(
    enabled: Boolean = true,
    showRipple: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) SubStyleMotion.PRESS_SCALE else 1f,
        animationSpec = SubStyleMotion.microTapSpec(),
        label = "microTapScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = if (showRipple) LocalIndication.current else null,
            enabled = enabled,
            onClick = onClick
        )
}

@Composable
fun rememberPressScale(interactionSource: MutableInteractionSource): Float {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) SubStyleMotion.PRESS_SCALE else 1f,
        animationSpec = SubStyleMotion.microTapSpec(),
        label = "pressScale"
    )
    return scale
}
