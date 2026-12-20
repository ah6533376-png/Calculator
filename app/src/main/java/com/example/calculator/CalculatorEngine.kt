package com.example.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

object CalculatorSymbols {
    const val ADD = '+'
    const val SUB = '−'      // U+2212
    const val MUL = '×'      // U+00D7
    const val DIV = '÷'      // U+00F7
    const val TEAM = '∥'     // U+2225
    const val UNTEAM = '∖'   // U+2216
    const val PERCENT = '%'
    const val OPEN_PAREN = '('
    const val CLOSE_PAREN = ')'
    const val DECIMAL = '.'

    val binaryOperators: Set<Char> = setOf(ADD, SUB, MUL, DIV, TEAM, UNTEAM)
    val nonMinusBinaryOperators: Set<Char> = setOf(ADD, MUL, DIV, TEAM, UNTEAM)

    fun isBinaryOperator(c: Char): Boolean = c in binaryOperators
}

sealed interface EvaluationResult {
    data class Success(val value: BigDecimal, val formatted: String) : EvaluationResult
    data class MathError(val message: String = "Error") : EvaluationResult
    data object Incomplete : EvaluationResult
}

private class CalcMathException(message: String = "Error") : RuntimeException(message)
private class CalcIncompleteException : RuntimeException()

object CalculatorEngine {

    private val WORKING_CONTEXT = MathContext(24, RoundingMode.HALF_UP)
    private val DISPLAY_CONTEXT = MathContext(12, RoundingMode.HALF_UP)
    private val ZERO_EPSILON_FACTOR = BigDecimal("1e-18")
    private val MAX_PLAIN_VALUE = BigDecimal("1e12")
    private val MIN_PLAIN_VALUE = BigDecimal("1e-9")
    private val HUNDRED = BigDecimal("100")

    /**
     * Evaluates an expression string strictly following order of operations:
     * 1. Parentheses ( ... ) & numbers
     * 2. Postfix percent (%)
     * 3. Unary + / −
     * 4. Team (∥) and un-Team (∖), left-associative
     * 5. Multiply (×) and divide (÷), left-associative (including implicit multiplication)
     * 6. Add (+) and subtract (−), left-associative
     */
    fun evaluate(rawExpression: String, autoCloseParens: Boolean = true): EvaluationResult {
        val normalized = normalizeInput(rawExpression)
        if (normalized.isEmpty()) return EvaluationResult.Incomplete

        val prepared = if (autoCloseParens) {
            appendMissingClosingParens(normalized)
        } else {
            normalized
        }

        return try {
            val parser = Parser(prepared)
            val result = parser.parseExpression()
            parser.ensureEnd()
            if (result.precision() > 200) {
                throw CalcMathException("Error")
            }
            EvaluationResult.Success(
                value = result,
                formatted = formatResult(result)
            )
        } catch (_: CalcMathException) {
            EvaluationResult.MathError("Error")
        } catch (_: ArithmeticException) {
            EvaluationResult.MathError("Error")
        } catch (_: NumberFormatException) {
            EvaluationResult.MathError("Error")
        } catch (_: CalcIncompleteException) {
            EvaluationResult.Incomplete
        }
    }

    /**
     * Returns a formatted live preview string, or null if preview shouldn't be shown.
     * Shows "Error" for genuine math errors (e.g., division by zero, a+b=0, a-b=0).
     */
    fun computeLivePreview(rawExpression: String): PreviewState {
        val trimmed = normalizeInput(rawExpression)
        if (trimmed.isEmpty()) return PreviewState.Hidden
        if (!hasEvaluatableStructure(trimmed)) return PreviewState.Hidden

        // Avoid showing error while the user is still mid-typing a trailing operator or '('
        val last = trimmed.last()
        if (last in CalculatorSymbols.binaryOperators || last == CalculatorSymbols.OPEN_PAREN) {
            return PreviewState.Hidden
        }

        return when (val result = evaluate(trimmed, autoCloseParens = true)) {
            is EvaluationResult.Success -> PreviewState.Value(result.formatted)
            is EvaluationResult.MathError -> PreviewState.Error(result.message)
            EvaluationResult.Incomplete -> PreviewState.Hidden
        }
    }

    fun hasEvaluatableStructure(expr: String): Boolean {
        val normalized = normalizeInput(expr)
        if (normalized.isEmpty()) return false
        return normalized.anyIndexed { idx, ch ->
            when (ch) {
                CalculatorSymbols.PERCENT,
                CalculatorSymbols.OPEN_PAREN,
                CalculatorSymbols.CLOSE_PAREN,
                CalculatorSymbols.ADD,
                CalculatorSymbols.MUL,
                CalculatorSymbols.DIV,
                CalculatorSymbols.TEAM,
                CalculatorSymbols.UNTEAM -> true
                CalculatorSymbols.SUB -> {
                    // Leading negative number alone shouldn't trigger redundant preview
                    idx > 0 && normalized[idx - 1].lowercaseChar() != 'e'
                }
                else -> false
            }
        }
    }

    fun formatResult(value: BigDecimal): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"

