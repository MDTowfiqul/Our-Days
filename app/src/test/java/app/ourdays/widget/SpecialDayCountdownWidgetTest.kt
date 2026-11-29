package app.ourdays.widget

import app.ourdays.data.MilestoneKind
import app.ourdays.data.Moment
import app.ourdays.data.Person
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SpecialDayCountdownWidgetTest {
    private val start = LocalDate.of(2025, 6, 15)
    private val today = LocalDate.of(2026, 11, 29)
    private val people = listOf(Person("a", "Ainon"), Person("b", "Towfiqul"))

    @Test
    fun nextRelationshipMilestoneWhenNothingElse() {
        // 18 months together on 15 December 2026
        val next = SpecialDayCountdownWidget.nextSpecialDay(start, emptyList(), people, today)
        assertEquals(LocalDate.of(2026, 12, 15), next.date)
        assertEquals(MilestoneKind.MONTHS, next.kind)
        assertEquals(18L, next.value)
    }

    @Test
    fun momentAnniversaryBeatsLaterMilestone() {
        val moments = listOf(Moment("m", "First date", LocalDate.of(2024, 12, 10)))
        val next = SpecialDayCountdownWidget.nextSpecialDay(start, moments, people, today)
        assertEquals(LocalDate.of(2026, 12, 10), next.date)
        assertEquals(MilestoneKind.MOMENT, next.kind)
    }

    @Test
    fun birthdayBeatsLaterMilestone() {
        val withBirthday = listOf(Person("a", "Ainon", birthday = LocalDate.of(1990, 12, 5)), Person("b", "Towfiqul"))
        val next = SpecialDayCountdownWidget.nextSpecialDay(start, emptyList(), withBirthday, today)
        assertEquals(LocalDate.of(2026, 12, 5), next.date)
        assertEquals(MilestoneKind.BIRTHDAY, next.kind)
        assertEquals("Ainon", next.title)
    }

    @Test
    fun todayCountsAsSpecialDay() {
        val anniversary = LocalDate.of(2026, 12, 15)
        val next = SpecialDayCountdownWidget.nextSpecialDay(start, emptyList(), people, anniversary)
        assertEquals(anniversary, next.date)
    }

    @Test
    fun relationshipMilestoneWinsATieWithBirthday() {
        val withBirthday = listOf(Person("a", "Ainon", birthday = LocalDate.of(1990, 12, 15)), Person("b", "Towfiqul"))
        val next = SpecialDayCountdownWidget.nextSpecialDay(start, emptyList(), withBirthday, today)
        assertEquals(LocalDate.of(2026, 12, 15), next.date)
        assertEquals(MilestoneKind.MONTHS, next.kind)
    }
}
