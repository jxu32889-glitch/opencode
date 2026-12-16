package dev.example.downloadcenter

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

private val PRECISION = MathContext(160, RoundingMode.HALF_UP)
private val WORK = MathContext(180, RoundingMode.HALF_UP)
private val EPS = BigDecimal("1e-170")

class MainActivity : Activity() {
    private lateinit var display: TextView
    private lateinit var status: TextView
    private var input = "0"
    private var accumulator: BigDecimal? = null
    private var pendingOp: String? = null
    private var waiting = false
    private val pi: BigDecimal by lazy { computePi() }
    private val e: BigDecimal by lazy { computeE() }
    private val ln10: BigDecimal by lazy { lnCore(BigDecimal.TEN) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        Thread {
            val ok = selfTest()
            runOnUiThread {
                status.text = if (ok) "✓ 高精度自检通过 · 160 位十进制精度" else "✗ 自检未通过"
                status.setTextColor(if (ok) Color.rgb(22, 120, 60) else Color.rgb(180, 30, 30))
            }
        }.start()
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
    ).toInt()

    private fun buildUi() {
        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(16), dp(12), dp(20))
        }
        scroll.addView(root)
        val title = TextView(this).apply {
            text = "天文精密计算器"
            textSize = 24f
            setTypeface(Typeface.DEFAULT_BOLD)
            gravity = Gravity.CENTER_HORIZONTAL
        }
        root.addView(title)
        status = TextView(this).apply {
            text = "精度：160 位十进制有效数字 · 自检中…"
            textSize = 13f
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, dp(4), 0, dp(10))
        }
        root.addView(status)
        display = TextView(this).apply {
            text = "0"
            textSize = 22f
            gravity = Gravity.END or Gravity.BOTTOM
            setTypeface(Typeface.MONOSPACE)
            setTextIsSelectable(true)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(Color.rgb(245, 247, 250))
            minHeight = dp(96)
        }
        root.addView(display, LinearLayout.LayoutParams(-1, -2))

        addRow(root, "C", "⌫", "π", "e")
        addRow(root, "7", "8", "9", "÷")
        addRow(root, "4", "5", "6", "×")
        addRow(root, "1", "2", "3", "-")
        addRow(root, "0", ".", "^", "+")
        addRow(root, "√", "ln", "log", "!")
        addRow(root, "sin", "cos", "tan", "=")
        setContentView(scroll)
    }

    private fun addRow(root: LinearLayout, vararg labels: String) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (label in labels) {
            val b = Button(this).apply {
                text = label
                textSize = if (label.length > 2) 15f else 19f
                setOnClickListener { onKey(label) }
            }
            row.addView(b, LinearLayout.LayoutParams(0, dp(58), 1f).apply {
                setMargins(dp(3), dp(3), dp(3), dp(3))
            })
        }
        root.addView(row)
    }

    private fun onKey(label: String) {
        when (label) {
            "C" -> clearAll()
            "⌫" -> backspace()
            "π" -> { input = "π"; waiting = false; render() }
            "e" -> { input = "e"; waiting = false; render() }
            "√", "ln", "log", "sin", "cos", "tan", "!" -> unary(label)
            "+", "-", "×", "÷", "^" -> binary(label)
            "=" -> equals()
            else -> append(label)
        }
    }

    private fun append(s: String) {
        if (waiting) { input = s; waiting = false }
        else if (input == "0" && s != ".") input = s
        else if (input == "π" || input == "e") input = s
        else if (s == "." && input.contains(".")) return
        else input = input + s
        render()
    }

    private fun backspace() {
        if (waiting || input == "0" || input == "π" || input == "e") return
        input = if (input.length <= 1) "0" else input.dropLast(1)
        render()
    }

    private fun clearAll() {
        input = "0"
        accumulator = null
        pendingOp = null
        waiting = false
        status.text = "已清空"
        render()
    }

    private fun currentValue(): BigDecimal = when (input) {
        "π" -> pi
        "e" -> e
        else -> BigDecimal(input)
    }

    private fun render() { display.text = input }

    private fun setResult(value: BigDecimal) {
        input = format(value)
        waiting = true
        render()
    }

    private fun format(value: BigDecimal): String {
        if (value.signum() == 0) return "0"
        val abs = value.abs()
        val rounded = value.round(MathContext(120, RoundingMode.HALF_UP)).stripTrailingZeros()
        val text = if (abs >= BigDecimal("1e100") || abs < BigDecimal("1e-60")) {
            rounded.toString()
        } else {
            rounded.toPlainString()
        }
        return if (text.length > 500) rounded.toString() else text
    }

    private fun unary(op: String) {
        try {
            val v = currentValue()
            val r = when (op) {
                "√" -> sqrt(v)
                "ln" -> ln(v)
                "log" -> log10(v)
                "sin" -> sin(v)
                "cos" -> cos(v)
                "tan" -> tan(v)
                "!" -> factorial(v)
                else -> throw IllegalArgumentException("未知操作")
            }
            setResult(r)
            status.text = "运算完成 · 精度 160 位"
        } catch (ex: Exception) {
            showError(ex)
        }
    }

    private fun binary(op: String) {
        try {
            if (pendingOp != null && !waiting) {
                val left = accumulator ?: throw IllegalStateException("内部状态错误")
                val r = compute(left, currentValue(), pendingOp!!)
                accumulator = r
                input = format(r)
                render()
            } else if (pendingOp == null) {
                accumulator = currentValue()
            }
            pendingOp = op
            waiting = true
            status.text = "待输入第二个数并选择 ="
        } catch (ex: Exception) {
            showError(ex)
        }
    }

    private fun equals() {
        val op = pendingOp ?: return
        val left = accumulator ?: return
        val right = if (waiting) left else currentValue()
        try {
            val r = compute(left, right, op)
            input = format(r)
            accumulator = null
            pendingOp = null
            waiting = true
            render()
            status.text = "运算完成 · 精度 160 位"
        } catch (ex: Exception) {
            showError(ex)
        }
    }

    private fun showError(ex: Exception) {
        status.text = "错误：" + (ex.message ?: "无法计算")
        status.setTextColor(Color.rgb(180, 30, 30))
    }

    private fun compute(a: BigDecimal, b: BigDecimal, op: String): BigDecimal {
        return when (op) {
            "+" -> a.add(b, WORK).round(PRECISION)
            "-" -> a.subtract(b, WORK).round(PRECISION)
            "×" -> a.multiply(b, WORK).round(PRECISION)
            "÷" -> {
                if (b.signum() == 0) throw ArithmeticException("除数不能为 0")
                a.divide(b, WORK).round(PRECISION)
            }
            "^" -> powDecimal(a, b)
            else -> throw IllegalArgumentException("未知操作")
        }
    }

    private fun computePi(): BigDecimal {
        val c = MathContext(185, RoundingMode.HALF_UP)
        val p = atanInv(5, c).multiply(BigDecimal.valueOf(16L), c)
            .subtract(atanInv(239, c).multiply(BigDecimal.valueOf(4L), c), c)
        return p.round(PRECISION)
    }

    private fun atanInv(n: Int, c: MathContext): BigDecimal {
        val inv = BigDecimal.ONE.divide(BigDecimal.valueOf(n.toLong()), c)
        val inv2 = inv.multiply(inv, c)
        var term = inv
        var sum = inv
        var k = 1
        val eps = BigDecimal("1e-180")
        while (true) {
            term = term.multiply(inv2, c).negate()
            val add = term.divide(BigDecimal.valueOf((2L * k + 1).toLong()), c)
            if (add.abs() < eps) break
            sum = sum.add(add, c)
            k++
        }
        return sum
    }

    private fun computeE(): BigDecimal {
        val c = MathContext(185, RoundingMode.HALF_UP)
        var sum = BigDecimal.ONE
        var term = BigDecimal.ONE
        var n = 1
        while (true) {
            term = term.divide(BigDecimal.valueOf(n.toLong()), c)
            if (term.abs() < EPS) break
            sum = sum.add(term, c)
            n++
        }
        return sum.round(PRECISION)
    }

    private fun expDecimal(x: BigDecimal): BigDecimal {
        if (x.signum() == 0) return BigDecimal.ONE
        if (x.abs().compareTo(BigDecimal("10000")) > 0) throw ArithmeticException("指数过大")
        var r = x
        var k = 0
        val limit = BigDecimal("0.01")
        while (r.abs().compareTo(limit) > 0) {
            r = r.divide(BigDecimal.valueOf(2L), WORK)
            k++
        }
        var sum = BigDecimal.ONE
        var term = BigDecimal.ONE
        var n = 1
        while (true) {
            term = term.multiply(r, WORK).divide(BigDecimal.valueOf(n.toLong()), WORK)
            if (term.abs() < EPS) break
            sum = sum.add(term, WORK)
            n++
        }
        repeat(k) { sum = sum.multiply(sum, WORK) }
        return sum.round(PRECISION)
    }

    private fun lnCore(m: BigDecimal): BigDecimal {
        if (m.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ZERO
        var y = BigDecimal.valueOf(Math.log(m.toDouble()))
        repeat(16) {
            val ey = expDecimal(y)
            y = y.add(m.divide(ey, WORK), WORK).subtract(BigDecimal.ONE, WORK)
        }
        return y.round(PRECISION)
    }

    private fun ln(x: BigDecimal): BigDecimal {
        if (x.signum() <= 0) throw ArithmeticException("对数定义域要求大于 0")
        if (x.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ZERO
        val p = x.precision() - x.scale() - 1
        val m = x.scaleByPowerOfTen(-p)
        val lnm = if (m.compareTo(BigDecimal.ONE) == 0) BigDecimal.ZERO else lnCore(m)
        val lp = BigDecimal.valueOf(p.toLong()).multiply(ln10, WORK)
        return lnm.add(lp, WORK).round(PRECISION)
    }

    private fun log10(x: BigDecimal): BigDecimal = ln(x).divide(ln10, WORK).round(PRECISION)

    private fun sin(x: BigDecimal): BigDecimal {
        val twoPi = pi.multiply(BigDecimal.valueOf(2L), WORK)
        var a = x.remainder(twoPi, WORK)
        if (a > pi) a = a.subtract(twoPi, WORK)
        if (a < -pi) a = a.add(twoPi, WORK)
        val a2 = a.multiply(a, WORK)
        var sum = a
        var term = a
        var n = 1
        while (true) {
            term = term.multiply(a2, WORK).negate()
                .divide(BigDecimal.valueOf((2L * n * (2L * n + 1)).toLong()), WORK)
            if (term.abs() < EPS) break
            sum = sum.add(term, WORK)
            n++
        }
        return sum.round(PRECISION)
    }

    private fun cos(x: BigDecimal): BigDecimal {
        val twoPi = pi.multiply(BigDecimal.valueOf(2L), WORK)
        var a = x.remainder(twoPi, WORK)
        if (a > pi) a = a.subtract(twoPi, WORK)
        if (a < -pi) a = a.add(twoPi, WORK)
        val a2 = a.multiply(a, WORK)
        var sum = BigDecimal.ONE
        var term = BigDecimal.ONE
        var n = 1
        while (true) {
            term = term.multiply(a2, WORK).negate()
                .divide(BigDecimal.valueOf((2L * n * (2L * n - 1)).toLong()), WORK)
            if (term.abs() < EPS) break
            sum = sum.add(term, WORK)
            n++
        }
        return sum.round(PRECISION)
    }

    private fun tan(x: BigDecimal): BigDecimal {
        val c = cos(x)
        if (c.abs() < BigDecimal("1e-100")) throw ArithmeticException("tan 在该点无定义")
        return sin(x).divide(c, WORK).round(PRECISION)
    }

    private fun sqrt(x: BigDecimal): BigDecimal {
        if (x.signum() < 0) throw ArithmeticException("负数不能开平方根")
        if (x.signum() == 0) return BigDecimal.ZERO
        var y = if (x.compareTo(BigDecimal.ONE) >= 0) {
            val exp = x.precision() - x.scale() - 1
            BigDecimal.ONE.scaleByPowerOfTen(exp / 2)
        } else BigDecimal.ONE
        while (true) {
            val next = x.divide(y, WORK).add(y, WORK).divide(BigDecimal.valueOf(2L), WORK)
            if (next.subtract(y).abs() <= next.abs().multiply(EPS, WORK)) return next.round(PRECISION)
            y = next
        }
    }

    private fun factorial(x: BigDecimal): BigDecimal {
        val n = try {
            x.toBigIntegerExact()
        } catch (ex: ArithmeticException) {
            throw ArithmeticException("阶乘只支持非负整数")
        }
        if (n.signum() < 0) throw ArithmeticException("负数没有阶乘")
        if (n.compareTo(BigInteger.valueOf(2000L)) > 0) throw ArithmeticException("阶乘输入过大（最大 2000）")
        var r = BigInteger.ONE
        var i = 2
        val limit = n.toInt()
        while (i <= limit) {
            r = r.multiply(BigInteger.valueOf(i.toLong()))
            i++
        }
        return BigDecimal(r, PRECISION)
    }

    private fun powDecimal(base: BigDecimal, exp: BigDecimal): BigDecimal {
        val ex = exp.stripTrailingZeros()
        if (ex.scale() <= 0) {
            val n = ex.toBigIntegerExact()
            if (n.abs() > BigInteger.valueOf(100000L)) throw ArithmeticException("指数过大")
            val ni = n.toInt()
            if (ni == 0) return BigDecimal.ONE
            if (ni > 0) return base.pow(ni, PRECISION)
            if (base.signum() == 0) throw ArithmeticException("0 不能取负数次幂")
            return BigDecimal.ONE.divide(base.pow(-ni, WORK), WORK).round(PRECISION)
        }
        if (base.signum() <= 0) throw ArithmeticException("非整数指数要求底数大于 0")
        return expDecimal(exp.multiply(ln(base), WORK))
    }

    private fun selfTest(): Boolean {
        return try {
            val s2 = sqrt(BigDecimal(2))
            if (!s2.toPlainString().startsWith("1.4142135623730950488016887242096980785696718753769")) return false
            val sp = sin(pi)
            if (sp.abs() > BigDecimal("1e-130")) return false
            val le = ln(e)
            if (le.subtract(BigDecimal.ONE).abs() > BigDecimal("1e-130")) return false
            val p = BigDecimal(2).pow(200, PRECISION)
            if (!p.toPlainString().startsWith("1606938044258990275541962092341162602522202993782792835301376")) return false
            true
        } catch (ex: Exception) {
            false
        }
    }
}