        val rounded = value.round(DISPLAY_CONTEXT).stripTrailingZeros()
        if (rounded.compareTo(BigDecimal.ZERO) == 0) return "0"

        val abs = rounded.abs()
        return if (abs >= MAX_PLAIN_VALUE || abs < MIN_PLAIN_VALUE) {
            // Use clean scientific notation without unnecessary '+' or trailing zeros
            val sci = rounded.round(MathContext(10, RoundingMode.HALF_UP)).stripTrailingZeros()
            val raw = sci.toString()
            raw.replace("E+", "E")
                .replace("-", CalculatorSymbols.SUB.toString())
        } else {
            rounded.toPlainString()
                .replace("-", CalculatorSymbols.SUB.toString())
        }
    }

    /**
     * Checks whether adding thin display spaces around operators improves readability
     * while preserving raw editing state.
     */
    fun formatExpressionForDisplay(rawExpression: String): String {
        if (rawExpression.isEmpty()) return ""
        val sb = StringBuilder(rawExpression.length + 8)
        for (i in rawExpression.indices) {
            val c = rawExpression[i]
            when (c) {
                CalculatorSymbols.TEAM, CalculatorSymbols.UNTEAM -> {
                    if (sb.isNotEmpty() && sb.last() != ' ' && sb.last() != '(') {
                        sb.append('\u2009')
                    }
                    sb.append(c)
                    val next = rawExpression.getOrNull(i + 1)
                    if (next != null && next != ' ' && next != ')') {
                        sb.append('\u2009')
                    }
                }
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    /**
     * Determines whether tapping `( )` should insert `(` or `)`.
     */
    fun nextSmartParen(currentExpression: String): Char {
        if (currentExpression.isEmpty()) return CalculatorSymbols.OPEN_PAREN
        val openCount = currentExpression.count { it == CalculatorSymbols.OPEN_PAREN }
        val closeCount = currentExpression.count { it == CalculatorSymbols.CLOSE_PAREN }
        val last = currentExpression.last()

        val canClose = openCount > closeCount &&
            (last.isDigit() || last == CalculatorSymbols.CLOSE_PAREN ||
                last == CalculatorSymbols.PERCENT || last == CalculatorSymbols.DECIMAL)
        return if (canClose) CalculatorSymbols.CLOSE_PAREN else CalculatorSymbols.OPEN_PAREN
    }

    private fun normalizeInput(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            when (c) {
                ' ', '\u2009', '\u00A0' -> Unit
                '-' -> sb.append(CalculatorSymbols.SUB)
                '*' -> sb.append(CalculatorSymbols.MUL)
                '/' -> sb.append(CalculatorSymbols.DIV)
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    private fun appendMissingClosingParens(expr: String): String {
        var balance = 0
        for (c in expr) {
            if (c == CalculatorSymbols.OPEN_PAREN) balance++
            else if (c == CalculatorSymbols.CLOSE_PAREN && balance > 0) balance--
        }
        if (balance == 0) return expr
        val last = expr.last()
        val canAutoClose = last.isDigit() || last == CalculatorSymbols.CLOSE_PAREN ||
            last == CalculatorSymbols.PERCENT || last == CalculatorSymbols.DECIMAL
        return if (canAutoClose) expr + ")".repeat(balance) else expr
    }

    private fun isEffectivelyZero(value: BigDecimal, a: BigDecimal, b: BigDecimal): Boolean {
        if (value.compareTo(BigDecimal.ZERO) == 0) return true
        val scaleRef = a.abs().max(b.abs())
        if (scaleRef.compareTo(BigDecimal.ZERO) == 0) return true
        return value.abs().compareTo(scaleRef.multiply(ZERO_EPSILON_FACTOR, WORKING_CONTEXT)) <= 0
    }

    private inline fun String.anyIndexed(predicate: (Int, Char) -> Boolean): Boolean {
        for (i in indices) {
            if (predicate(i, this[i])) return true
        }
        return false
    }

    private class Parser(private val input: String) {
        private var pos = 0

        private fun peek(): Char? = if (pos < input.length) input[pos] else null
        private fun consume(): Char = input[pos++]

        fun ensureEnd() {
            if (pos < input.length) {
                throw CalcIncompleteException()
            }
        }

        // Level 1: Addition and Subtraction
        fun parseExpression(): BigDecimal {
            var left = parseMulDiv()
            while (true) {
                when (peek()) {
                    CalculatorSymbols.ADD -> {
                        consume()
                        val right = parseMulDiv()
                        left = left.add(right, WORKING_CONTEXT)
                    }
                    CalculatorSymbols.SUB -> {
                        consume()
                        val right = parseMulDiv()
                        left = left.subtract(right, WORKING_CONTEXT)
                    }
                    else -> return left
                }
            }
        }

        // Level 2: Multiplication, Division, and implicit multiplication
        private fun parseMulDiv(): BigDecimal {
            var left = parseTeam()
            while (true) {
                when (val next = peek()) {
                    CalculatorSymbols.MUL -> {
                        consume()
                        val right = parseTeam()
                        left = left.multiply(right, WORKING_CONTEXT)
                    }
                    CalculatorSymbols.DIV -> {
                        consume()
                        val right = parseTeam()
                        if (right.compareTo(BigDecimal.ZERO) == 0) {
                            throw CalcMathException("Error")
                        }
                        left = left.divide(right, WORKING_CONTEXT)
                    }
                    CalculatorSymbols.OPEN_PAREN -> {
                        // Implicit multiplication: e.g., 2(3+4) or (2+3)(4+5)
                        val right = parseTeam()
                        left = left.multiply(right, WORKING_CONTEXT)
                    }
                    else -> {
                        if (next != null && (next.isDigit() || next == CalculatorSymbols.DECIMAL)) {
                            // Implicit multiplication after ')' or '%': e.g., (2+3)4
                            val prevChar = if (pos > 0) input[pos - 1] else null
                            if (prevChar == CalculatorSymbols.CLOSE_PAREN || prevChar == CalculatorSymbols.PERCENT) {
                                val right = parseTeam()
                                left = left.multiply(right, WORKING_CONTEXT)
                            } else {
                                return left
                            }
                        } else {
                            return left
                        }
                    }
                }
            }
        }

        // Level 3: Team (∥) and un-Team (∖), left-associative
        // a ∥ b = (a × b) / (a + b)
        // a ∖ b = (a × b) / (a − b)
        private fun parseTeam(): BigDecimal {
            var left = parseUnary()
            while (true) {
                when (peek()) {
                    CalculatorSymbols.TEAM -> {
                        consume()
                        val right = parseUnary()
                        val denom = left.add(right, WORKING_CONTEXT)
                        if (isEffectivelyZero(denom, left, right)) {
                            throw CalcMathException("Error")
                        }
                        val num = left.multiply(right, WORKING_CONTEXT)
                        left = num.divide(denom, WORKING_CONTEXT)
                    }
                    CalculatorSymbols.UNTEAM -> {
                        consume()
                        val right = parseUnary()
                        val denom = left.subtract(right, WORKING_CONTEXT)
                        if (isEffectivelyZero(denom, left, right)) {
                            throw CalcMathException("Error")
                        }
                        val num = left.multiply(right, WORKING_CONTEXT)
                        left = num.divide(denom, WORKING_CONTEXT)
                    }
                    else -> return left
                }
            }
        }

        // Level 4: Unary + / −
        private fun parseUnary(): BigDecimal {
            return when (peek()) {
                CalculatorSymbols.ADD -> {
                    consume()
                    parseUnary()
                }
                CalculatorSymbols.SUB -> {
                    consume()
                    parseUnary().negate()
                }
                else -> parsePostfix()
            }
        }

        // Level 5: Postfix %
        private fun parsePostfix(): BigDecimal {
            var value = parsePrimary()
            while (peek() == CalculatorSymbols.PERCENT) {
                consume()
                value = value.divide(HUNDRED, WORKING_CONTEXT)
            }
            return value
        }

        // Level 6: Number literal or parenthesized sub-expression
        private fun parsePrimary(): BigDecimal {
            val ch = peek() ?: throw CalcIncompleteException()
            return if (ch == CalculatorSymbols.OPEN_PAREN) {
                consume()
                if (peek() == CalculatorSymbols.CLOSE_PAREN) {
                    throw CalcMathException("Error")
                }
                val inner = parseExpression()
                if (peek() != CalculatorSymbols.CLOSE_PAREN) {
                    throw CalcIncompleteException()
                }
                consume()
                inner
            } else if (ch.isDigit() || ch == CalculatorSymbols.DECIMAL) {
                parseNumber()
            } else {
                throw CalcIncompleteException()
            }
        }

        private fun parseNumber(): BigDecimal {
            val start = pos
            var seenDot = false
            var seenDigit = false

            while (pos < input.length) {
                val c = input[pos]
                when {
                    c.isDigit() -> {
                        seenDigit = true
                        pos++
                    }
                    c == CalculatorSymbols.DECIMAL -> {
                        if (seenDot) throw CalcMathException("Error")
                        seenDot = true
                        pos++
                    }
                    else -> break
                }
            }

            if (!seenDigit) throw CalcIncompleteException()

            var rawNum = input.substring(start, pos)

            // Support scientific notation when continuing from a formatted result (e.g., 1.5E12)
            if (pos < input.length && (input[pos] == 'E' || input[pos] == 'e')) {
                val expMarker = pos
                pos++
                val sign = if (pos < input.length &&
                    (input[pos] == CalculatorSymbols.ADD || input[pos] == CalculatorSymbols.SUB)
                ) {
                    val s = if (input[pos] == CalculatorSymbols.SUB) "-" else "+"
                    pos++
                    s
                } else {
                    ""
                }
                val expStart = pos
                while (pos < input.length && input[pos].isDigit()) {
                    pos++
                }
                if (pos == expStart) {
                    // Roll back if E isn't followed by digits
                    pos = expMarker
                } else {
                    rawNum += "E" + sign + input.substring(expStart, pos)
                }
            }

            return BigDecimal(rawNum)
        }
    }
}

sealed interface PreviewState {
    data object Hidden : PreviewState
    data class Value(val text: String) : PreviewState
    data class Error(val message: String) : PreviewState
}
