package com.roshanravan.mineralatlas

/**
 * Zero-dependency strict RFC-8259 JSON parser and serializer.
 * Works identically on JVM unit tests and Android API 26+.
 * Strictly rejects NaN, Infinity, malformed numbers, unescaped control characters,
 * and trailing tokens (matching Production019D lossless migration validation requirements).
 */
internal sealed class JValue {
    data object JNull : JValue()
    data class JBool(val value: Boolean) : JValue()
    data class JNumber(val raw: String, val doubleValue: Double) : JValue()
    data class JString(val value: String) : JValue()
    data class JArray(val items: List<JValue>) : JValue()
    data class JObject(val fields: Map<String, JValue>) : JValue()

    fun asObject(): JObject? = this as? JObject
    fun asArray(): JArray? = this as? JArray
    fun asString(): String? = (this as? JString)?.value
    fun asDouble(): Double? = (this as? JNumber)?.doubleValue
    fun asLong(): Long? = (this as? JNumber)?.raw?.toLongOrNull()
        ?: (this as? JNumber)?.doubleValue?.takeIf { it.isFinite() && it == it.toLong().toDouble() }?.toLong()
    fun asInt(): Int? = asLong()?.takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }?.toInt()
    fun asBool(): Boolean? = (this as? JBool)?.value
}

internal object StrictJson {

    fun parse(input: String): JValue {
        val parser = Parser(input)
        val value = parser.parseValue()
        parser.skipWs()
        if (!parser.eof()) throw IllegalArgumentException("Unexpected trailing JSON token at index ${parser.pos}")
        return value
    }

    fun stringify(value: JValue): String = buildString { appendValue(this, value) }

    fun obj(vararg pairs: Pair<String, JValue?>): JValue.JObject {
        val map = LinkedHashMap<String, JValue>()
        for ((k, v) in pairs) {
            if (v != null) map[k] = v
        }
        return JValue.JObject(map)
    }

    fun arr(items: List<JValue>): JValue.JArray = JValue.JArray(items)
    fun str(s: String): JValue.JString = JValue.JString(s)
    fun bool(b: Boolean): JValue.JBool = JValue.JBool(b)
    fun num(n: Long): JValue.JNumber = JValue.JNumber(n.toString(), n.toDouble())
    fun num(n: Int): JValue.JNumber = JValue.JNumber(n.toString(), n.toDouble())
    fun num(n: Double): JValue.JNumber {
        require(n.isFinite()) { "Non-finite JSON number is prohibited: $n" }
        val text = if (n == n.toLong().toDouble() && n in -1e15..1e15 && n.toString().endsWith(".0")) {
            n.toString()
        } else {
            n.toString()
        }
        return JValue.JNumber(text, n)
    }

    fun escapeString(s: String): String = buildString(s.length + 2) {
        append('"')
        for (ch in s) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append("\\u")
                    append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
    }

    private fun appendValue(sb: StringBuilder, v: JValue) {
        when (v) {
            JValue.JNull -> sb.append("null")
            is JValue.JBool -> sb.append(if (v.value) "true" else "false")
            is JValue.JNumber -> {
                require(v.doubleValue.isFinite()) { "Non-finite number in JNumber" }
                sb.append(v.raw)
            }
            is JValue.JString -> sb.append(escapeString(v.value))
            is JValue.JArray -> {
                sb.append('[')
                v.items.forEachIndexed { idx, item ->
                    if (idx > 0) sb.append(',')
                    appendValue(sb, item)
                }
                sb.append(']')
            }
            is JValue.JObject -> {
                sb.append('{')
                var first = true
                for ((k, item) in v.fields) {
                    if (!first) sb.append(',')
                    first = false
                    sb.append(escapeString(k))
                    sb.append(':')
                    appendValue(sb, item)
                }
                sb.append('}')
            }
        }
    }

    private class Parser(private val src: String) {
        var pos: Int = 0
        fun eof(): Boolean = pos >= src.length

        fun skipWs() {
            while (pos < src.length) {
                when (src[pos]) {
                    ' ', '\t', '\r', '\n' -> pos++
                    else -> return
                }
            }
        }

        fun parseValue(): JValue {
            skipWs()
            if (eof()) throw IllegalArgumentException("Unexpected end of JSON input")
            return when (val c = src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> JValue.JString(parseString())
                't' -> parseLiteral("true", JValue.JBool(true))
                'f' -> parseLiteral("false", JValue.JBool(false))
                'n' -> parseLiteral("null", JValue.JNull)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Invalid JSON character '$c' at index $pos")
            }
        }

        private fun parseLiteral(expected: String, result: JValue): JValue {
            if (!src.startsWith(expected, pos)) {
                throw IllegalArgumentException("Invalid JSON literal at index $pos")
            }
            pos += expected.length
            return result
        }

        private fun parseObject(): JValue.JObject {
            pos++ // '{'
            skipWs()
            val map = LinkedHashMap<String, JValue>()
            if (!eof() && src[pos] == '}') {
                pos++
                return JValue.JObject(map)
            }
            while (true) {
                skipWs()
                if (eof() || src[pos] != '"') throw IllegalArgumentException("Expected object key at $pos")
                val key = parseString()
                skipWs()
                if (eof() || src[pos] != ':') throw IllegalArgumentException("Expected ':' at $pos")
                pos++
                val value = parseValue()
                map[key] = value
                skipWs()
                if (eof()) throw IllegalArgumentException("Unterminated JSON object")
                when (src[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return JValue.JObject(map)
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): JValue.JArray {
            pos++ // '['
            skipWs()
            val list = ArrayList<JValue>()
            if (!eof() && src[pos] == ']') {
                pos++
                return JValue.JArray(list)
            }
            while (true) {
                list += parseValue()
                skipWs()
                if (eof()) throw IllegalArgumentException("Unterminated JSON array")
                when (src[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return JValue.JArray(list)
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                when {
                    c == '"' -> return sb.toString()
                    c.code < 0x20 -> throw IllegalArgumentException("Unescaped control character in JSON string")
                    c == '\\' -> {
                        if (eof()) throw IllegalArgumentException("Unterminated escape sequence")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IllegalArgumentException("Truncated unicode escape")
                                val hex = src.substring(pos, pos + 4)
                                val code = hex.toIntOrNull(16)
                                    ?: throw IllegalArgumentException("Invalid unicode escape \\u$hex")
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Invalid escape \\$esc")
                        }
                    }
                    else -> sb.append(c)
                }
            }
            throw IllegalArgumentException("Unterminated JSON string")
        }

        private fun parseNumber(): JValue.JNumber {
            val start = pos
            if (src[pos] == '-') pos++
            if (eof()) throw IllegalArgumentException("Invalid number at $start")
            if (src[pos] == '0') {
                pos++
            } else if (src[pos] in '1'..'9') {
                while (pos < src.length && src[pos] in '0'..'9') pos++
            } else {
                throw IllegalArgumentException("Invalid number digit at $pos")
            }
            if (pos < src.length && src[pos] == '.') {
                pos++
                if (eof() || src[pos] !in '0'..'9') throw IllegalArgumentException("Invalid fraction at $pos")
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                if (eof() || src[pos] !in '0'..'9') throw IllegalArgumentException("Invalid exponent at $pos")
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val raw = src.substring(start, pos)
            val d = raw.toDoubleOrNull()
            if (d == null || !d.isFinite()) {
                throw IllegalArgumentException("Non-finite or invalid JSON number: $raw")
            }
            return JValue.JNumber(raw, d)
        }
    }
}
