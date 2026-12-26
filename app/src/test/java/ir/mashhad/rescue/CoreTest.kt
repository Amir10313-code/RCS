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
    @Test fun directory() {
        assertEquals(21, Directory.ids.size)
        assertTrue(Directory.matches("۷۰۵", 705, "پایگاه ملک‌آباد"))
        assertTrue(Directory.matches("ملک آباد", 705, "پایگاه ملک‌آباد"))
    }
    @Test fun dey1405() {
        assertEquals("سه‌شنبه", Jalali.weekday(1405, 10, 1))
        assertEquals("جمعه", Jalali.weekday(1405, 10, 4))
        assertEquals(6, Jalali.dayIndex(1405, 10, 4))
    }
    @Test fun backupRoundTrip() {
        val b = Backup(1, Profile("علی", "رضایی", "آقا"), listOf(folder(1405, 10)),
            listOf(Shift(1, 1405, 10, 4, 24, t1 = "کارآموز", report = "گزارش")))
        assertEquals(b, Backup.decode(b.encode()))
        assertThrows(Exception::class.java) { Backup.decode("{}") }
    }
    @Test fun nationalCode() {
        assertTrue(validNationalCode("0929740343"))
        assertTrue(validNationalCode("۰۹۲۹۷۴۰۳۴۳"))
        assertFalse(validNationalCode("0929740344"))
        assertFalse(validNationalCode("1111111111"))
    }
    @Test fun emergencyRadio() = assertTrue(Directory.matches("۵۱۱۰۰", 700, "سامانه"))
}
