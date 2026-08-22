package com.hotspotledger.app.data

import java.time.LocalDate

/**
 * Day sections for the activity register.
 *
 * The register is a flat list of every money movement; read as one continuous column it
 * answers "what happened" but not "how did today go", which is the question a day's takings
 * are actually looked up for. Grouping gives each day a running net without a second query.
 *
 * Kept here rather than in the screen for the same reason [applyQuery] is: it is arithmetic
 * over the register, it has edge cases worth pinning (an unparseable date, a day whose
 * inflows and outflows cancel), and none of it needs a device to check.
 */
data class RegisterDay(
    /** `yyyy-MM-dd`, as stored. Rendering it is the UI's job — see `DayLabel`. */
    val date: String,
    val rows: List<RegisterRow>,
    /** Signed sum of the day's rows: positive is a day that brought money in. */
    val net: Double,
) {
    val count: Int get() = rows.size
}

/**
 * Splits an already-sorted register into consecutive runs of the same date.
 *
 * **Only meaningful for a date sort.** Sections come out in the order their dates are first
 * seen and rows keep their order within a section, so a date-sorted list groups exactly as
 * you would expect. A list sorted by amount or by counterparty interleaves dates, and every
 * later run of a date it has already passed would be folded back into the first one —
 * reordering rows the user explicitly asked to see in another order. The screen therefore
 * groups only under [RegisterSort.DateDesc] and [RegisterSort.DateAsc] and shows a flat list
 * otherwise.
 */
fun groupRegisterByDay(rows: List<RegisterRow>): List<RegisterDay> {
    if (rows.isEmpty()) return emptyList()

    val byDate = LinkedHashMap<String, MutableList<RegisterRow>>()
    rows.forEach { row -> byDate.getOrPut(row.date) { ArrayList() } += row }

    return byDate.map { (date, dayRows) ->
        RegisterDay(date = date, rows = dayRows, net = dayRows.sumOf { it.amount })
    }
}

/**
 * How a day heading should read.
 *
 * A *shape*, not a string: "today" and "yesterday" are relative to the day the screen is
 * being looked at on, while everything else is a weekday name plus a date, and only the UI
 * layer has the resources to spell either. Returning the decision instead of the text keeps
 * the calendar arithmetic — which is the part that can be wrong — testable on its own.
 */
sealed interface DayLabel {
    data object Today : DayLabel

    data object Yesterday : DayLabel

    /**
     * @param mondayIndex 0 for Monday through 6 for Sunday, matching `java.time`'s ISO
     *   numbering so it indexes a `string-array` written in the same order.
     * @param dmy the date already rendered `d/m/yyyy`.
     */
    data class Weekday(val mondayIndex: Int, val dmy: String) : DayLabel

    /** A date the calendar could not parse. Shown as stored rather than dropped. */
    data class Raw(val text: String) : DayLabel
}

/**
 * @param date the section's date, `yyyy-MM-dd`.
 * @param today the day the screen is being read on, in the same format. Passed in rather
 *   than read from the clock so the relative cases can be tested at all.
 */
fun dayLabel(date: String, today: String): DayLabel {
    val parsed = date.toLocalDateOrNull() ?: return DayLabel.Raw(date)
    val now = today.toLocalDateOrNull()

    return when (parsed) {
        now -> DayLabel.Today
        now?.minusDays(1) -> DayLabel.Yesterday
        else -> DayLabel.Weekday(
            mondayIndex = parsed.dayOfWeek.value - 1,
            dmy = isoToDmy(date),
        )
    }
}

private fun String.toLocalDateOrNull(): LocalDate? = try {
    LocalDate.parse(this)
} catch (e: Exception) {
    null
}
