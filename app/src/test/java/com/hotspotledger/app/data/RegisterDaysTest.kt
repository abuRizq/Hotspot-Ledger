package com.hotspotledger.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The day sections behind the activity register.
 *
 * Two things here are worth pinning. The net is the number a user checks a day against, so
 * it has to be signed and it has to survive a day whose flows cancel. And the relative
 * headings depend on calendar arithmetic that is only exercised on the two days of the month
 * where it matters — which is why [dayLabel] takes "today" as an argument at all.
 */
class RegisterDaysTest {

    private fun row(
        date: String,
        amount: Double,
        id: String = "r-$date-$amount",
        source: TxSource = TxSource.EXPENSE,
    ) = RegisterRow(
        source = source,
        sourceId = id,
        date = date,
        createdAt = 0L,
        title = "حركة",
        counterparty = "",
        categoryId = null,
        categoryLabel = "",
        amount = amount,
        color = if (amount < 0) AmountColor.DANGER else AmountColor.SUCCESS,
        searchBlob = "",
    )

    // --- grouping ----------------------------------------------------------

    @Test
    fun `an empty register has no days`() {
        assertTrue(groupRegisterByDay(emptyList()).isEmpty())
    }

    @Test
    fun `rows on the same date land in one section`() {
        val days = groupRegisterByDay(
            listOf(
                row("2026-08-21", 1240.0),
                row("2026-08-21", -320.0),
                row("2026-08-20", 2100.0),
            ),
        )

        assertEquals(2, days.size)
        assertEquals(2, days[0].count)
        assertEquals(1, days[1].count)
    }

    @Test
    fun `sections keep the order the register was sorted into`() {
        val newestFirst = groupRegisterByDay(
            listOf(row("2026-08-21", 1.0), row("2026-08-20", 1.0), row("2026-08-19", 1.0)),
        )
        assertEquals(listOf("2026-08-21", "2026-08-20", "2026-08-19"), newestFirst.map { it.date })

        // The oldest-first sort must not be silently re-ordered into newest-first.
        val oldestFirst = groupRegisterByDay(
            listOf(row("2026-08-19", 1.0), row("2026-08-20", 1.0), row("2026-08-21", 1.0)),
        )
        assertEquals(listOf("2026-08-19", "2026-08-20", "2026-08-21"), oldestFirst.map { it.date })
    }

    @Test
    fun `rows keep their order within a section`() {
        val days = groupRegisterByDay(
            listOf(
                row("2026-08-21", 1.0, id = "first"),
                row("2026-08-21", 2.0, id = "second"),
                row("2026-08-21", 3.0, id = "third"),
            ),
        )

        assertEquals(listOf("first", "second", "third"), days[0].rows.map { it.sourceId })
    }

    // --- the net -----------------------------------------------------------

    @Test
    fun `the net is signed, not a total of magnitudes`() {
        val days = groupRegisterByDay(
            listOf(row("2026-08-21", 1240.0), row("2026-08-21", -320.0)),
        )

        assertEquals(920.0, days[0].net, 0.001)
    }

    @Test
    fun `a day that breaks even nets to zero rather than disappearing`() {
        val days = groupRegisterByDay(
            listOf(row("2026-08-21", 500.0), row("2026-08-21", -500.0)),
        )

        assertEquals(1, days.size)
        assertEquals(2, days[0].count)
        assertEquals(0.0, days[0].net, 0.001)
    }

    @Test
    fun `a day of pure outflow nets negative`() {
        val days = groupRegisterByDay(listOf(row("2026-08-20", -9600.0), row("2026-08-20", -640.0)))
        assertEquals(-10_240.0, days[0].net, 0.001)
    }

    // --- headings ----------------------------------------------------------

    @Test
    fun `the current date reads as today`() {
        assertEquals(DayLabel.Today, dayLabel("2026-08-21", today = "2026-08-21"))
    }

    @Test
    fun `the day before reads as yesterday`() {
        assertEquals(DayLabel.Yesterday, dayLabel("2026-08-20", today = "2026-08-21"))
    }

    /** The case a naive `today - 1` on the day number gets wrong. */
    @Test
    fun `yesterday works across a month boundary`() {
        assertEquals(DayLabel.Yesterday, dayLabel("2026-07-31", today = "2026-08-01"))
    }

    @Test
    fun `yesterday works across a year boundary`() {
        assertEquals(DayLabel.Yesterday, dayLabel("2025-12-31", today = "2026-01-01"))
    }

    @Test
    fun `anything older is a weekday and a date`() {
        // 2026-08-19 is a Wednesday: index 2 counting from Monday.
        val label = dayLabel("2026-08-19", today = "2026-08-21")

        assertEquals(DayLabel.Weekday(mondayIndex = 2, dmy = "19/08/2026"), label)
    }

    @Test
    fun `sunday is the last weekday index, not the first`() {
        // java.time numbers Monday 1 through Sunday 7, and the name array follows suit.
        // Getting this backwards mislabels every heading by a day.
        assertEquals(DayLabel.Weekday(6, "23/08/2026"), dayLabel("2026-08-23", today = "2026-08-30"))
        assertEquals(DayLabel.Weekday(0, "24/08/2026"), dayLabel("2026-08-24", today = "2026-08-30"))
    }

    @Test
    fun `a future date is not mistaken for today`() {
        val label = dayLabel("2026-08-22", today = "2026-08-21")
        assertTrue("a date after today must still be a weekday", label is DayLabel.Weekday)
    }

    /**
     * Restored backups and hand-edited rows can carry a date the calendar cannot read. It is
     * shown as stored: a heading no one can parse is still better than a section of rows
     * that silently vanished.
     */
    @Test
    fun `an unparseable date falls back to its raw text`() {
        assertEquals(DayLabel.Raw(""), dayLabel("", today = "2026-08-21"))
        assertEquals(DayLabel.Raw("2026-13-45"), dayLabel("2026-13-45", today = "2026-08-21"))
    }

    @Test
    fun `an unreadable clock still labels real dates`() {
        // "today" is unusable, so nothing can be today or yesterday, but the rest must survive.
        assertEquals(DayLabel.Weekday(2, "19/08/2026"), dayLabel("2026-08-19", today = ""))
    }
}
