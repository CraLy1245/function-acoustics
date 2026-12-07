package com.example.math

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh
import kotlin.math.cosh

enum class FormulaTokenType {
    NUMBER,
    VARIABLE,
    FUNCTION,
    OPERATOR,
    PAREN,
    SEPARATOR,
    WHITESPACE,
    UNKNOWN
}

data class FormulaToken(
    val type: FormulaTokenType,
    val text: String,
    val start: Int,
    val end: Int
)

data class NumericSpan(
    val index: Int,
    val start: Int,
    val end: Int,
    val value: Double,
    val rawText: String
)

sealed interface MathExpr {
    fun eval(x: Double): Double
}

private class ConstExpr(private val v: Double) : MathExpr {
    override fun eval(x: Double): Double = v
}

private object VarXExpr : MathExpr {
    override fun eval(x: Double): Double = x
}

private class UnaryNegExpr(private val inner: MathExpr) : MathExpr {
    override fun eval(x: Double): Double = -inner.eval(x)
}

private class BinaryExpr(
    private val op: Char,
    private val left: MathExpr,
    private val right: MathExpr
) : MathExpr {
    override fun eval(x: Double): Double {
        val a = left.eval(x)
        val b = right.eval(x)
        return when (op) {
            '+' -> a + b
            '-' -> a - b
            '*' -> a * b
            '/' -> if (abs(b) < 1e-9) 0.0 else a / b
            '^' -> a.pow(b)
            else -> 0.0
        }
    }
}

private class FuncExpr(
    private val name: String,
    private val args: List<MathExpr>
) : MathExpr {
    override fun eval(x: Double): Double {
        val a = args.getOrNull(0)?.eval(x) ?: 0.0
        val b = args.getOrNull(1)?.eval(x) ?: 0.0
        return when (name) {
            "sin" -> sin(a)
            "cos" -> cos(a)
            "tan" -> tan(a).coerceIn(-10.0, 10.0)
            "asin" -> asin(a.coerceIn(-1.0, 1.0))
            "acos" -> acos(a.coerceIn(-1.0, 1.0))
            "atan" -> atan(a)
            "sinh" -> sinh(a.coerceIn(-6.0, 6.0))
            "cosh" -> cosh(a.coerceIn(-6.0, 6.0))
            "tanh" -> tanh(a)
            "abs" -> abs(a)
            "sqrt" -> sqrt(max(0.0, a))
            "exp" -> exp(a.coerceIn(-20.0, 20.0))
            "ln" -> ln(max(1e-6, a))
            "log" -> log10(max(1e-6, a))
            "floor" -> floor(a)
            "ceil" -> ceil(a)
            "round" -> round(a)
            "sign" -> sign(a)
            "mod" -> if (abs(b) < 1e-9) 0.0 else ((a % b) + b) % b
            "min" -> min(a, b)
            "max" -> max(a, b)
            "step" -> if (a >= b) 1.0 else -1.0
            "saw" -> {
                val frac = a - floor(a)
                2.0 * frac - 1.0
            }
            "tri" -> {
                val frac = a - floor(a)
                1.0 - 4.0 * abs(frac - 0.5)
            }
            "sqr" -> if (sin(2.0 * PI * a) >= 0.0) 1.0 else -1.0
            "noise" -> smoothValueNoise(a)
            else -> a
        }
    }
}

private fun hash1D(n: Int): Double {
    var k = n * 374761393 + 668265263
    k = (k xor (k ushr 13)) * 1274126177
    k = k xor (k ushr 16)
    return ((k and 0x7fffffff).toDouble() / 0x7fffffff.toDouble()) * 2.0 - 1.0
}

private fun smoothValueNoise(v: Double): Double {
    val i = floor(v).toInt()
    val f = v - i
    val u = f * f * (3.0 - 2.0 * f)
    val a = hash1D(i)
    val b = hash1D(i + 1)
    return a + (b - a) * u
}

