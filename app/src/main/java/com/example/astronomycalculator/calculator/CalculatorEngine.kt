package com.example.astronomycalculator.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.*
import kotlin.math.*

/**
 * 高精度计算引擎
 * 使用BigDecimal实现128位精度计算
 */
class CalculatorEngine {
    
    // 计算精度设置
    private val precision = MathContext(128, RoundingMode.HALF_EVEN)
    
    // 支持的函数列表
    private val supportedFunctions = setOf(
        "sin", "cos", "tan", "asin", "acos", "atan", "sinh", "cosh", "tanh",
        "sqrt", "cbrt", "log", "log10", "ln", "exp", "abs", "ceil", "floor",
        "rad", "deg", "pi", "e"
    )
    
    /**
     * 计算表达式
     */
    fun evaluate(expression: String): String {
        try {
            // 预处理表达式
            val processedExpression = preprocessExpression(expression)
            
            // 解析并计算
            val result = evaluateExpression(processedExpression)
            
            // 格式化结果
            return formatResult(result)
        } catch (e: Exception) {
            throw CalculatorException("计算错误: ${e.message}")
        }
    }
    
    /**
     * 预处理表达式
     */
    private fun preprocessExpression(expression: String): String {
        return expression
            .replace("\\s+".toRegex(), "") // 移除空格
            .replace("π", "pi") // 替换π为pi
            .replace("e", "e") // 保持e
            .replace("^", "**") // 替换幂运算符
    }
    
    /**
     * 计算表达式
     */
    private fun evaluateExpression(expression: String): BigDecimal {
        // 使用Dijkstra的双栈算法进行表达式求值
        val values = Stack<BigDecimal>()
        val ops = Stack<Char>()
        
        var i = 0
        while (i < expression.length) {
            val c = expression[i]
            
            when {
                c.isWhitespace() -> {
                    // 跳过空格
                    i++
                }
                c.isDigit() || c == '.' -> {
                    // 解析数字
                    val numStr = parseNumber(expression, i)
                    val num = BigDecimal(numStr, precision)
                    values.push(num)
                    i += numStr.length
                }
                c == '(' -> {
                    // 左括号压栈
                    ops.push(c)
                    i++
                }
                c == ')' -> {
                    // 右括号，计算括号内的表达式
                    while (ops.isNotEmpty() && ops.peek() != '(') {
                        val op = ops.pop()
                        val right = values.pop()
                        val left = values.pop()
                        values.push(applyOperation(left, right, op))
                    }
                    ops.pop() // 弹出左括号
                    i++
                }
                isOperator(c) -> {
                    // 处理运算符优先级
                    while (ops.isNotEmpty() && hasPrecedence(c, ops.peek())) {
                        val op = ops.pop()
                        val right = values.pop()
                        val left = values.pop()
                        values.push(applyOperation(left, right, op))
                    }
                    ops.push(c)
                    i++
                }
                else -> {
                    // 处理函数
                    val func = parseFunction(expression, i)
                    if (supportedFunctions.contains(func)) {
                        val funcValue = evaluateFunction(func)
                        values.push(funcValue)
                        i += func.length
                    } else {
                        throw CalculatorException("不支持的函数: $func")
                    }
                }
            }
        }
        
        // 处理剩余的运算符
        while (ops.isNotEmpty()) {
            val op = ops.pop()
            val right = values.pop()
            val left = values.pop()
            values.push(applyOperation(left, right, op))
        }
        
        if (values.size != 1) {
            throw CalculatorException("表达式格式错误")
        }
        
        return values.pop()
    }
    
    /**
     * 解析数字
     */
    private fun parseNumber(expression: String, startIndex: Int): String {
        var i = startIndex
        var hasDecimal = false
        
        while (i < expression.length) {
            val c = expression[i]
            when {
                c.isDigit() -> {
                    i++
                }
                c == '.' && !hasDecimal -> {
                    hasDecimal = true
                    i++
                }
                else -> {
                    break
                }
            }
        }
        
        return expression.substring(startIndex, i)
    }
    
    /**
     * 解析函数
     */
    private fun parseFunction(expression: String, startIndex: Int): String {
        var i = startIndex
        while (i < expression.length && expression[i].isLetter()) {
            i++
        }
        return expression.substring(startIndex, i)
    }
    
    /**
     * 判断是否为运算符
     */
    private fun isOperator(c: Char): Boolean {
        return c in "+-*/"
    }
    
    /**
     * 判断运算符优先级
     */
    private fun hasPrecedence(op1: Char, op2: Char): Boolean {
        if (op2 == '(') return false
        return (op1 != '*' && op1 != '/') || (op2 != '+' && op2 != '-')
    }
    
