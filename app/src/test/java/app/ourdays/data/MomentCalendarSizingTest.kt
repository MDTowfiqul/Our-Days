package app.ourdays.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * Regression test for the Moments photo calendar (Nov 2026):
 * days 29/30 rendered huge because the last week had only 2 cells,
 * so each cell took half the row width. Every week must have exactly
 * 7 cells — the merged calendar reuses MomentCalendar.cells, which pads.
 */
class MomentCalendarSizingTest {
    @Test
    fun november2026LastWeekIsFull() {
        // 1. November 2026 is a Sunday; the month has 30 days
        val cells = MomentCalendar.cells(YearMonth.of(2026, 11), DayOfWeek.SUNDAY)
        assertEquals(35, cells.size)
        assertEquals(0, cells.size % 7)
        assertEquals(LocalDate.of(2026, 11, 29), cells[28])
        assertEquals(LocalDate.of(2026, 11, 30), cells[29])
        // The last row is padded with empty cells, never short
        assertTrue(cells.subList(30, 35).all { it == null })
    }

    @Test
    fun everyMonthPadsToFullWeeks() {
        (1..12).forEach { month ->
            val cells = MomentCalendar.cells(YearMonth.of(2026, month), DayOfWeek.SUNDAY)
            assertEquals(0, cells.size % 7)
            assertEquals(YearMonth.of(2026, month).lengthOfMonth(), cells.count { it != null })
        }
    }

    @Test
    fun februaryLeapYearKeeps29th() {
        val cells = MomentCalendar.cells(YearMonth.of(2024, 2), DayOfWeek.MONDAY)
        assertEquals(LocalDate.of(2024, 2, 29), cells.last { it != null })
        assertNull(cells.last())
    }
}
