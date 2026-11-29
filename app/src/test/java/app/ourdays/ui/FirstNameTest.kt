package app.ourdays.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FirstNameTest {
    @Test
    fun stripsHonorifics() {
        assertEquals("Tariqul", firstName("MD. Tariqul Islam"))
        assertEquals("Zahidul", firstName("Md. Zahidul Islam"))
        assertEquals("Raihanul", firstName("Dr. Raihanul Islam"))
    }

    @Test
    fun singleNamesStayUnchanged() {
        assertEquals("Towfiqul", firstName("Towfiqul"))
        assertEquals("Ainon", firstName("Ainon"))
        assertEquals("Abbu", firstName("Abbu"))
    }

    @Test
    fun trimsWhitespaceAndEmpty() {
        assertEquals("Ainon", firstName("  Ainon  "))
        assertEquals("", firstName(""))
        assertEquals("", firstName("   "))
    }

    @Test
    fun onlyHonorificFallsBackToFirstToken() {
        assertEquals("Md", firstName("Md."))
    }
}
