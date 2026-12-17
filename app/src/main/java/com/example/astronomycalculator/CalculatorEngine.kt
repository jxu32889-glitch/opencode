package com.example.astronomycalculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.*

/**
 * 高精度计算引擎
 * 使用BigDecimal实现128位精度的数学计算
 */
class CalculatorEngine {
    
    // 计算精度设置
    private val precision = MathContext(128, RoundingMode.HALF_EVEN)
    
    /**
     * 计算数学表达式
     * @param expression 数学表达式字符串
     * @return 计算结果字符串
     */
    fun evaluate(expression: String): BigDecimal {
        // 预处理表达式
        val processedExpression = preprocessExpression(expression)
        
        // 使用Shunting-yard算法将中缀表达式转换为后缀表达式
        val postfixExpression = infixToPostfix(processedExpression)
        
        // 计算后缀表达式
        return evaluatePostfix(postfixExpression)
    }
    
    /**
     * 预处理表达式
     * 添加必要的空格，处理特殊符号等
     */
    private fun preprocessExpression(expression: String): String {
        return expression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("^", "**")
            .replace("sqrt", "√")
            .replace("√", "sqrt")
    }
    
    /**
     * 中缀表达式转后缀表达式（Shunting-yard算法）
     */
    private fun infixToPostfix(infix: String): List<String> {
        val output = mutableListOf<String>()
        val operators = Stack<Char>()
        val precedence = mapOf(
            '+' to 1,
            '-' to 1,
            '*' to 2,
            '/' to 2,
            '^' to 3,
            '√' to 4
        )
        
        var i = 0
        while (i < infix.length) {
            val c = infix[i]
            
            when {
                c.isWhitespace() -> {
                    // 跳过空格
                    i++
                }
                c.isDigit() || c == '.' -> {
                    // 处理数字
                    val number = StringBuilder()
                    while (i < infix.length && (infix[i].isDigit() || infix[i] == '.')) {
                        number.append(infix[i])
                        i++
                    }
                    output.add(number.toString())
                }
                c == '(' -> {
                    // 左括号入栈
                    operators.push(c)
                    i++
                }
                c == ')' -> {
                    // 右括号，弹出栈顶元素直到遇到左括号
                    while (operators.isNotEmpty() && operators.peek() != '(') {
                        output.add(operators.pop().toString())
                    }
                    operators.pop() // 弹出左括号
                    i++
                }
                precedence.containsKey(c) -> {
                    // 处理运算符
                    while (operators.isNotEmpty() && 
                           operators.peek() != '(' && 
                           precedence[operators.peek()]!! >= precedence[c]!!) {
                        output.add(operators.pop().toString())
                    }
                    operators.push(c)
                    i++
                }
                else -> {
                    // 处理函数名
                    val functionName = StringBuilder()
                    while (i < infix.length && infix[i].isLetter()) {
                        functionName.append(infix[i])
                        i++
                    }
                    output.add(functionName.toString())
                }
            }
        }
        
        // 弹出栈中所有运算符
        while (operators.isNotEmpty()) {
            output.add(operators.pop().toString())
        }
        
        return output
    }
    
    /**
     * 计算后缀表达式
     */
    private fun evaluatePostfix(postfix: List<String>): BigDecimal {
        val stack = Stack<BigDecimal>()
        
        for (token in postfix) {
            when {
                token.matches(Regex("-?\\d+(\\.\\d+)?")) -> {
                    // 数字
                    stack.push(BigDecimal(token, precision))
                }
                token == "+" || token == "-" || token == "*" || token == "/" || token == "^" -> {
                    // 二元运算符
                    if (stack.size >= 2) {
                        val b = stack.pop()
                        val a = stack.pop()
                        val result = when (token) {
                            "+" -> a.add(b, precision)
                            "-" -> a.subtract(b, precision)
                            "*" -> a.multiply(b, precision)
                            "/" -> a.divide(b, precision, RoundingMode.HALF_EVEN)
                            "^ -> a.pow(b.toInt(), precision)
                            else -> throw IllegalArgumentException("未知的运算符: $token")
                        }
                        stack.push(result)
                    } else {
                        throw IllegalArgumentException("表达式错误: 运算符 $token 缺少操作数")
                    }
                }
                token == "sqrt" -> {
                    // 平方根
                    if (stack.isNotEmpty()) {
                        val a = stack.pop()
                        val result = sqrt(a)
                        stack.push(result)
                    } else {
                        throw IllegalArgumentException("表达式错误: sqrt 缺少操作数")
                    }
                }
                token == "sin" || token == "cos" || token == "tan" -> {
                    // 三角函数
                    if (stack.isNotEmpty()) {
                        val a = stack.pop()
                        val result = when (token) {
                            "sin" -> sin(a)
                            "cos" -> cos(a)
                            "tan" -> tan(a)
                            else -> throw IllegalArgumentException("未知的函数: $token")
                        }
                        stack.push(result)
                    } else {
                        throw IllegalArgumentException("表达式错误: 函数 $token 缺少操作数")
                    }
                }
                token == "log10" || token == "ln" -> {
                    // 对数函数
                    if (stack.isNotEmpty()) {
                        val a = stack.pop()
                        val result = when (token) {
                            "log10" -> log10(a)
                            "ln" -> ln(a)
                            else -> throw IllegalArgumentException("未知的函数: $token")
                        }
                        stack.push(result)
                    } else {
                        throw IllegalArgumentException("表达式错误: 函数 $token 缺少操作数")
                    }
                }
                else -> {
                    throw IllegalArgumentException("未知的 token: $token")
                }
            }
        }
        
        if (stack.size != 1) {
            throw IllegalArgumentException("表达式错误: 栈中剩余 ${stack.size} 个元素")
        }
        
        return stack.pop()
    }
    