data class CompiledFormula(
    val source: String,
    val expr: MathExpr,
    val isValid: Boolean,
    val errorMessage: String? = null
) {
    fun evaluate(x: Double): Float {
        val raw = try {
            expr.eval(x)
        } catch (_: Exception) {
            0.0
        }
        return if (raw.isFinite()) raw.toFloat() else 0f
    }

    fun evaluateWithSculpt(x: Double, sculptOffsets: List<Float>): Float {
        val base = evaluate(x)
        if (sculptOffsets.isEmpty()) return base
        val clampedX = x.coerceIn(0.0, 1.0)
        val scaled = clampedX * (sculptOffsets.size - 1)
        val idx = floor(scaled).toInt().coerceIn(0, sculptOffsets.size - 1)
        val next = (idx + 1).coerceAtMost(sculptOffsets.size - 1)
        val frac = (scaled - idx).toFloat()
        val offset = sculptOffsets[idx] * (1f - frac) + sculptOffsets[next] * frac
        return base + offset
    }

    fun evaluateSlope(x: Double, sculptOffsets: List<Float> = emptyList(), dx: Double = 0.002): Float {
        val x0 = (x - dx).coerceAtLeast(0.0)
        val x1 = (x + dx).coerceAtMost(1.0)
        val span = (x1 - x0).coerceAtLeast(1e-5)
        val y0 = evaluateWithSculpt(x0, sculptOffsets)
        val y1 = evaluateWithSculpt(x1, sculptOffsets)
        val slope = (y1 - y0) / span.toFloat()
        return if (slope.isFinite()) abs(slope) else 0f
    }
}

object MathParser {
    private val knownFunctions = setOf(
        "sin", "cos", "tan", "asin", "acos", "atan",
        "sinh", "cosh", "tanh", "abs", "sqrt", "exp",
        "ln", "log", "floor", "ceil", "round", "sign",
        "mod", "min", "max", "step", "saw", "tri", "sqr", "noise"
    )

    fun tokenizeFormula(input: String): List<FormulaToken> {
        val tokens = mutableListOf<FormulaToken>()
        var i = 0
        while (i < input.length) {
            val c = input[i]
            when {
                c.isWhitespace() -> {
                    val start = i
                    while (i < input.length && input[i].isWhitespace()) i++
                    tokens.add(FormulaToken(FormulaTokenType.WHITESPACE, input.substring(start, i), start, i))
                }
                c.isDigit() || (c == '.' && i + 1 < input.length && input[i + 1].isDigit()) -> {
                    val start = i
                    var hasDot = false
                    while (i < input.length && (input[i].isDigit() || (input[i] == '.' && !hasDot))) {
                        if (input[i] == '.') hasDot = true
                        i++
                    }
                    tokens.add(FormulaToken(FormulaTokenType.NUMBER, input.substring(start, i), start, i))
                }
                c.isLetter() -> {
                    val start = i
                    while (i < input.length && (input[i].isLetterOrDigit() || input[i] == '_')) i++
                    val word = input.substring(start, i)
                    val lower = word.lowercase()
                    val type = when {
                        lower in knownFunctions -> FormulaTokenType.FUNCTION
                        lower == "x" || lower == "t" || lower == "pi" || lower == "e" -> FormulaTokenType.VARIABLE
                        else -> FormulaTokenType.UNKNOWN
                    }
                    tokens.add(FormulaToken(type, word, start, i))
                }
                c == '+' || c == '-' || c == '*' || c == '/' || c == '^' -> {
                    tokens.add(FormulaToken(FormulaTokenType.OPERATOR, c.toString(), i, i + 1))
                    i++
                }
                c == '(' || c == ')' -> {
                    tokens.add(FormulaToken(FormulaTokenType.PAREN, c.toString(), i, i + 1))
                    i++
                }
                c == ',' -> {
                    tokens.add(FormulaToken(FormulaTokenType.SEPARATOR, ",", i, i + 1))
                    i++
                }
                else -> {
                    tokens.add(FormulaToken(FormulaTokenType.UNKNOWN, c.toString(), i, i + 1))
                    i++
                }
            }
        }
        return tokens
    }

    fun extractNumericSpans(formula: String): List<NumericSpan> {
        val tokens = tokenizeFormula(formula)
        val spans = mutableListOf<NumericSpan>()
        var idx = 0
        for (token in tokens) {
            if (token.type == FormulaTokenType.NUMBER) {
                val parsed = token.text.toDoubleOrNull()
                if (parsed != null && parsed.isFinite()) {
                    spans.add(NumericSpan(idx++, token.start, token.end, parsed, token.text))
                }
            }
        }
        return spans
    }

    fun replaceNumericSpan(formula: String, span: NumericSpan, newValue: Double): String {
        if (span.start < 0 || span.end > formula.length || span.start > span.end) return formula
        val formatted = formatNumber(newValue)
        return formula.substring(0, span.start) + formatted + formula.substring(span.end)
    }

    fun formatNumber(value: Double): String {
        val rounded = round(value * 100.0) / 100.0
        val asLong = rounded.toLong()
        return if (abs(rounded - asLong.toDouble()) < 1e-4) {
            asLong.toString()
        } else {
            val s = "%.2f".format(java.util.Locale.US, rounded)
            s.trimEnd('0').trimEnd('.')
        }
    }

