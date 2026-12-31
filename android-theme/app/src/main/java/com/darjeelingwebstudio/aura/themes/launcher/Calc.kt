package com.darjeelingwebstudio.aura.themes.launcher

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow

/**
 * Tiny calculator for the command search: + - * / ^ ( ), × ÷, decimals, unary minus,
 * "x%" (x / 100) and "a% of b". Returns null for anything that isn't a sum.
 */
object Calc {
    fun answer(input: String): String? {
        val text = input.trim().lowercase()
            .replace('×', '*').replace('x', '*').replace('÷', '/').replace(",", "")
            .replace(Regex("""(\d+(?:\.\d+)?)\s*%\s*of\s*"""), "($1/100)*")
        if (text.isEmpty() || text.none { it.isDigit() }) return null
        if (text.none { it in "+-*/^%" }) return null
        if (text.any { !(it.isDigit() || it in "+-*/^%(). ") }) return null
        val value = try { Parser(text.replace(" ", "")).parse() } catch (_: Exception) { return null }
        if (value.isNaN() || value.isInfinite()) return null
        return format(value)
    }

    fun format(v: Double): String {
        if (abs(v) < 1e15 && v == floor(v)) return v.toLong().toString()
        val s = "%.10g".format(java.util.Locale.US, v).trimEnd('0').trimEnd('.')
        return if (s.contains('e')) s else s
    }

    private class Parser(val s: String) {
        var i = 0
        fun parse(): Double { val v = sum(); require(i == s.length); return v }
        fun sum(): Double {
            var v = product()
            while (i < s.length && (s[i] == '+' || s[i] == '-')) { val op = s[i++]; val r = product(); v = if (op == '+') v + r else v - r }
            return v
        }
        fun product(): Double {
            var v = power()
            while (i < s.length && (s[i] == '*' || s[i] == '/')) { val op = s[i++]; val r = power(); v = if (op == '*') v * r else v / r }
            return v
        }
        fun power(): Double {
            val base = unary()
            if (i < s.length && s[i] == '^') { i++; return base.pow(power()) }
            return base
        }
        fun unary(): Double {
            if (i < s.length && s[i] == '-') { i++; return -unary() }
            if (i < s.length && s[i] == '+') { i++; return unary() }
            var v = atom()
            while (i < s.length && s[i] == '%') { i++; v /= 100 }
            return v
        }
        fun atom(): Double {
            require(i < s.length)
            if (s[i] == '(') { i++; val v = sum(); require(i < s.length && s[i] == ')'); i++; return v }
            val start = i
            while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
            require(i > start)
            return s.substring(start, i).toDouble()
        }
    }
}