    /**
     * 计算平方根（使用牛顿迭代法）
     */
    private fun sqrt(x: BigDecimal): BigDecimal {
        if (x < BigDecimal.ZERO) {
            throw IllegalArgumentException("负数不能计算实数平方根")
        }
        
        if (x == BigDecimal.ZERO) {
            return BigDecimal.ZERO
        }
        
        var guess = x.divide(BigDecimal.TEN, precision)
        var previousGuess: BigDecimal
        
        do {
            previousGuess = guess
            guess = x.divide(guess, precision).add(guess).divide(BigDecimal(2), precision)
        } while (guess.subtract(previousGuess).abs().compareTo(BigDecimal("1E-128")) > 0)
        
        return guess
    }
    
    /**
     * 计算正弦函数（使用泰勒级数）
     */
    private fun sin(x: BigDecimal): BigDecimal {
        // 将角度转换为弧度
        val radians = x.multiply(BigDecimal(Math.PI)).divide(BigDecimal(180), precision)
        
        var result = BigDecimal.ZERO
        var term = radians
        var n = 1
        
        for (i in 0 until 100) { // 100次迭代应该足够
            result = result.add(term, precision)
            n += 2
            val sign = if (i % 2 == 0) -1 else 1
            term = term.multiply(radians.multiply(radians), precision)
                .divide(BigDecimal(n * (n - 1)), precision)
                .multiply(BigDecimal(sign), precision)
        }
        
        return result
    }
    
    /**
     * 计算余弦函数（使用泰勒级数）
     */
    private fun cos(x: BigDecimal): BigDecimal {
        // 将角度转换为弧度
        val radians = x.multiply(BigDecimal(Math.PI)).divide(BigDecimal(180), precision)
        
        var result = BigDecimal.ONE
        var term = BigDecimal.ONE
        var n = 2
        
        for (i in 0 until 100) { // 100次迭代应该足够
            val sign = if (i % 2 == 0) -1 else 1
            term = term.multiply(radians.multiply(radians), precision)
                .divide(BigDecimal(n * (n - 1)), precision)
                .multiply(BigDecimal(sign), precision)
            result = result.add(term, precision)
            n += 2
        }
        
        return result
    }
    
    /**
     * 计算正切函数
     */
    private fun tan(x: BigDecimal): BigDecimal {
        val sinVal = sin(x)
        val cosVal = cos(x)
        
        if (cosVal.compareTo(BigDecimal.ZERO) == 0) {
            throw ArithmeticException("正切函数在 $x 处无定义")
        }
        
        return sinVal.divide(cosVal, precision)
    }
    
    /**
     * 计算常用对数（以10为底）
     */
    private fun log10(x: BigDecimal): BigDecimal {
        if (x <= BigDecimal.ZERO) {
            throw IllegalArgumentException("对数函数的参数必须大于0")
        }
        
        // 使用换底公式: log10(x) = ln(x) / ln(10)
        return ln(x).divide(ln(BigDecimal(10)), precision)
    }
    
    /**
     * 计算自然对数
     */
    private fun ln(x: BigDecimal): BigDecimal {
        if (x <= BigDecimal.ZERO) {
            throw IllegalArgumentException("对数函数的参数必须大于0")
        }
        
        // 使用泰勒级数展开计算自然对数
        // ln(1 + x) = x - x²/2 + x³/3 - x⁴/4 + ... 对于 |x| < 1
        
        // 将x转换为1 + y的形式，其中 |y| < 1
        val y = x.subtract(BigDecimal.ONE).divide(x.add(BigDecimal.ONE), precision)
        
        var result = BigDecimal.ZERO
        var term = y
        var n = 1
        
        for (i in 0 until 200) { // 200次迭代确保精度
            result = result.add(term.divide(BigDecimal(n), precision), precision)
            n += 2
            term = term.multiply(y.multiply(y), precision)
        }
        
        // ln(x) = 2 * ln((1+y)/(1-y)) = 2 * [y + y³/3 + y⁵/5 + ...]
        result = result.multiply(BigDecimal(2), precision)
        
        return result
    }
    
    /**
     * 格式化计算结果
     */
    fun formatResult(result: BigDecimal): String {
        // 移除不必要的尾随零
        val resultStr = result.stripTrailingZeros().toPlainString()
        
        // 如果结果是一个整数，返回整数形式
        if (resultStr.contains(".")) {
            val integerPart = resultStr.split(".")[0]
            val fractionalPart = resultStr.split(".")[1]
            if (fractionalPart.all { it == '0' }) {
                return integerPart
            }
        }
        
        return resultStr
    }
}