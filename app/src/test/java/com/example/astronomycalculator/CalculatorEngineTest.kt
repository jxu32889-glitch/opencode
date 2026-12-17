package com.example.astronomycalculator

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * 计算器引擎测试
 */
class CalculatorEngineTest {
    
    private val calculator = CalculatorEngine()
    
    @Test
    fun testBasicAddition() {
        val result = calculator.evaluate("2 + 3")
        assertEquals(BigDecimal("5"), result)
    }
    
    @Test
    fun testBasicSubtraction() {
        val result = calculator.evaluate("10 - 4")
        assertEquals(BigDecimal("6"), result)
    }
    
    @Test
    fun testBasicMultiplication() {
        val result = calculator.evaluate("6 * 7")
        assertEquals(BigDecimal("42"), result)
    }
    
    @Test
    fun testBasicDivision() {
        val result = calculator.evaluate("15 / 3")
        assertEquals(BigDecimal("5"), result)
    }
    
    @Test
    fun testPower() {
        val result = calculator.evaluate("2 ^ 3")
        assertEquals(BigDecimal("8"), result)
    }
    
    @Test
    fun testSquareRoot() {
        val result = calculator.evaluate("sqrt(16)")
        assertEquals(BigDecimal("4"), result)
    }
    
    @Test
    fun testLogarithm() {
        val result = calculator.evaluate("log10(100)")
        assertEquals(BigDecimal("2"), result)
    }
    
    @Test
    fun testNaturalLogarithm() {
        val result = calculator.evaluate("ln(1)")
        assertEquals(BigDecimal("0"), result)
    }
    
    @Test
    fun testTrigonometricFunctions() {
        val sinResult = calculator.evaluate("sin(0)")
        assertEquals(BigDecimal("0"), sinResult)
        
        val cosResult = calculator.evaluate("cos(0)")
        assertEquals(BigDecimal("1"), cosResult)
        
        val tanResult = calculator.evaluate("tan(0)")
        assertEquals(BigDecimal("0"), tanResult)
    }
    
    @Test
    fun testComplexExpression() {
        val result = calculator.evaluate("2 + 3 * 4")
        assertEquals(BigDecimal("14"), result)
    }
    
    @Test
    fun testParentheses() {
        val result = calculator.evaluate("(2 + 3) * 4")
        assertEquals(BigDecimal("20"), result)
    }
    
    @Test
    fun testDecimalNumbers() {
        val result = calculator.evaluate("3.14 + 2.86")
        assertEquals(BigDecimal("6.00"), result)
    }
    
    @Test
    fun testHighPrecision() {
        val result = calculator.evaluate("1.0 / 3.0")
        val expected = BigDecimal("0.3333333333333333333333333333333333333333333333333333333333333333")
        assertEquals(expected, result.setScale(40, RoundingMode.HALF_EVEN))
    }
    
    @Test
    fun testErrorHandling() {
        // 测试除以零
        try {
            calculator.evaluate("1 / 0")
            // 如果没有抛出异常，测试失败
            assert(false) { "应该抛出除以零异常" }
        } catch (e: ArithmeticException) {
            // 期望的行为
        }
        
        // 测试无效表达式
        try {
            calculator.evaluate("2 +")
            assert(false) { "应该抛出表达式异常" }
        } catch (e: Exception) {
            // 期望的行为
        }
    }
}