package com.hotspotledger.app.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToLong

/** Mirrors fmt(n) in the prototype: Math.round(n||0).toLocaleString('en-US'). */
fun formatAmount(n: Double): String {
    val rounded = n.roundToLong()
    val negative = rounded < 0
    val digits = kotlin.math.abs(rounded).toString()
    val grouped = digits.reversed().chunked(3).joinToString(",").reversed()
    return if (negative) "-$grouped" else grouped
}

/** Mirrors toDMY(iso): "yyyy-MM-dd" -> "d/m/yyyy". */
fun isoToDmy(iso: String): String {
    val parts = iso.split("-")
    if (parts.size != 3) return iso
    val (y, m, d) = parts
    return "$d/$m/$y"
}

fun todayIso(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

fun currentMonthPrefix(): String = todayIso().substring(0, 7)

private val idChars = "abcdefghijklmnopqrstuvwxyz0123456789"

/** Mirrors uid(p) in the prototype: a short random id with the given prefix. */
fun uid(prefix: String): String =
    prefix + (1..5).map { idChars.random() }.joinToString("")