    fun compile(formula: String): CompiledFormula {
        val rawTokens = tokenizeFormula(formula).filter { it.type != FormulaTokenType.WHITESPACE }
        if (rawTokens.isEmpty()) {
            return CompiledFormula(formula, ConstExpr(0.0), false, "公式为空")
        }
        return try {
            val parser = RecursiveParser(rawTokens)
            val expr = parser.parseExpression()
            if (!parser.isAtEnd()) {
                CompiledFormula(formula, ConstExpr(0.0), false, "存在未解析符号")
            } else {
                CompiledFormula(formula, expr, true, null)
            }
        } catch (e: Exception) {
            CompiledFormula(formula, ConstExpr(0.0), false, e.message ?: "语法错误")
        }
    }

    private class RecursiveParser(private val tokens: List<FormulaToken>) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size
        private fun peek(): FormulaToken? = tokens.getOrNull(pos)
        private fun advance(): FormulaToken = tokens[pos++]

        fun parseExpression(): MathExpr {
            var left = parseTerm()
            while (true) {
                val t = peek()
                if (t != null && t.type == FormulaTokenType.OPERATOR && (t.text == "+" || t.text == "-")) {
                    advance()
                    val right = parseTerm()
                    left = BinaryExpr(t.text[0], left, right)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): MathExpr {
            var left = parsePower()
            while (true) {
                val t = peek() ?: break
                if (t.type == FormulaTokenType.OPERATOR && (t.text == "*" || t.text == "/")) {
                    advance()
                    val right = parsePower()
                    left = BinaryExpr(t.text[0], left, right)
                } else if (canStartImplicitMultiply(t)) {
                    val right = parsePower()
                    left = BinaryExpr('*', left, right)
                } else {
                    break
                }
            }
            return left
        }

        private fun canStartImplicitMultiply(t: FormulaToken): Boolean {
            return t.type == FormulaTokenType.VARIABLE ||
                t.type == FormulaTokenType.FUNCTION ||
                (t.type == FormulaTokenType.PAREN && t.text == "(")
        }

        private fun parsePower(): MathExpr {
            val base = parseUnary()
            val t = peek()
            return if (t != null && t.type == FormulaTokenType.OPERATOR && t.text == "^") {
                advance()
                val exponent = parsePower() // right associative
                BinaryExpr('^', base, exponent)
            } else {
                base
            }
        }

        private fun parseUnary(): MathExpr {
            val t = peek()
            if (t != null && t.type == FormulaTokenType.OPERATOR && t.text == "-") {
                advance()
                return UnaryNegExpr(parseUnary())
            }
            if (t != null && t.type == FormulaTokenType.OPERATOR && t.text == "+") {
                advance()
                return parseUnary()
            }
            return parsePrimary()
        }

        private fun parsePrimary(): MathExpr {
            val t = peek() ?: throw IllegalArgumentException("公式不完整")
            return when (t.type) {
                FormulaTokenType.NUMBER -> {
                    advance()
                    ConstExpr(t.text.toDouble())
                }
                FormulaTokenType.VARIABLE -> {
                    advance()
                    when (t.text.lowercase()) {
                        "x", "t" -> VarXExpr
                        "pi" -> ConstExpr(PI)
                        "e" -> ConstExpr(kotlin.math.E)
                        else -> ConstExpr(0.0)
                    }
                }
                FormulaTokenType.FUNCTION -> {
                    advance()
                    val fnName = t.text.lowercase()
                    val open = peek()
                    if (open == null || open.text != "(") {
                        throw IllegalArgumentException("函数 $fnName 缺少括号")
                    }
                    advance()
                    val args = mutableListOf<MathExpr>()
                    if (peek()?.text != ")") {
                        args.add(parseExpression())
                        while (peek()?.type == FormulaTokenType.SEPARATOR) {
                            advance()
                            args.add(parseExpression())
                        }
                    }
                    val close = peek()
                    if (close == null || close.text != ")") {
                        throw IllegalArgumentException("缺少右括号")
                    }
                    advance()
                    FuncExpr(fnName, args)
                }
                FormulaTokenType.PAREN -> {
                    if (t.text != "(") throw IllegalArgumentException("多余的右括号")
                    advance()
                    val inner = parseExpression()
                    val close = peek()
                    if (close == null || close.text != ")") {
                        throw IllegalArgumentException("缺少右括号")
                    }
                    advance()
                    inner
                }
                else -> throw IllegalArgumentException("无效符号: ${t.text}")
            }
        }
    }
}
