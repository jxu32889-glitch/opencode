package com.example.astronomycalculator

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.astronomycalculator.databinding.ActivityMainBinding
import java.math.BigDecimal
import java.math.RoundingMode

class MainActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityMainBinding
    private var currentExpression = ""
    private var currentResult = BigDecimal.ZERO
    private var calculatorMode = CalculatorMode.BASIC
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        initViews()
        setupCalculator()
    }
    
    private fun initViews() {
        // 设置标题
        title = "天文学计算器"
        
        // 初始化按钮点击事件
        binding.btnClear.setOnClickListener { clearCalculator() }
        binding.btnEquals.setOnClickListener { calculateResult() }
        binding.btnBackspace.setOnClickListener { backspace() }
        
        // 数字按钮
        binding.btn0.setOnClickListener { appendNumber("0") }
        binding.btn1.setOnClickListener { appendNumber("1") }
        binding.btn2.setOnClickListener { appendNumber("2") }
        binding.btn3.setOnClickListener { appendNumber("3") }
        binding.btn4.setOnClickListener { appendNumber("4") }
        binding.btn5.setOnClickListener { appendNumber("5") }
        binding.btn6.setOnClickListener { appendNumber("6") }
        binding.btn7.setOnClickListener { appendNumber("7") }
        binding.btn8.setOnClickListener { appendNumber("8") }
        binding.btn9.setOnClickListener { appendNumber("9") }
        binding.btnDecimal.setOnClickListener { appendNumber(".") }
        
        // 运算符按钮
        binding.btnAdd.setOnClickListener { appendOperator("+") }
        binding.btnSubtract.setOnClickListener { appendOperator("-") }
        binding.btnMultiply.setOnClickListener { appendOperator("*") }
        binding.btnDivide.setOnClickListener { appendOperator("/") }
        binding.btnPower.setOnClickListener { appendOperator("^") }
        
        // 科学计算按钮
        binding.btnSqrt.setOnClickListener { appendFunction("sqrt(") }
        binding.btnLog.setOnClickListener { appendFunction("log10(") }
        binding.btnLn.setOnClickListener { appendFunction("ln(") }
        binding.btnTrigFunctions.setOnClickListener { showTrigFunctions() }
        
        // 天文学计算按钮
        binding.btnRaDec.setOnClickListener { showRaDecCalculator() }
        binding.btnJd.setOnClickListener { showJulianDayCalculator() }
        binding.btnAu.setOnClickListener { showAUConverter() }
        binding.btnLy.setOnClickListener { showLightYearConverter() }
        
        // 模式切换按钮
        binding.btnBasicMode.setOnClickListener { switchToBasicMode() }
        binding.btnScientificMode.setOnClickListener { switchToScientificMode() }
        binding.btnAstronomyMode.setOnClickListener { switchToAstronomyMode() }
    }
    
    private fun setupCalculator() {
        // 初始化计算器状态
        clearCalculator()
        switchToBasicMode()
    }
    
    private fun clearCalculator() {
        currentExpression = ""
        currentResult = BigDecimal.ZERO
        binding.tvExpression.text = ""
        binding.tvResult.text = "0"
    }
    
    private fun appendNumber(number: String) {
        val currentText = binding.tvExpression.text.toString()
        val newText = if (currentText == "0" && number != ".") number else currentText + number
        binding.tvExpression.text = newText
        currentExpression = newText
    }
    
    private fun appendOperator(operator: String) {
        val currentText = binding.tvExpression.text.toString()
        if (currentText.isNotEmpty() && currentText.last() !in "+-*/^".toSet()) {
            binding.tvExpression.text = currentText + operator
            currentExpression = currentText + operator
        }
    }
    
    private fun appendFunction(function: String) {
        val currentText = binding.tvExpression.text.toString()
        binding.tvExpression.text = currentText + function
        currentExpression = currentText + function
    }
    
    private fun backspace() {
        val currentText = binding.tvExpression.text.toString()
        if (currentText.isNotEmpty()) {
            val newText = currentText.dropLast(1)
            binding.tvExpression.text = newText.ifEmpty { "0" }
            currentExpression = newText.ifEmpty { "" }
        }
    }
    
    private fun calculateResult() {
        val expression = binding.tvExpression.text.toString()
        if (expression.isNotEmpty()) {
            try {
                val result = calculateExpression(expression)
                binding.tvResult.text = result.toString()
                currentResult = result
                
                // 保存到历史记录
                saveToHistory(expression, result.toString())
            } catch (e: Exception) {
                binding.tvResult.text = "错误"
            }
        }
    }
    
    private fun calculateExpression(expression: String): BigDecimal {
        // 使用高精度计算引擎
        val calculator = CalculatorEngine()
        return calculator.evaluate(expression)
    }
    
    private fun saveToHistory(expression: String, result: String) {
        // 保存计算历史
        val historyItem = HistoryItem(
            expression = expression,
            result = result,
            timestamp = System.currentTimeMillis(),
            type = calculatorMode
        )
        
        // 这里可以实现历史记录保存逻辑
        // HistoryManager.save(historyItem)
    }
    
    private fun switchToBasicMode() {
        calculatorMode = CalculatorMode.BASIC
        binding.btnBasicMode.isSelected = true
        binding.btnScientificMode.isSelected = false
        binding.btnAstronomyMode.isSelected = false
        
        // 更新UI显示基础计算按钮
        updateUIForBasicMode()
    }
    
    private fun switchToScientificMode() {
        calculatorMode = CalculatorMode.SCIENTIFIC
        binding.btnBasicMode.isSelected = false
        binding.btnScientificMode.isSelected = true
        binding.btnAstronomyMode.isSelected = false
        
        // 更新UI显示科学计算按钮
        updateUIForScientificMode()
    }
    
    private fun switchToAstronomyMode() {
        calculatorMode = CalculatorMode.ASTRONOMY
        binding.btnBasicMode.isSelected = false
        binding.btnScientificMode.isSelected = false
        binding.btnAstronomyMode.isSelected = true
        
        // 更新UI显示天文学计算按钮
        updateUIForAstronomyMode()
    }
    
    private fun updateUIForBasicMode() {
        // 显示基础计算按钮，隐藏高级按钮
        binding.btnScientificLayout.visibility = android.view.View.GONE
        binding.btnAstronomyLayout.visibility = android.view.View.GONE
    }
    
    private fun updateUIForScientificMode() {
        // 显示科学计算按钮
        binding.btnScientificLayout.visibility = android.view.View.VISIBLE
        binding.btnAstronomyLayout.visibility = android.view.View.GONE
    }
    
    private fun updateUIForAstronomyMode() {
        // 显示天文学计算按钮
        binding.btnScientificLayout.visibility = android.view.View.GONE
        binding.btnAstronomyLayout.visibility = android.view.View.VISIBLE
    }
    
    private fun showTrigFunctions() {
        // 显示三角函数选择对话框
        binding.tvExpression.text = binding.tvExpression.text.toString() + "sin("
        currentExpression = binding.tvExpression.text.toString()
    }
    
    private fun showRaDecCalculator() {
        // 显示赤经/赤纬计算器
        binding.tvExpression.text = "赤经/赤纬计算"
        binding.tvResult.text = "功能开发中..."
    }
    
    private fun showJulianDayCalculator() {
        // 显示儒略日计算器
        binding.tvExpression.text = "儒略日计算"
        binding.tvResult.text = "功能开发中..."
    }
    
    private fun showAUConverter() {
        // 显示天文单位转换器
        binding.tvExpression.text = "天文单位转换"
        binding.tvResult.text = "功能开发中..."
    }
    
    private fun showLightYearConverter() {
        // 显示光年转换器
        binding.tvExpression.text = "光年转换"
        binding.tvResult.text = "功能开发中..."
    }
    
    // 计算器模式枚举
    enum class CalculatorMode {
        BASIC, SCIENTIFIC, ASTRONOMY
    }
    
    // 历史记录数据类
    data class HistoryItem(
        val expression: String,
        val result: String,
        val timestamp: Long,
        val type: CalculatorMode
    )
}