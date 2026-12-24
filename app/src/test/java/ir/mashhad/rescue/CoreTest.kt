package ir.mashhad.rescue

import org.junit.Assert.*
import org.junit.Test

class CoreTest {
    @Test fun weekdays() {
        assertEquals("چهارشنبه", Jalali.weekday(1403, 1, 1))
        assertEquals("شنبه", Jalali.weekday(1405, 1, 1))
        assertEquals("پنجشنبه", Jalali.weekday(1405, 10, 3))
    }
    @Test fun leapYears() {
        assertTrue(Jalali.valid(1403, 12, 30))
        assertFalse(Jalali.valid(1404, 12, 30))
        assertFalse(Jalali.valid(1405, 7, 31))
    }
    @Test fun exactSearch() {
        assertEquals(listOf(7), Codes.search("۷").map { it.number })
        assertTrue(Codes.search("3").isEmpty())
        assertEquals(69, Codes.all.size)
    }
}
