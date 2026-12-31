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

/** "5 km in mi", "30 c to f", "2 gb in mb", "70 kg = lb". */
object Units {
    private class U(val dim: String, val factor: Double)

    private val table: Map<String, U> = buildMap {
        fun add(dim: String, factor: Double, vararg names: String) = names.forEach { put(it, U(dim, factor)) }
        add("len", 0.001, "mm", "millimetre", "millimeter", "millimeters", "millimetres")
        add("len", 0.01, "cm", "centimetre", "centimeter", "centimeters", "centimetres")
        add("len", 1.0, "m", "metre", "meter", "meters", "metres")
        add("len", 1000.0, "km", "kilometre", "kilometer", "kilometers", "kilometres")
        add("len", 0.0254, "in", "inch", "inches")
        add("len", 0.3048, "ft", "foot", "feet")
        add("len", 0.9144, "yd", "yard", "yards")
        add("len", 1609.344, "mi", "mile", "miles")
        add("mass", 0.001, "g", "gram", "grams")
        add("mass", 1.0, "kg", "kilo", "kilos", "kilogram", "kilograms")
        add("mass", 0.45359237, "lb", "lbs", "pound", "pounds")
        add("mass", 0.028349523125, "oz", "ounce", "ounces")
        add("vol", 0.001, "ml", "millilitre", "milliliter")
        add("vol", 1.0, "l", "litre", "liter", "litres", "liters")
        add("vol", 3.785411784, "gal", "gallon", "gallons")
        add("speed", 1.0, "kmh", "kph", "km/h")
        add("speed", 1.609344, "mph")
        add("data", 1.0, "kb")
        add("data", 1024.0, "mb")
        add("data", 1024.0 * 1024, "gb")
        add("data", 1024.0 * 1024 * 1024, "tb")
        add("temp", 0.0, "c", "°c", "celsius")
        add("temp", 0.0, "f", "°f", "fahrenheit")
        add("temp", 0.0, "k", "kelvin")
    }

    private val pattern = Regex("""^(-?\d+(?:\.\d+)?)\s*([a-z°/]+)\s+(?:in|to|=|as)\s+([a-z°/]+)$""")

    fun convert(input: String): String? {
        val m = pattern.find(input.trim().lowercase()) ?: return null
        val value = m.groupValues[1].toDouble()
        val (fromName, toName) = m.groupValues[2] to m.groupValues[3]
        val from = table[fromName] ?: return null
        val to = table[toName] ?: return null
        if (from.dim != to.dim) return null
        val result = if (from.dim == "temp") {
            val c = when (fromName.removePrefix("°").first()) { 'f' -> (value - 32) * 5 / 9; 'k' -> value - 273.15; else -> value }
            when (toName.removePrefix("°").first()) { 'f' -> c * 9 / 5 + 32; 'k' -> c + 273.15; else -> c }
        } else {
            value * from.factor / to.factor
        }
        val rounded = Math.round(result * 1000.0) / 1000.0
        return Calc.format(rounded) + " " + toName
    }
}
