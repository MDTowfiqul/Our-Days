package app.ourdays.widget

import app.ourdays.data.LoveMath
import app.ourdays.data.Moment
import app.ourdays.data.liveSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class WidgetMomentsTest {
    private val old = Moment("old", "First date", LocalDate.of(2025, 1, 10))
    private val mid = Moment("mid", "Holiday", LocalDate.of(2026, 6, 15), photoPaths = listOf("moments/a.jpg"))
    private val newest = Moment("new", "Anniversary dinner", LocalDate.of(2026, 11, 1), photoPaths = listOf("moments/b.jpg"))

    @Test
    fun recentIsNewestFirst() {
        assertEquals(listOf("new", "mid", "old"), MomentsCarouselWidget.recent(listOf(old, newest, mid)).map { it.id })
    }

    @Test
    fun recentRespectsCount() {
        assertEquals(listOf("new", "mid"), MomentsCarouselWidget.recent(listOf(old, newest, mid), count = 2).map { it.id })
    }

    @Test
    fun recentEmpty() {
        assertTrue(MomentsCarouselWidget.recent(emptyList()).isEmpty())
    }

    @Test
    fun specialTargetFutureDateIsItself() {
        val today = LocalDate.of(2026, 11, 29)
        assertEquals(
            LocalDate.of(2026, 12, 10),
            WidgetSpecialMoment.targetDate(LocalDate.of(2026, 12, 10), today),
        )
    }

    @Test
    fun specialTargetTodayIsToday() {
        val today = LocalDate.of(2026, 11, 29)
        assertEquals(today, WidgetSpecialMoment.targetDate(today, today))
    }

    @Test
    fun specialTargetPastDateIsNextAnniversary() {
        val today = LocalDate.of(2026, 11, 29)
        assertEquals(
            LocalDate.of(2027, 6, 15),
            WidgetSpecialMoment.targetDate(LocalDate.of(2026, 6, 15), today),
        )
    }

    @Test
    fun specialTargetLeapDayFallsBackToFeb28() {
        val today = LocalDate.of(2027, 3, 1)
        assertEquals(
            LocalDate.of(2028, 2, 29),
            WidgetSpecialMoment.targetDate(LocalDate.of(2024, 2, 29), today),
        )
    }

    /**
     * Regression test for the Love card "183" vs Live widget "182" bug: the
     * start time of day (15:00) has not been reached yet at 10:00, so
     * liveSpan().totalDays counts one complete 24-hour period less than the
     * calendar-day count. Both widgets now use [LoveMath.daysTogether], the
     * calendar-day count, so they always agree.
     */
    @Test
    fun daysTogetherIsTheSharedCountBothWidgetsUse() {
        val startDate = LocalDate.of(2026, 5, 30)
        val today = LocalDate.of(2026, 11, 29)
        assertEquals(183L, LoveMath.daysTogether(startDate, today))
        assertEquals(183L, LoveMath.together(startDate, today).totalDays)
        // The old Live widget's source, kept here only to pin down why it differed:
        val span = liveSpan(LocalDateTime.of(2026, 5, 30, 15, 0), LocalDateTime.of(2026, 11, 29, 10, 0))
        assertEquals(182L, span.totalDays)
    }
}
