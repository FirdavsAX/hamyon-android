package uz.hamyon.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {
    @Test fun `groups thousands with spaces`() {
        assertEquals("1 250 000", Money.group(1_250_000))
        assertEquals("0", Money.group(0))
        assertEquals("999", Money.group(999))
        assertEquals("1 000", Money.group(1_000))
        assertEquals("12 500 000", Money.group(12_500_000))
        assertEquals("186 400", Money.group(-186_400))
    }

    @Test fun `format adds currency`() {
        assertEquals("4 850 000 so'm", Money.format(4_850_000, "so'm"))
    }

    @Test fun `signed uses plus and true minus`() {
        assertEquals("+1 500 000", Money.signed(1_500_000, true))
        assertEquals("−186 400", Money.signed(186_400, false))
    }

    @Test fun `parse accepts formatted input`() {
        assertEquals(1_250_000L, Money.parse("1 250 000"))
        assertEquals(1_250_000L, Money.parse("1,250,000"))
        assertEquals(42L, Money.parse("42 so'm"))
        assertNull(Money.parse(""))
        assertNull(Money.parse("abc"))
        assertNull(Money.parse("1234567890123456"))
    }

    @Test fun `formatInput regroups while typing`() {
        assertEquals("1 250", Money.formatInput("1250"))
        assertEquals("12 500", Money.formatInput("1 2500"))
        assertEquals("", Money.formatInput(""))
    }
}