    /**
     * 应用运算
     */
    private fun applyOperation(left: BigDecimal, right: BigDecimal, op: Char): BigDecimal {
        return when (op) {
            '+' -> left.add(right, precision)
            '-' -> left.subtract(right, precision)
            '*' -> left.multiply(right, precision)
            '/' -> {
                if (right.compareTo(BigDecimal.ZERO) == 0) {
                    throw CalculatorException("除数不能为零")
                }
                left.divide(right, precision)
            }
            else -> throw CalculatorException("未知运算符: $op")
        }
    }
    
    /**
     * 计算函数值
     */
    private fun evaluateFunction(func: String): BigDecimal {
        return when (func) {
            "pi" -> BigDecimal.PI
            "e" -> BigDecimal.valueOf(E)
            "rad" -> BigDecimal(0) // 角度转弧度，需要在参数处理
            "deg" -> BigDecimal(0) // 弧度转角度，需要在参数处理
            else -> {
                // 需要参数的函数
                throw CalculatorException("函数 $func 需要参数")
            }
        }
    }
    
    /**
     * 格式化结果
     */
    private fun formatResult(result: BigDecimal): String {
        // 移除不必要的尾随零
        val str = result.stripTrailingZeros().toPlainString()
        
        // 如果是小数且没有小数部分，返回整数形式
        return if (str.contains(".") && str.endsWith(".0")) {
            str.substring(0, str.length - 2)
        } else {
            str
        }
    }
    
    /**
     * 高精度三角函数计算
     */
    fun sin(x: BigDecimal): BigDecimal {
        // 将角度转换为弧度
        val radians = if (x.compareTo(BigDecimal(360)) < 0) {
            x.multiply(BigDecimal.PI, precision).divide(BigDecimal(180), precision)
        } else {
            // 处理大角度，使用周期性
            val reduced = x.remainder(BigDecimal(360), precision)
            reduced.multiply(BigDecimal.PI, precision).divide(BigDecimal(180), precision)
        }
        
        // 使用泰勒级数展开计算sin
        return sinTaylorSeries(radians)
    }
    
    fun cos(x: BigDecimal): BigDecimal {
        // 将角度转换为弧度
        val radians = if (x.compareTo(BigDecimal(360)) < 0) {
            x.multiply(BigDecimal.PI, precision).divide(BigDecimal(180), precision)
        } else {
            // 处理大角度，使用周期性
            val reduced = x.remainder(BigDecimal(360), precision)
            reduced.multiply(BigDecimal.PI, precision).divide(BigDecimal(180), precision)
        }
        
        // 使用泰勒级数展开计算cos
        return cosTaylorSeries(radians)
    }
    
    fun tan(x: BigDecimal): BigDecimal {
        val sinVal = sin(x)
        val cosVal = cos(x)
        
        if (cosVal.compareTo(BigDecimal.ZERO) == 0) {
            throw CalculatorException("tan函数在90° + 180°*n处无定义")
        }
        
        return sinVal.divide(cosVal, precision)
    }
    
    /**
     * 泰勒级数展开计算sin
     */
    private fun sinTaylorSeries(x: BigDecimal): BigDecimal {
        var result = BigDecimal.ZERO
        var term = x
        var n = 1
        
        for (i in 0 until 50) { // 50项精度足够
            result = result.add(term, precision)
            
            // 计算下一项
            n += 2
            val sign = if (i % 2 == 0) -1 else 1
            term = term.multiply(x.multiply(x), precision)
                .divide(BigDecimal(n * (n - 1)), precision)
                .multiply(BigDecimal(sign), precision)
            
            // 如果项变得非常小，可以提前终止
            if (term.abs(precision) < BigDecimal("1E-100")) {
                break
            }
        }
        
        return result
    }
    
    /**
     * 泰勒级数展开计算cos
     */
    private fun cosTaylorSeries(x: BigDecimal): BigDecimal {
        var result = BigDecimal.ONE
        var term = BigDecimal.ONE
        var n = 2
        
        for (i in 0 until 50) { // 50项精度足够
            val sign = if (i % 2 == 0) -1 else 1
            term = term.multiply(x.multiply(x), precision)
                .divide(BigDecimal(n * (n - 1)), precision)
                .multiply(BigDecimal(sign), precision)
            
            result = result.add(term, precision)
            n += 2
            
            // 如果项变得非常小，可以提前终止
            if (term.abs(precision) < BigDecimal("1E-100")) {
                break
            }
        }
        
        return result
    }
}

/**
 * 计算异常
 */
class CalculatorException(message: String) : Exception(message)