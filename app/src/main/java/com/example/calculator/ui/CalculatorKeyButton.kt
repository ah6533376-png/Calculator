package com.example.calculator.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Indication
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CalcAccentPulse
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CalculatorKeyButton(
    containerColor: Color,
    contentColor: Color,
    contentDescriptionText: String,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    longPressTimeoutMs: Long = 500L,
    isAccentKey: Boolean = false,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val rippleIndication: Indication = ripple(bounded = true, color = contentColor.copy(alpha = 0.24f))

    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)

    var isPressed by remember { mutableStateOf(false) }

    // Subtle visual pulse ring fired when a secret 500ms long-press activates
    val pulseProgress = remember { Animatable(0f) }
    val pulseAlpha = remember { Animatable(0f) }

    val cornerRadius: Dp by animateDpAsState(
        targetValue = when {
            isPressed -> 22.dp
            isAccentKey -> 36.dp
            else -> 40.dp
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "key_corner"
    )

    val scale: Float by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "key_scale"
    )

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .testTag(testTagName)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(containerColor)
            .indication(interactionSource, rippleIndication)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = contentDescriptionText
                onClick(label = contentDescriptionText) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnClick()
                    true
                }
                if (currentOnLongClick != null) {
                    onLongClick {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch {
                            pulseProgress.snapTo(0.15f)
                            pulseAlpha.snapTo(0.85f)
                            launch {
                                pulseProgress.animateTo(
                                    targetValue = 1.15f,
                                    animationSpec = tween(durationMillis = 420)
                                )
                            }
                            pulseAlpha.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 420)
                            )
                        }
                        currentOnLongClick?.invoke()
                        true
                    }
                }
            }
            .pointerInput(longPressTimeoutMs) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val press = PressInteraction.Press(down.position)
                    isPressed = true
                    scope.launch { interactionSource.emit(press) }

                    var longPressFired = false
                    val longPressJob = if (currentOnLongClick != null) {
                        scope.launch {
                            delay(longPressTimeoutMs)
                            longPressFired = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            // Trigger smooth radial pulse + soft glow
                            pulseProgress.snapTo(0.12f)
                            pulseAlpha.snapTo(0.9f)
                            launch {
                                pulseProgress.animateTo(
                                    targetValue = 1.1f,
                                    animationSpec = tween(durationMillis = 420)
                                )
                            }
                            launch {
                                pulseAlpha.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 420)
                                )
                            }
                            currentOnLongClick?.invoke()
                        }
                    } else {
                        null
                    }

                    val up = waitForUpOrCancellation()
                    longPressJob?.cancel()
                    isPressed = false

                    if (up != null) {
                        up.consume()
                        scope.launch { interactionSource.emit(PressInteraction.Release(press)) }
                        if (!longPressFired) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnClick()
                        }
                    } else {
                        scope.launch { interactionSource.emit(PressInteraction.Cancel(press)) }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Subtle radial pulse overlay when secret long-press triggers
        if (pulseAlpha.value > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxRadius = (size.minDimension / 2f) * 1.12f
                val currentRadius = maxRadius * pulseProgress.value
                drawCircle(
                    color = CalcAccentPulse.copy(alpha = pulseAlpha.value * 0.28f),
                    radius = currentRadius
                )
                drawCircle(
                    color = CalcAccentPulse.copy(alpha = pulseAlpha.value * 0.72f),
                    radius = currentRadius,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }

        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}
