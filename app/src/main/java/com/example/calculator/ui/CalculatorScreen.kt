package com.example.calculator.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.calculator.CalculatorSymbols
import com.example.calculator.CalculatorUiState
import com.example.calculator.CalculatorViewModel
import com.example.ui.theme.CalcBackground
import com.example.ui.theme.CalcClearContent
import com.example.ui.theme.CalcClearSurface
import com.example.ui.theme.CalcDigitContent
import com.example.ui.theme.CalcDigitSurface
import com.example.ui.theme.CalcEqualsContent
import com.example.ui.theme.CalcEqualsSurface
import com.example.ui.theme.CalcOperatorContent
import com.example.ui.theme.CalcOperatorSurface
import com.example.ui.theme.CalcUtilityContent
import com.example.ui.theme.CalcUtilitySurface

@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    CalculatorContent(
        state = state,
        onDigit = viewModel::onDigitClick,
        onDecimal = viewModel::onDecimalClick,
        onOperator = viewModel::onOperatorClick,
        onPercent = viewModel::onPercentClick,
        onParentheses = viewModel::onParenthesesClick,
        onBackspace = viewModel::onBackspaceClick,
        onClear = viewModel::onClearClick,
        onEquals = viewModel::onEqualsClick,
        onDisplayTap = viewModel::onDisplayAreaTap,
        onToggleFormulaHint = viewModel::onToggleFormulaHint,
        onToggleHistory = viewModel::onToggleHistory,
        onCloseHistory = viewModel::onCloseHistory,
        onHistoryEntryClick = viewModel::onHistoryEntryClick,
        onClearHistory = viewModel::onClearHistory
    )
}

