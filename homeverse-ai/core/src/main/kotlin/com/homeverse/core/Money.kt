package com.homeverse.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/** All money is stored as Long minor units (paisa, 1 PKR = 100) so sums never drift. */
object Money {
    /** Parses "10,000", "2500.50", "Rs 1,500" style text. Returns null when it is not a positive-or-zero number. */
    fun parseMinor(raw: String): Long? {
        val cleaned = raw.replace(",", "").replace(Regex("(?i)pkr|rs\\.?|/-"), "").trim()
        if (cleaned.isEmpty()) return null
        return try {
            val v = BigDecimal(cleaned)
            if (v.signum() < 0) null
            else v.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    /** "PKR 10,000" or "PKR 2,500.50" (decimals only when needed). */
    fun format(minor: Long, currency: String = "PKR"): String = "$currency ${formatPlain(minor)}"

    fun formatPlain(minor: Long): String {
        val neg = minor < 0
        val abs = Math.abs(minor)
        val whole = abs / 100
        val frac = (abs % 100).toInt()
        val w = String.format(Locale.US, "%,d", whole)
        val body = if (frac == 0) w else String.format(Locale.US, "%s.%02d", w, frac)
        return if (neg) "-$body" else body
    }

    /** Editable text for an amount field: "2500" or "2500.5". */
    fun toInputText(minor: Long): String {
        if (minor == 0L) return ""
        val whole = minor / 100
        val frac = (minor % 100).toInt()
        return if (frac == 0) whole.toString() else String.format(Locale.US, "%d.%02d", whole, frac).trimEnd('0')
    }
}
