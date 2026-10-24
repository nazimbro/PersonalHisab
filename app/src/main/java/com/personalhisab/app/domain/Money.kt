package com.personalhisab.app.domain

import java.util.Locale

object Money {
    /** Parse user input like "1,250.5" or "১২৫০.৫০" into poisha. Returns null when invalid. Never uses Double. */
    fun parse(input: String): Poisha? {
        val bn = "০১২৩৪৫৬৭৮৯"
        val s = buildString { input.trim().forEach { c -> append(if (c in bn) ('0' + bn.indexOf(c)) else c) } }
            .replace(",", "")
        if (s.isEmpty() || !Regex("""\d+(\.\d{0,2})?""").matches(s)) return null
        val parts = s.split(".")
        val taka = parts[0].toLongOrNull() ?: return null
        val frac = (parts.getOrElse(1) { "" } + "00").take(2).toLong()
        if (taka > Long.MAX_VALUE / 100 - 1) return null
        return taka * 100 + frac
    }

    /** Editable text for a non-negative amount: "1250.50" (no symbol or separators). */
    fun plain(amount: Poisha): String = "${amount / 100}.${(amount % 100).toString().padStart(2, '0')}"

    /** Format poisha as "৳1,250.50" (Latin digits) or Bengali digits when [bengaliDigits] is true. */
    fun format(amount: Poisha, bengaliDigits: Boolean = false, showDecimals: Boolean = true): String {
        val neg = amount < 0
        val abs = if (neg) -amount else amount
        val taka = String.format(Locale.US, "%,d", abs / 100)
        val body = if (showDecimals) "$taka.${(abs % 100).toString().padStart(2, '0')}" else taka
        val text = "৳$body"
        val out = if (bengaliDigits) text.map { if (it in '0'..'9') "০১২৩৪৫৬৭৮৯"[it - '0'] else it }.joinToString("") else text
        return if (neg) "-$out" else out
    }
}
