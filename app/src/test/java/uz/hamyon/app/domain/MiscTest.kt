package uz.hamyon.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth
import java.time.ZoneOffset

class MiscTest {
    @Test fun `version comparison`() {
        assertTrue(Version.isNewer("v1.0.1", "1.0.0"))
        assertTrue(Version.isNewer("1.10.0", "1.9.9"))
        assertTrue(Version.isNewer("2.0", "1.99.99"))
        assertFalse(Version.isNewer("v1.0.0", "1.0.0"))
        assertFalse(Version.isNewer("1.0.0", "1.0.1"))
        assertFalse(Version.isNewer("v1.0.0", "1.0.0-debug"))
    }

    @Test fun `csv escaping`() {
        assertEquals("plain", Csv.escape("plain"))
        assertEquals("\"a,b\"", Csv.escape("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", Csv.escape("say \"hi\""))
        assertEquals("2026-12-16,expense,Food,-186400,\"Korzinka, oila\",#oila",
            Csv.row(listOf("2026-12-16", "expense", "Food", "-186400", "Korzinka, oila", "#oila")))
    }

    @Test fun `tags are trimmed, lower cased and unique`() {
        assertEquals(listOf("oila", "ish"), Tags.parse(" Oila, #ish ,oila,, "))
        assertEquals("oila,ish", Tags.join(listOf("oila", "ish")))
    }

    @Test fun `month range spans whole month`() {
        val ym = YearMonth.of(2026, 12)
        val start = Months.startMillis(ym, ZoneOffset.UTC)
        val end = Months.endMillis(ym, ZoneOffset.UTC)
        assertEquals(31L * 24 * 60 * 60 * 1000, end - start)
        assertEquals(ym, Months.yearMonth(start, ZoneOffset.UTC))
        assertEquals(YearMonth.of(2027, 1), Months.yearMonth(end, ZoneOffset.UTC))
    }
}
