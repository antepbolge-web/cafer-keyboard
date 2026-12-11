// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Keyboard (Cafer): "25*4=" yazilinca sonuc ("100") oneri seridinde cikar (LeanType fikri, kod bizim).
 * Islemler: + - * / x ÷ ve parantez. Turkce yazim: virgul ondalik ("12,5"); virgul varken nokta binlik ("1.250,5").
 * Sonuc Turkce yazilir: "12,5". Internet yok, yalnizca yazilan metne bakar.
 */
object InlineCalculator {
    private val TAIL = Regex("""[0-9.,+\-*/×÷() ]+=$""")

    /** [before]: imlecten onceki metin ('=' dahil). Gecerli bir islem yoksa null. */
    fun resultFor(before: CharSequence): String? {
        val m = TAIL.find(before) ?: return null
        var expr = m.value.dropLast(1).trim()
        if (expr.isEmpty() || !expr.first().let { it.isDigit() || it == '(' || it == '-' }) return null
        if (expr.none { it in "+-*/×÷" } || expr.drop(1).none { it in "+-*/×÷" }) return null // en az bir islem
        expr = if (',' in expr) expr.replace(".", "").replace(',', '.') else expr
        val value = try { Parser(expr.replace(" ", "")).parse() } catch (_: Exception) { return null }
        return format(value)
    }

    private fun format(v: BigDecimal): String {
        val r = v.setScale(10, RoundingMode.HALF_UP).stripTrailingZeros()
        return (if (r.signum() == 0) "0" else r.toPlainString()).replace('.', ',')
    }

    private class Parser(private val s: String) {
        private var i = 0
        fun parse(): BigDecimal {
            val v = sum()
            if (i != s.length) throw IllegalArgumentException("fazla: $s")
            return v
        }
        private fun sum(): BigDecimal {
            var v = product()
            while (i < s.length && (s[i] == '+' || s[i] == '-')) {
                val op = s[i++]; val r = product()
                v = if (op == '+') v.add(r) else v.subtract(r)
            }
            return v
        }
        private fun product(): BigDecimal {
            var v = unary()
            while (i < s.length && s[i] in "*/×÷") {
                val op = s[i++]; val r = unary()
                v = if (op == '*' || op == '×') v.multiply(r)
                    else { if (r.signum() == 0) throw ArithmeticException("sifira bolme"); v.divide(r, MathContext.DECIMAL64) }
            }
            return v
        }
        private fun unary(): BigDecimal =
            if (i < s.length && s[i] == '-') { i++; unary().negate() } else atom()
        private fun atom(): BigDecimal {
            if (i < s.length && s[i] == '(') {
                i++; val v = sum()
                if (i >= s.length || s[i] != ')') throw IllegalArgumentException("parantez")
                i++; return v
            }
            val start = i
            while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
            return BigDecimal(s.substring(start, i))
        }
    }
}
