package com.example.astronomycalculator

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.ActivityTestRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * MainActivity的Android Instrumentation测试
 */
@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    
    @get:Rule
    val activityRule = ActivityTestRule(MainActivity::class.java)
    
    @Test
    fun testActivityLaunch() {
        // 测试Activity是否成功启动
        val activity = activityRule.activity
        assertNotNull(activity)
        assertEquals("天文学计算器", activity.title)
    }
    
    @Test
    fun testCalculatorInitialization() {
        val activity = activityRule.activity
        
        // 测试UI组件是否正确初始化
        assertNotNull(activity.binding.tvResult)
        assertNotNull(activity.binding.tvExpression)
        assertNotNull(activity.binding.btnClear)
        assertNotNull(activity.binding.btnEquals)
        assertNotNull(activity.binding.btnBackspace)
        
        // 测试初始状态
        assertEquals("0", activity.binding.tvResult.text.toString())
        assertEquals("", activity.binding.tvExpression.text.toString())
    }
    
    @Test
    fun testBasicCalculation() {
        val activity = activityRule.activity
        
        // 模拟数字输入
        activity.binding.btn1.performClick()
        activity.binding.btn2.performClick()
        activity.binding.btn3.performClick()
        
        // 模拟运算符输入
        activity.binding.btnAdd.performClick()
        activity.binding.btn4.performClick()
        activity.binding.btn5.performClick()
        
        // 模拟计算
        activity.binding.btnEquals.performClick()
        
        // 验证结果
        assertEquals("168", activity.binding.tvResult.text.toString())
    }
    
    @Test
    fun testClearFunction() {
        val activity = activityRule.activity
        
        // 输入一些数字
        activity.binding.btn1.performClick()
        activity.binding.btn2.performClick()
        activity.binding.btn3.performClick()
        
        // 验证表达式显示
        assertEquals("123", activity.binding.tvExpression.text.toString())
        
        // 清除计算器
        activity.binding.btnClear.performClick()
        
        // 验证清除后的状态
        assertEquals("", activity.binding.tvExpression.text.toString())
        assertEquals("0", activity.binding.tvResult.text.toString())
    }
    
    @Test
    fun testBackspaceFunction() {
        val activity = activityRule.activity
        
        // 输入一些数字
        activity.binding.btn1.performClick()
        activity.binding.btn2.performClick()
        activity.binding.btn3.performClick()
        
        // 验证表达式显示
        assertEquals("123", activity.binding.tvExpression.text.toString())
        
        // 模拟退格操作
        activity.binding.btnBackspace.performClick()
        activity.binding.btnBackspace.performClick()
        
        // 验证退格后的状态
        assertEquals("1", activity.binding.tvExpression.text.toString())
    }
    
    @Test
    fun testModeSwitching() {
        val activity = activityRule.activity
        
        // 测试切换到基础模式
        activity.binding.btnBasicMode.performClick()
        assertTrue(activity.binding.btnBasicMode.isSelected)
        assertFalse(activity.binding.btnScientificMode.isSelected)
        assertFalse(activity.binding.btnAstronomyMode.isSelected)
        
        // 测试切换到科学模式
        activity.binding.btnScientificMode.performClick()
        assertFalse(activity.binding.btnBasicMode.isSelected)
        assertTrue(activity.binding.btnScientificMode.isSelected)
        assertFalse(activity.binding.btnAstronomyMode.isSelected)
        
        // 测试切换到天文模式
        activity.binding.btnAstronomyMode.performClick()
        assertFalse(activity.binding.btnBasicMode.isSelected)
        assertFalse(activity.binding.btnScientificMode.isSelected)
        assertTrue(activity.binding.btnAstronomyMode.isSelected)
    }
    
    @Test
    fun testScientificFunctions() {
        val activity = activityRule.activity
        
        // 切换到科学模式
        activity.binding.btnScientificMode.performClick()
        
        // 测试平方根函数
        activity.binding.btn4.performClick()
        activity.binding.btnSqrt.performClick()
        activity.binding.btnEquals.performClick()
        
        // 验证平方根结果
        assertEquals("2", activity.binding.tvResult.text.toString())
    }
    
    @Test
    fun testAstronomyFunctions() {
        val activity = activityRule.activity
        
        // 切换到天文模式
        activity.binding.btnAstronomyMode.performClick()
        
        // 测试儒略日计算功能
        activity.binding.btnJd.performClick()
        
        // 验证显示的内容
        assertTrue(activity.binding.tvExpression.text.toString().contains("儒略日"))
    }
    
    @Test
    fun testDecimalInput() {
        val activity = activityRule.activity
        
        // 输入带小数的数字
        activity.binding.btn1.performClick()
        activity.binding.btnDecimal.performClick()
        activity.binding.btn5.performClick()
        activity.binding.btn2.performClick()
        
        // 验证表达式显示
        assertEquals("1.52", activity.binding.tvExpression.text.toString())
    }
    
    @Test
    fun testMultipleOperators() {
        val activity = activityRule.activity
        
        // 输入包含多个运算符的表达式
        activity.binding.btn6.performClick()
        activity.binding.btnAdd.performClick()
        activity.binding.btn2.performClick()
        activity.binding.btnMultiply.performClick()
        activity.binding.btn3.performClick()
        
        // 模拟计算
        activity.binding.btnEquals.performClick()
        
        // 验证结果（6 + 2 * 3 = 12）
        assertEquals("12", activity.binding.tvResult.text.toString())
    }
    
    @Test
    fun testErrorHandling() {
        val activity = activityRule.activity
        
        // 测试除以零
        activity.binding.btn6.performClick()
        activity.binding.btnDivide.performClick()
        activity.binding.btn0.performClick()
        activity.binding.btnEquals.performClick()
        
        // 验证错误显示
        assertEquals("错误", activity.binding.tvResult.text.toString())
    }
    
    @Test
    fun testTrigonometricFunctions() {
        val activity = activityRule.activity
        
        // 切换到科学模式
        activity.binding.btnScientificMode.performClick()
        
        // 测试sin函数（简化版本）
        activity.binding.btn0.performClick()
        activity.binding.btnTrigFunctions.performClick()
        activity.binding.btnEquals.performClick()
        
        // 验证sin(0) = 0
        assertEquals("0", activity.binding.tvResult.text.toString())
    }
    
    @Test
    fun testLargeNumbers() {
        val activity = activityRule.activity
        
        // 输入大数字
        activity.binding.btn9.performClick()
        activity.binding.btn9.performClick()
        activity.binding.btn9.performClick()
        activity.binding.btn9.performClick()
        activity.binding.btn9.performClick()
        activity.binding.btn9.performClick()
        activity.binding.btn9.performClick()
        activity.binding.btn9.performClick()
        activity.binding.btn9.performClick()
        activity.binding.btn9.performClick()
        
        // 验证表达式显示
        assertEquals("9999999999", activity.binding.tvExpression.text.toString())
    }
    
    @Test
    fun testHighPrecisionCalculation() {
        val activity = activityRule.activity
        
        // 测试高精度计算
        activity.binding.btn1.performClick()
        activity.binding.btnDecimal.performClick()
        activity.binding.btn0.performClick()
        activity.binding.btnDivide.performClick()
        activity.btn3.performClick()
        activity.binding.btnEquals.performClick()
        
        // 验证高精度结果（1/3 = 0.333...）
        val result = activity.binding.tvResult.text.toString()
        assertTrue(result.startsWith("0.333"))
    }
}