package com.example.data

/**
 * Lightweight pure-Kotlin JSON parser and string escaping utility.
 * Works identically on Android runtime and pure JVM unit tests with zero extra dependencies.
 */
object MiniJson {

    fun parse(raw: String): Any? = Parser(raw).parse()

    fun quote(s: String): String = buildString(s.length + 2) {
        append('"')
        for (c in s) {
            when (c) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> if (c.code < 0x20) {
                    append("\\u%04x".format(c.code))
                } else {
                    append(c)
                }
            }
        }
        append('"')
    }

    /**
     * Extracts the outermost balanced JSON object `{ ... }` from raw LLM output
     * (handles raw JSON as well as markdown fenced blocks).
     */
    fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        val start = trimmed.indexOf('{')
        if (start < 0) error("模型未返回合法 JSON 对象")
        var depth = 0
        var inString = false
        var escaped = false
        for (idx in start until trimmed.length) {
            val ch = trimmed[idx]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
            } else {
                when (ch) {
                    '"' -> inString = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) {
                            return trimmed.substring(start, idx + 1)
                        }
                    }
                }
            }
        }
        error("模型返回的 JSON 对象不完整")
    }

    private class Parser(private val src: String) {
        private var i = 0

        fun parse(): Any? {
            skipWs()
            return parseValue()
        }

        private fun skipWs() {
            while (i < src.length && src[i].isWhitespace()) i++
        }

        private fun parseValue(): Any? {
            skipWs()
            if (i >= src.length) error("JSON 意外结束")
            return when (src[i]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { expect("true"); true }
                'f' -> { expect("false"); false }
                'n' -> { expect("null"); null }
                else -> parseNumber()
            }
        }

        private fun expect(lit: String) {
            if (!src.startsWith(lit, i)) error("JSON 字面量错误")
            i += lit.length
        }

        private fun parseObject(): Map<String, Any?> {
            i++ // '{'
            skipWs()
            val map = linkedMapOf<String, Any?>()
            if (i < src.length && src[i] == '}') {
                i++
                return map
            }
            while (i < src.length) {
                skipWs()
                val key = parseString()
                skipWs()
                if (i >= src.length || src[i] != ':') error("JSON 缺少冒号")
                i++
                val value = parseValue()
                map[key] = value
                skipWs()
                if (i < src.length && src[i] == ',') {
                    i++
                } else if (i < src.length && src[i] == '}') {
                    i++
                    return map
                } else {
                    error("JSON 对象格式错误")
                }
            }
            error("JSON 对象未闭合")
        }

        private fun parseArray(): List<Any?> {
            i++ // '['
            skipWs()
            val list = mutableListOf<Any?>()
            if (i < src.length && src[i] == ']') {
                i++
                return list
            }
            while (i < src.length) {
                list.add(parseValue())
                skipWs()
                if (i < src.length && src[i] == ',') {
                    i++
                } else if (i < src.length && src[i] == ']') {
                    i++
                    return list
                } else {
                    error("JSON 数组格式错误")
                }
            }
            error("JSON 数组未闭合")
        }

        private fun parseString(): String {
            if (src[i] != '"') error("JSON 缺少引号")
            i++
            val sb = StringBuilder()
            while (i < src.length) {
                val c = src[i++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (i >= src.length) error("JSON 转义不完整")
                        when (val esc = src[i++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'u' -> {
                                val hex = src.substring(i, (i + 4).coerceAtMost(src.length))
                                sb.append(hex.toInt(16).toChar())
                                i += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            error("JSON 字符串未闭合")
        }

        private fun parseNumber(): Number {
            val start = i
            if (i < src.length && src[i] == '-') i++
            while (i < src.length && (src[i].isDigit() || src[i] == '.' || src[i] == 'e' || src[i] == 'E' || src[i] == '+' || src[i] == '-')) {
                if ((src[i] == '+' || src[i] == '-') && i > start && src[i - 1] != 'e' && src[i - 1] != 'E') break
                i++
            }
            val token = src.substring(start, i)
            return if ('.' in token || 'e' in token || 'E' in token) {
                token.toDouble()
            } else {
                token.toLongOrNull() ?: token.toDouble()
            }
        }
    }
}
