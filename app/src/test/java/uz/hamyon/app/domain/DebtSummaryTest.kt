package uz.hamyon.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.hamyon.app.data.db.DebtEntity

class DebtSummaryTest {
    private fun debt(amount: Long, returned: Long = 0) =
        DebtEntity(person = "A", amount = amount, returned = returned, givenAt = 0)

    @Test
    fun countsOnlyWhatIsStillOwed() {
        val s = DebtSummary.of(listOf(debt(100_000), debt(300_000, returned = 100_000), debt(50_000, returned = 50_000)))
        assertEquals(300_000L, s.outstanding)
        assertEquals(2, s.openCount)
        assertEquals(450_000L, s.totalLent)
    }

    @Test
    fun fullyReturnedDebtIsClosed() {
        assertTrue(debt(10, returned = 10).isClosed)
        assertEquals(0L, debt(10, returned = 15).remaining)
    }

    @Test
    fun emptyList() {
        assertEquals(DebtSummary(0, 0, 0), DebtSummary.of(emptyList<DebtEntity>()))
    }
}
