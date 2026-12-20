package com.example.calculator.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calculator.CalculatorEngine
import com.example.calculator.CalculatorUiState
import com.example.calculator.PreviewState
import com.example.ui.theme.CalcDisplaySurface
import com.example.ui.theme.CalcErrorText
import com.example.ui.theme.CalcTextPrimary
import com.example.ui.theme.CalcTextSecondary

@Composable
fun CalculatorDisplay(
    state: CalculatorUiState,
    onDisplayAreaTap: () -> Unit,
    onHistoryToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val displayText = remember(state.expression) {
        CalculatorEngine.formatExpressionForDisplay(state.expression)
    }

    // Keep the end of long expressions visible as user types
    LaunchedEffect(displayText) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    val expressionFontSize = remember(state.expression.length) {
        when {
            state.expression.length <= 8 -> 60.sp
            state.expression.length <= 12 -> 48.sp
            state.expression.length <= 17 -> 38.sp
            state.expression.length <= 24 -> 32.sp
            else -> 26.sp
        }
    }

    // Completely silent interaction source so 5-tap trigger has zero visual tell
    val stealthInteraction = remember { MutableInteractionSource() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CalcDisplaySurface,
        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Minimal top row: only history icon, matching a 100% normal calculator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onHistoryToggle,
                    modifier = Modifier.testTag("history_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = stringResource(R.string.cd_history),
                        tint = CalcTextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Expression & live result preview (5 rapid taps toggles hidden strip silently)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("result_display_area")
                    .clickable(
                        interactionSource = stealthInteraction,
                        indication = null,
                        onClick = onDisplayAreaTap
                    ),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.End
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    val shownText = when {
                        state.isErrorState -> state.errorText
                        displayText.isEmpty() -> "0"
                        else -> displayText
                    }
                    val shownColor = when {
                        state.isErrorState -> CalcErrorText
                        displayText.isEmpty() -> CalcTextSecondary.copy(alpha = 0.5f)
                        else -> CalcTextPrimary
                    }

                    Text(
                        text = shownText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = if (state.isErrorState) 48.sp else expressionFontSize,
                            lineHeight = if (state.isErrorState) 56.sp else expressionFontSize * 1.16f,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = (-0.5).sp
                        ),
                        color = shownColor,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.End,
                        modifier = Modifier.testTag("expression_text")
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Live preview slot with fixed minimum height to prevent keypad jitter
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    AnimatedContent(
                        targetState = state.preview,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "preview_transition"
                    ) { preview ->
                        when (preview) {
                            is PreviewState.Value -> {
                                Text(
                                    text = preview.text,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 28.sp,
                                        lineHeight = 34.sp
                                    ),
                                    color = CalcTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.testTag("preview_text")
                                )
                            }
                            is PreviewState.Error -> {
                                Text(
                                    text = preview.message,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 24.sp,
                                        lineHeight = 30.sp
                                    ),
                                    color = CalcErrorText.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.testTag("preview_error_text")
                                )
                            }
                            PreviewState.Hidden -> {
                                Spacer(modifier = Modifier.height(1.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
