package com.redwooddigital.callshield.backup

/**
 * Minimal, dependency-free JSON encode/parse. Kept tiny and pure so the backup
 * codec stays fully JVM-unit-testable — `org.json` is only a stub in unit tests,
 * and we don't want a serialization library on the toolchain.
 *
 * Parsed values are plain Kotlin types: [Map] (object), [List] (array),
 * [String], [Long]/[Double] (number), [Boolean], or null.
 */
internal object MiniJson {

    class JsonParseException(message: String) : Exception(message)

    fun encode(value: Any?): String = buildString { write(value, this) }

    /** @throws JsonParseException on malformed input. */
    fun parse(text: String): Any? {
        val parser = Parser(text)
        val value = parser.parseValue()
        parser.skipWhitespace()
        if (!parser.atEnd()) throw JsonParseException("Trailing content at ${parser.pos}")
        return value
    }

    private fun write(value: Any?, sb: StringBuilder) {
        when (value) {
            null -> sb.append("null")
            is String -> writeString(value, sb)
            is Boolean -> sb.append(if (value) "true" else "false")
            is Int, is Long -> sb.append(value.toString())
            is Double -> sb.append(value.toString())
            is Map<*, *> -> {
                sb.append('{')
                var first = true
                for ((k, v) in value) {
                    if (!first) sb.append(',')
                    first = false
                    writeString(k.toString(), sb)
                    sb.append(':')
                    write(v, sb)
                }
                sb.append('}')
            }
            is List<*> -> {
                sb.append('[')
                var first = true
                for (v in value) {
                    if (!first) sb.append(',')
                    first = false
                    write(v, sb)
                }
                sb.append(']')
            }
            else -> throw IllegalArgumentException("Unsupported JSON value: $value")
        }
    }

    private fun writeString(s: String, sb: StringBuilder) {
        sb.append('"')
        for (c in s) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> if (c < ' ') sb.append("\\u%04x".format(c.code)) else sb.append(c)
            }
        }
        sb.append('"')
    }

    private class Parser(val s: String) {
        var pos = 0

        fun atEnd() = pos >= s.length

        fun skipWhitespace() {
            while (pos < s.length && s[pos].isWhitespace()) pos++
        }

        fun parseValue(): Any? {
            skipWhitespace()
            if (atEnd()) throw JsonParseException("Unexpected end of input")
            return when (s[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't', 'f' -> parseBoolean()
                'n' -> parseNull()
                else -> parseNumber()
            }
        }

        private fun expect(c: Char) {
            if (atEnd() || s[pos] != c) throw JsonParseException("Expected '$c' at $pos")
            pos++
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (!atEnd() && s[pos] == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                map[key] = parseValue()
                skipWhitespace()
                if (atEnd()) throw JsonParseException("Unterminated object")
                when (s[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw JsonParseException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (!atEnd() && s[pos] == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                if (atEnd()) throw JsonParseException("Unterminated array")
                when (s[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw JsonParseException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (true) {
                if (atEnd()) throw JsonParseException("Unterminated string")
                val c = s[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (atEnd()) throw JsonParseException("Unterminated escape")
                        when (val e = s[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'u' -> {
                                if (pos + 4 > s.length) throw JsonParseException("Bad unicode escape")
                                val code = s.substring(pos, pos + 4).toIntOrNull(16)
                                    ?: throw JsonParseException("Bad unicode escape")
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> throw JsonParseException("Bad escape \\$e")
                        }
                    }
                    else -> sb.append(c)
                }
            }
        }

        private fun parseBoolean(): Boolean = when {
            s.startsWith("true", pos) -> {
                pos += 4
                true
            }
            s.startsWith("false", pos) -> {
                pos += 5
                false
            }
            else -> throw JsonParseException("Invalid literal at $pos")
        }

        private fun parseNull(): Any? {
            if (s.startsWith("null", pos)) {
                pos += 4
                return null
            }
            throw JsonParseException("Invalid literal at $pos")
        }

        private fun parseNumber(): Any {
            val start = pos
            if (!atEnd() && (s[pos] == '-' || s[pos] == '+')) pos++
            var isDouble = false
            while (!atEnd()) {
                val c = s[pos]
                when {
                    c.isDigit() -> pos++
                    c == '.' || c == 'e' || c == 'E' || c == '-' || c == '+' -> {
                        isDouble = true
                        pos++
                    }
                    else -> break
                }
            }
            val token = s.substring(start, pos)
            if (token.isEmpty() || token == "-" || token == "+") {
                throw JsonParseException("Invalid number at $start")
            }
            return if (isDouble) {
                token.toDoubleOrNull() ?: throw JsonParseException("Invalid number '$token'")
            } else {
                token.toLongOrNull() ?: token.toDoubleOrNull()
                    ?: throw JsonParseException("Invalid number '$token'")
            }
        }
    }
}