@Composable
private fun CalculatorContent(
    state: CalculatorUiState,
    onDigit: (String) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (Char) -> Unit,
    onPercent: () -> Unit,
    onParentheses: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEquals: () -> Unit,
    onDisplayTap: () -> Unit,
    onToggleFormulaHint: () -> Unit,
    onToggleHistory: () -> Unit,
    onCloseHistory: () -> Unit,
    onHistoryEntryClick: (com.example.calculator.HistoryEntry, Boolean) -> Unit,
    onClearHistory: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CalcBackground)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        val isWideLayout = maxWidth >= 700.dp && maxHeight < 900.dp

        if (isWideLayout) {
            // Adaptive landscape / tablet split layout
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    CalculatorDisplay(
                        state = state,
                        onDisplayAreaTap = onDisplayTap,
                        onHistoryToggle = onToggleHistory
                    )
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.isHistoryOpen,
                        enter = slideInVertically { -it / 2 } + fadeIn(),
                        exit = slideOutVertically { -it / 2 } + fadeOut()
                    ) {
                        HistoryPanel(
                            history = state.history,
                            onEntryClick = onHistoryEntryClick,
                            onClearHistory = onClearHistory,
                            onClose = onCloseHistory
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    SecretOperatorStrip(
                        visible = state.isSecretBarVisible,
                        showFormulas = state.isFormulaHintVisible,
                        onTeamClick = { onOperator(CalculatorSymbols.TEAM) },
                        onUnTeamClick = { onOperator(CalculatorSymbols.UNTEAM) },
                        onToggleFormulas = onToggleFormulaHint
                    )
                    CalculatorKeypad(
                        onDigit = onDigit,
                        onDecimal = onDecimal,
                        onOperator = onOperator,
                        onPercent = onPercent,
                        onParentheses = onParentheses,
                        onBackspace = onBackspace,
                        onClear = onClear,
                        onEquals = onEquals,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        } else {
            // Mobile-first portrait layout (centered cleanly on large portrait screens)
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                ) {
                    // Display shelf + slide-over history panel
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.36f)
                    ) {
                        CalculatorDisplay(
                            state = state,
                            onDisplayAreaTap = onDisplayTap,
                            onHistoryToggle = onToggleHistory
                        )

                        androidx.compose.animation.AnimatedVisibility(
                            visible = state.isHistoryOpen,
                            enter = slideInVertically { -it } + fadeIn(),
                            exit = slideOutVertically { -it } + fadeOut()
                        ) {
                            HistoryPanel(
                                history = state.history,
                                onEntryClick = onHistoryEntryClick,
                                onClearHistory = onClearHistory,
                                onClose = onCloseHistory
                            )
                        }
                    }

                    // Smoothly revealed secret operator strip (0dp when hidden)
                    SecretOperatorStrip(
                        visible = state.isSecretBarVisible,
                        showFormulas = state.isFormulaHintVisible,
                        onTeamClick = { onOperator(CalculatorSymbols.TEAM) },
                        onUnTeamClick = { onOperator(CalculatorSymbols.UNTEAM) },
                        onToggleFormulas = onToggleFormulaHint
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Standard 5x4 Material 3 Calculator Keypad
                    CalculatorKeypad(
                        onDigit = onDigit,
                        onDecimal = onDecimal,
                        onOperator = onOperator,
                        onPercent = onPercent,
                        onParentheses = onParentheses,
                        onBackspace = onBackspace,
                        onClear = onClear,
                        onEquals = onEquals,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.64f)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CalculatorKeypad(
    onDigit: (String) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (Char) -> Unit,
    onPercent: () -> Unit,
    onParentheses: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEquals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = 10.dp

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        // Row 1: C, ( ), %, ÷ (long-press ÷ inserts ∖ un-Team)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            TextKey(
                label = "C",
                containerColor = CalcClearSurface,
                contentColor = CalcClearContent,
                contentDescription = stringResource(R.string.cd_clear),
                testTag = "key_clear",
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                onClick = onClear,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            TextKey(
                label = "( )",
                containerColor = CalcUtilitySurface,
                contentColor = CalcUtilityContent,
                contentDescription = stringResource(R.string.cd_parentheses),
                testTag = "key_parens",
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                onClick = onParentheses,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            TextKey(
                label = "%",
                containerColor = CalcUtilitySurface,
                contentColor = CalcUtilityContent,
                contentDescription = stringResource(R.string.cd_percent),
                testTag = "key_percent",
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                onClick = onPercent,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            TextKey(
                label = "÷",
                containerColor = CalcOperatorSurface,
                contentColor = CalcOperatorContent,
                contentDescription = stringResource(R.string.cd_divide),
                testTag = "key_divide",
                fontSize = 34.sp,
                fontWeight = FontWeight.Normal,
                onClick = { onOperator(CalculatorSymbols.DIV) },
                onLongClick = { onOperator(CalculatorSymbols.UNTEAM) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // Row 2: 7, 8, 9, × (long-press × inserts ∥ Team)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            DigitKey("7", onDigit, Modifier.weight(1f).fillMaxHeight())
            DigitKey("8", onDigit, Modifier.weight(1f).fillMaxHeight())
            DigitKey("9", onDigit, Modifier.weight(1f).fillMaxHeight())
            TextKey(
                label = "×",
                containerColor = CalcOperatorSurface,
                contentColor = CalcOperatorContent,
                contentDescription = stringResource(R.string.cd_multiply),
                testTag = "key_multiply",
                fontSize = 34.sp,
                fontWeight = FontWeight.Normal,
                onClick = { onOperator(CalculatorSymbols.MUL) },
                onLongClick = { onOperator(CalculatorSymbols.TEAM) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // Row 3: 4, 5, 6, −
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            DigitKey("4", onDigit, Modifier.weight(1f).fillMaxHeight())
            DigitKey("5", onDigit, Modifier.weight(1f).fillMaxHeight())
            DigitKey("6", onDigit, Modifier.weight(1f).fillMaxHeight())
            TextKey(
                label = "−",
                containerColor = CalcOperatorSurface,
                contentColor = CalcOperatorContent,
                contentDescription = stringResource(R.string.cd_subtract),
                testTag = "key_subtract",
                fontSize = 34.sp,
                fontWeight = FontWeight.Normal,
                onClick = { onOperator(CalculatorSymbols.SUB) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // Row 4: 1, 2, 3, +
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            DigitKey("1", onDigit, Modifier.weight(1f).fillMaxHeight())
            DigitKey("2", onDigit, Modifier.weight(1f).fillMaxHeight())
            DigitKey("3", onDigit, Modifier.weight(1f).fillMaxHeight())
            TextKey(
                label = "+",
                containerColor = CalcOperatorSurface,
                contentColor = CalcOperatorContent,
                contentDescription = stringResource(R.string.cd_add),
                testTag = "key_add",
                fontSize = 34.sp,
                fontWeight = FontWeight.Normal,
                onClick = { onOperator(CalculatorSymbols.ADD) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // Row 5: 0, ., ⌫, =
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            DigitKey("0", onDigit, Modifier.weight(1f).fillMaxHeight())
            TextKey(
                label = ".",
                containerColor = CalcDigitSurface,
                contentColor = CalcDigitContent,
                contentDescription = stringResource(R.string.cd_decimal),
                testTag = "key_decimal",
                fontSize = 32.sp,
                fontWeight = FontWeight.Medium,
                onClick = onDecimal,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            CalculatorKeyButton(
                containerColor = CalcDigitSurface,
                contentColor = CalcDigitContent,
                contentDescriptionText = stringResource(R.string.cd_backspace),
                testTagName = "key_backspace",
                onClick = onBackspace,
                onLongClick = onClear,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = null,
                    tint = CalcDigitContent,
                    modifier = Modifier.size(26.dp)
                )
            }
            TextKey(
                label = "=",
                containerColor = CalcEqualsSurface,
                contentColor = CalcEqualsContent,
                contentDescription = stringResource(R.string.cd_equals),
                testTag = "key_equals",
                fontSize = 36.sp,
                fontWeight = FontWeight.Medium,
                isAccentKey = true,
                onClick = onEquals,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun DigitKey(
    digit: String,
    onDigit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    TextKey(
        label = digit,
        containerColor = CalcDigitSurface,
        contentColor = CalcDigitContent,
        contentDescription = digit,
        testTag = "key_digit_$digit",
        fontSize = 30.sp,
        fontWeight = FontWeight.Normal,
        onClick = { onDigit(digit) },
        modifier = modifier
    )
}

@Composable
private fun TextKey(
    label: String,
    containerColor: Color,
    contentColor: Color,
    contentDescription: String,
    testTag: String,
    fontSize: TextUnit,
    fontWeight: FontWeight,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    isAccentKey: Boolean = false
) {
    CalculatorKeyButton(
        containerColor = containerColor,
        contentColor = contentColor,
        contentDescriptionText = contentDescription,
        testTagName = testTag,
        onClick = onClick,
        onLongClick = onLongClick,
        isAccentKey = isAccentKey,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.displayMedium.copy(
                fontSize = fontSize,
                lineHeight = fontSize * 1.1f,
                fontWeight = fontWeight
            ),
            color = contentColor,
            maxLines = 1
        )
    }
}
