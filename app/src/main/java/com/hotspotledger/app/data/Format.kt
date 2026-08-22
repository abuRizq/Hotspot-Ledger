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

/**
 * Epoch millis at UTC midnight of an ISO date.
 *
 * The ordering fallback for rows whose real creation time is unknown — restored backups
 * written before `createdAt` existed, and rows backfilled by MIGRATION_4_5. Mirrors that
 * migration's `strftime('%s', date) * 1000` so both paths land on the same value.
 */
fun isoDateToEpochMillis(iso: String): Long = try {
    LocalDate.parse(iso).toEpochDay() * 86_400_000L
} catch (e: Exception) {
    0L
}

fun currentMonthPrefix(): String = todayIso().substring(0, 7)

/** `yyyy-MM` of the month before this one, rolling the year over correctly in December/January. */
fun previousMonthPrefix(): String =
    LocalDate.now().minusMonths(1).format(DateTimeFormatter.ofPattern("yyyy-MM"))

private val idChars = "abcdefghijklmnopqrstuvwxyz0123456789"

/** Mirrors uid(p) in the prototype: a short random id with the given prefix. */
fun uid(prefix: String): String =
    prefix + (1..5).map { idChars.random() }.joinToString("")
