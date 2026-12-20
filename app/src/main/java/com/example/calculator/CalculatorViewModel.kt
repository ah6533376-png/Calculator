package com.example.calculator

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

data class HistoryEntry(
    val id: Long,
    val expression: String,
    val result: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class CalculatorUiState(
    val expression: String = "",
    val preview: PreviewState = PreviewState.Hidden,
    val isErrorState: Boolean = false,
    val errorText: String = "Error",
    val justEvaluated: Boolean = false,
    val history: List<HistoryEntry> = emptyList(),
    val isHistoryOpen: Boolean = false,
    val isSecretBarVisible: Boolean = false,
    val isFormulaHintVisible: Boolean = false
)

class CalculatorViewModel : ViewModel() {

    private val idGenerator = AtomicLong(1L)
    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    // Tap tracker for 5 rapid taps on the result display area
    private var secretTapCount = 0
    private var lastSecretTapTimeMs = 0L

    companion object {
        const val SECRET_TAP_TARGET = 5
        const val SECRET_TAP_TIMEOUT_MS = 650L
        const val MAX_EXPRESSION_LENGTH = 80
        const val MAX_HISTORY_ENTRIES = 100
    }

    fun onDigitClick(digit: String) {
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.isErrorState) "" else state.expression
            if (base.length >= MAX_EXPRESSION_LENGTH) return@update state

            // Prevent redundant leading zeros inside the current number segment (e.g., 00 -> 0)
            val currentSegment = lastNumberSegment(base)
            val nextExpr = when {
                currentSegment == "0" && digit == "0" -> base
                currentSegment == "0" && digit != "0" -> base.dropLast(1) + digit
                base.endsWith(CalculatorSymbols.CLOSE_PAREN) ||
                    base.endsWith(CalculatorSymbols.PERCENT) -> base + digit
                else -> base + digit
            }
            updateExpression(state, nextExpr, justEvaluated = false)
        }
    }

    fun onDecimalClick() {
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.isErrorState) "" else state.expression
            if (base.length >= MAX_EXPRESSION_LENGTH) return@update state

            val currentSegment = lastNumberSegment(base)
            if (CalculatorSymbols.DECIMAL in currentSegment) return@update state

            val nextExpr = if (
                base.isEmpty() ||
                base.last() in CalculatorSymbols.binaryOperators ||
                base.last() == CalculatorSymbols.OPEN_PAREN
            ) {
                base + "0."
            } else {
                base + "."
            }
            updateExpression(state, nextExpr, justEvaluated = false)
        }
    }

    fun onOperatorClick(operator: Char) {
        if (!CalculatorSymbols.isBinaryOperator(operator)) return

        _uiState.update { state ->
            val base = if (state.isErrorState) "" else state.expression

            // Allow starting with unary minus
            if (base.isEmpty()) {
                return@update if (operator == CalculatorSymbols.SUB) {
                    updateExpression(state, operator.toString(), justEvaluated = false)
                } else {
                    state
                }
            }

            if (base.length >= MAX_EXPRESSION_LENGTH) return@update state

            val last = base.last()

            // After '(', only unary minus is allowed
            if (last == CalculatorSymbols.OPEN_PAREN) {
                return@update if (operator == CalculatorSymbols.SUB) {
                    updateExpression(state, base + operator, justEvaluated = false)
                } else {
                    state
                }
            }

            val nextExpr = when {
                // Allow negative operand after ×, ÷, ∥, ∖ (e.g., 6 ∥ −3)
                operator == CalculatorSymbols.SUB && last in setOf(
                    CalculatorSymbols.MUL,
                    CalculatorSymbols.DIV,
                    CalculatorSymbols.TEAM,
                    CalculatorSymbols.UNTEAM
                ) -> base + operator

                // Replace trailing unary minus after ×, ÷, ∥, ∖ if another operator is chosen
                last == CalculatorSymbols.SUB && base.length >= 2 &&
                    (base[base.length - 2] in setOf(
                        CalculatorSymbols.MUL,
                        CalculatorSymbols.DIV,
                        CalculatorSymbols.TEAM,
                        CalculatorSymbols.UNTEAM
                    ) || base[base.length - 2] == CalculatorSymbols.OPEN_PAREN) -> {
                    if (operator == CalculatorSymbols.SUB) {
                        base
                    } else if (base[base.length - 2] == CalculatorSymbols.OPEN_PAREN) {
                        base
                    } else {
                        base.dropLast(2) + operator
                    }
                }

                // Prevent leaving just a lone leading '-' replaced by a binary operator
                base == CalculatorSymbols.SUB.toString() -> {
                    if (operator == CalculatorSymbols.SUB) base else ""
                }

                // Replace trailing binary operator
                last in CalculatorSymbols.binaryOperators -> base.dropLast(1) + operator

                // Replace dangling decimal point cleanly? Wait: 3. + 2 -> 3+2 or keep 3.0+2
                last == CalculatorSymbols.DECIMAL -> base.dropLast(1) + operator

                else -> base + operator
            }

            updateExpression(state, nextExpr, justEvaluated = false)
        }
    }

    fun onPercentClick() {
        _uiState.update { state ->
            val base = if (state.isErrorState) "" else state.expression
            if (base.isEmpty() || base.length >= MAX_EXPRESSION_LENGTH) return@update state
            val last = base.last()
            if (last.isDigit() || last == CalculatorSymbols.CLOSE_PAREN || last == CalculatorSymbols.PERCENT) {
                updateExpression(state, base + CalculatorSymbols.PERCENT, justEvaluated = false)
            } else {
                state
            }
        }
    }

    fun onParenthesesClick() {
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.isErrorState) "" else state.expression
            if (base.length >= MAX_EXPRESSION_LENGTH) return@update state
            val paren = CalculatorEngine.nextSmartParen(base)
            updateExpression(state, base + paren, justEvaluated = false)
        }
    }

    fun onBackspaceClick() {
        _uiState.update { state ->
            if (state.isErrorState) {
                return@update state.copy(
                    expression = "",
                    preview = PreviewState.Hidden,
                    isErrorState = false,
                    justEvaluated = false
                )
            }
            if (state.expression.isEmpty()) return@update state
            val nextExpr = state.expression.dropLast(1)
            updateExpression(state, nextExpr, justEvaluated = false)
        }
    }

    fun onClearClick() {
        _uiState.update { state ->
            state.copy(
                expression = "",
                preview = PreviewState.Hidden,
                isErrorState = false,
                justEvaluated = false
            )
        }
    }

    fun onEqualsClick() {
        _uiState.update { state ->
            val expr = state.expression
            if (expr.isEmpty()) return@update state
            if (state.isErrorState) return@update state

            when (val result = CalculatorEngine.evaluate(expr, autoCloseParens = true)) {
                is EvaluationResult.Success -> {
                    val shouldRecord = CalculatorEngine.hasEvaluatableStructure(expr)
                    val newHistory = if (shouldRecord) {
                        val entry = HistoryEntry(
                            id = idGenerator.getAndIncrement(),
                            expression = expr,
                            result = result.formatted
                        )
                        (listOf(entry) + state.history).take(MAX_HISTORY_ENTRIES)
                    } else {
                        state.history
                    }
                    state.copy(
                        expression = result.formatted,
                        preview = PreviewState.Hidden,
                        isErrorState = false,
                        justEvaluated = true,
                        history = newHistory
                    )
                }
                is EvaluationResult.MathError -> {
                    state.copy(
                        preview = PreviewState.Hidden,
                        isErrorState = true,
                        errorText = result.message,
                        justEvaluated = false
                    )
                }
                EvaluationResult.Incomplete -> {
                    // Gently ignore incomplete trailing expressions (e.g., "3 + ")
                    state
                }
            }
        }
    }

    fun onDisplayAreaTap(nowMillis: Long = System.currentTimeMillis()) {
        if (nowMillis - lastSecretTapTimeMs <= SECRET_TAP_TIMEOUT_MS) {
            secretTapCount++
        } else {
            secretTapCount = 1
        }
        lastSecretTapTimeMs = nowMillis

        if (secretTapCount >= SECRET_TAP_TARGET) {
            secretTapCount = 0
            lastSecretTapTimeMs = 0L
            _uiState.update { state ->
                val show = !state.isSecretBarVisible
                state.copy(
                    isSecretBarVisible = show,
                    isFormulaHintVisible = if (show) state.isFormulaHintVisible else false
                )
            }
        }
    }

    fun onToggleFormulaHint() {
        _uiState.update { state ->
            state.copy(isFormulaHintVisible = !state.isFormulaHintVisible)
        }
    }

    fun onToggleHistory() {
        _uiState.update { state ->
            state.copy(isHistoryOpen = !state.isHistoryOpen)
        }
    }

    fun onCloseHistory() {
        _uiState.update { state ->
            if (!state.isHistoryOpen) state else state.copy(isHistoryOpen = false)
        }
    }

    fun onHistoryEntryClick(entry: HistoryEntry, useExpression: Boolean = false) {
        _uiState.update { state ->
            val target = if (useExpression) entry.expression else entry.result
            updateExpression(
                state = state.copy(isHistoryOpen = false),
                newExpression = target,
                justEvaluated = !useExpression
            )
        }
    }

    fun onClearHistory() {
        _uiState.update { state ->
            state.copy(history = emptyList())
        }
    }

    private fun updateExpression(
        state: CalculatorUiState,
        newExpression: String,
        justEvaluated: Boolean
    ): CalculatorUiState {
        val preview = if (justEvaluated) {
            PreviewState.Hidden
        } else {
            CalculatorEngine.computeLivePreview(newExpression)
        }
        return state.copy(
            expression = newExpression,
            preview = preview,
            isErrorState = false,
            justEvaluated = justEvaluated
        )
    }

    private fun lastNumberSegment(expr: String): String {
        val idx = expr.indexOfLast {
            it in CalculatorSymbols.binaryOperators ||
                it == CalculatorSymbols.OPEN_PAREN ||
                it == CalculatorSymbols.CLOSE_PAREN ||
                it == CalculatorSymbols.PERCENT
        }
        return if (idx == -1) expr else expr.substring(idx + 1)
    }
}
