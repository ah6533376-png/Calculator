package com.example

import com.example.calculator.CalculatorEngine
import com.example.calculator.CalculatorSymbols
import com.example.calculator.CalculatorViewModel
import com.example.calculator.EvaluationResult
import com.example.calculator.PreviewState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {

    private fun evalFormatted(expr: String): String {
        val result = CalculatorEngine.evaluate(expr)
        assertTrue("Expected Success for '$expr', got $result", result is EvaluationResult.Success)
        return (result as EvaluationResult.Success).formatted
    }

    private fun assertMathError(expr: String) {
        val result = CalculatorEngine.evaluate(expr)
        assertTrue("Expected MathError for '$expr', got $result", result is EvaluationResult.MathError)
    }

    @Test
    fun standardOrderOfOperations() {
        assertEquals("14", evalFormatted("2+3×4"))
        assertEquals("20", evalFormatted("(2+3)×4"))
        assertEquals("5", evalFormatted("10−3−2"))
        assertEquals("25", evalFormatted("20÷4×5"))
        assertEquals("−7", evalFormatted("−3−4"))
        assertEquals("12", evalFormatted("−3×−4"))
    }

    @Test
    fun percentAndImplicitMultiplication() {
        assertEquals("0.5", evalFormatted("50%"))
        assertEquals("20", evalFormatted("200×10%"))
        assertEquals("100.5", evalFormatted("100+50%"))
        assertEquals("14", evalFormatted("2(3+4)"))
        assertEquals("45", evalFormatted("(2+3)(4+5)"))
        assertEquals("20", evalFormatted("(2+3)4"))
    }

    @Test
    fun floatingPointNeatness() {
        assertEquals("0.3", evalFormatted("0.1+0.2"))
        assertEquals("1", evalFormatted("(1÷3)×3"))
        assertEquals("0.6", evalFormatted("0.1+0.2+0.3"))
        assertEquals("0", evalFormatted("−0"))
    }

    @Test
    fun teamOperationAndChaining() {
        assertEquals("1.2", evalFormatted("3∥2"))
        assertEquals("2", evalFormatted("6∥3"))
        assertEquals("1", evalFormatted("6∥3∥2"))
        assertEquals("2", evalFormatted("4∥4"))
        assertEquals("0.2", evalFormatted("0.3∥0.6"))
        assertEquals("−6", evalFormatted("3∥−2"))
        assertMathError("3∥−3")
        assertMathError("0∥0")
    }

    @Test
    fun unTeamOperation() {
        assertEquals("6", evalFormatted("3∖2"))
        assertEquals("3", evalFormatted("6∖2"))
        assertEquals("−6", evalFormatted("2∖3"))
        assertEquals("6", evalFormatted("12∖4"))
        assertMathError("2∖2")
        assertMathError("0∖0")
    }

    @Test
    fun teamAndUnTeamWithPrecedence() {
        assertEquals("3", evalFormatted("1+6∥3"))
        assertEquals("4", evalFormatted("2×6∥3"))
        assertEquals("8", evalFormatted("(6∥3)+(3∖2)"))
        assertEquals("2.4", evalFormatted("2×(3∥2)"))
        assertMathError("1÷0")
    }

    @Test
    fun livePreviewBehavior() {
        assertEquals(PreviewState.Hidden, CalculatorEngine.computeLivePreview("42"))
        assertEquals(PreviewState.Hidden, CalculatorEngine.computeLivePreview("3∥"))
        assertEquals(PreviewState.Value("1.2"), CalculatorEngine.computeLivePreview("3∥2"))
        assertEquals(PreviewState.Value("6"), CalculatorEngine.computeLivePreview("3∖2"))
        assertEquals(PreviewState.Error("Error"), CalculatorEngine.computeLivePreview("3∥−3"))
        assertEquals(PreviewState.Error("Error"), CalculatorEngine.computeLivePreview("5∖5"))
    }

    @Test
    fun secretFiveTapToggleAndTimeout() {
        val vm = CalculatorViewModel()
        assertFalse(vm.uiState.value.isSecretBarVisible)

        // 4 rapid taps should NOT reveal the strip
        repeat(4) { i -> vm.onDisplayAreaTap(nowMillis = 1000L + i * 200L) }
        assertFalse(vm.uiState.value.isSecretBarVisible)

        // 5th rapid tap reveals the strip
        vm.onDisplayAreaTap(nowMillis = 1800L)
        assertTrue(vm.uiState.value.isSecretBarVisible)

        // Formula hint toggles cleanly
        vm.onToggleFormulaHint()
        assertTrue(vm.uiState.value.isFormulaHintVisible)

        // Pause resets counter
        vm.onDisplayAreaTap(nowMillis = 5000L)
        assertTrue(vm.uiState.value.isSecretBarVisible)

        // 5 rapid taps hide it again and reset formula hint
        repeat(4) { i -> vm.onDisplayAreaTap(nowMillis = 5200L + i * 150L) }
        assertFalse(vm.uiState.value.isSecretBarVisible)
        assertFalse(vm.uiState.value.isFormulaHintVisible)
    }

    @Test
    fun historyRecordsTeamAndUnTeam() {
        val vm = CalculatorViewModel()
        vm.onDigitClick("3")
        vm.onOperatorClick(CalculatorSymbols.TEAM)
        vm.onDigitClick("2")
        vm.onEqualsClick()

        assertEquals("1.2", vm.uiState.value.expression)
        assertEquals(1, vm.uiState.value.history.size)
        assertEquals("3∥2", vm.uiState.value.history.first().expression)
        assertEquals("1.2", vm.uiState.value.history.first().result)

        vm.onDigitClick("3")
        vm.onOperatorClick(CalculatorSymbols.UNTEAM)
        vm.onDigitClick("2")
        vm.onEqualsClick()

        assertEquals("6", vm.uiState.value.expression)
        assertEquals(2, vm.uiState.value.history.size)
        assertEquals("3∖2", vm.uiState.value.history.first().expression)
        assertEquals("6", vm.uiState.value.history.first().result)
    }

    @Test
    fun operatorReplacementAndNegativeOperand() {
        val vm = CalculatorViewModel()
        vm.onDigitClick("6")
        vm.onOperatorClick(CalculatorSymbols.MUL)
        vm.onOperatorClick(CalculatorSymbols.TEAM)
        assertEquals("6∥", vm.uiState.value.expression)

        vm.onOperatorClick(CalculatorSymbols.SUB)
        assertEquals("6∥−", vm.uiState.value.expression)

        vm.onDigitClick("6")
        assertEquals(PreviewState.Error("Error"), vm.uiState.value.preview)
    }
}
