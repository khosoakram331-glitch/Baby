package com.example.core

import kotlin.math.pow

/**
 * Safe recursive-descent arithmetic expression evaluator for offline calculations.
 * Supports +, -, *, /, %, ^, unary +/-, decimals, and parentheses without corrupting words.
 */
object SafeMathEvaluator {
    private val digitAdjacentXRegex = Regex("(?<=\\d)\\s*[xX×]\\s*(?=\\d|\\()")
    private val validExpressionRegex = Regex("^[0-9.+\\-*/%^()]+$")

    fun evaluate(rawInput: String): Double? {
        val pre = rawInput
            .lowercase()
            .replace("×", "*")
            .replace("÷", "/")
            .replace(Regex("\\bplus\\b"), "+")
            .replace(Regex("\\bminus\\b"), "-")
            .replace(Regex("\\btimes\\b"), "*")
            .replace(Regex("\\bmultiply\\s+by\\b"), "*")
            .replace(Regex("\\bdivided\\s+by\\b"), "/")
            .replace(Regex("\\bjama\\b"), "+")
            .replace(Regex("\\bghata\\b"), "-")
            .replace(Regex("\\bzarb\\b"), "*")
            .replace(Regex("\\btaqseem\\b"), "/")
            .replace(digitAdjacentXRegex, "*")
            .replace(Regex("[^0-9.+\\-*/%^()\\s]"), " ")
            .trim()

        // Extract the longest clean arithmetic substring so text like "hisab 12 * 5 karo" works cleanly
        val candidate = Regex("[0-9()+\\-*/%^.\\s]+")
            .findAll(pre)
            .map { it.value.replace(Regex("\\s+"), "") }
            .filter { it.any(Char::isDigit) && it.any { ch -> ch in "+-*/%^" } }
            .maxByOrNull { it.length }
            ?: return null

        if (!validExpressionRegex.matches(candidate)) return null

        return try {
            val parser = Parser(candidate)
            val result = parser.parseExpression()
            if (parser.pos == candidate.length && result.isFinite()) result else null
        } catch (_: Exception) {
            null
        }
    }

    private class Parser(private val s: String) {
        var pos = 0

        private fun peek(): Char = if (pos < s.length) s[pos] else '\u0000'
        private fun eat(ch: Char): Boolean {
            if (peek() == ch) {
                pos++
                return true
            }
            return false
        }

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+') -> x + parseTerm()
                    eat('-') -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*') -> x * parseFactor()
                    eat('/') -> {
                        val d = parseFactor()
                        if (d == 0.0) return Double.NaN
                        x / d
                    }
                    eat('%') -> x % parseFactor()
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+')) return parseFactor()
            if (eat('-')) return -parseFactor()
            var x: Double
            val startPos = pos
            if (eat('(')) {
                x = parseExpression()
                if (!eat(')')) return Double.NaN
            } else if (peek().isDigit() || peek() == '.') {
                while (peek().isDigit() || peek() == '.') pos++
                x = s.substring(startPos, pos).toDoubleOrNull() ?: return Double.NaN
            } else {
                return Double.NaN
            }
            if (eat('^')) x = x.pow(parseFactor())
            return x
        }
    }

    fun format(value: Double): String {
        return if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }
    }
}
