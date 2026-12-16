package uz.hamyon.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BudgetCalculatorTest {

    @Test fun `status is OK below 80 percent`() {
        assertEquals(BudgetStatus.OK, BudgetCalculator.status(10_000_000, 7_999_999))
        assertEquals(BudgetStatus.OK, BudgetCalculator.status(10_000_000, 0))
    }

    @Test fun `status is WARNING from exactly 80 percent up to below 100`() {
        assertEquals(BudgetStatus.WARNING, BudgetCalculator.status(10_000_000, 8_000_000))
        assertEquals(BudgetStatus.WARNING, BudgetCalculator.status(10_000_000, 9_999_999))
    }

    @Test fun `status is EXCEEDED at and above 100 percent`() {
        assertEquals(BudgetStatus.EXCEEDED, BudgetCalculator.status(10_000_000, 10_000_000))
        assertEquals(BudgetStatus.EXCEEDED, BudgetCalculator.status(10_000_000, 12_500_000))
    }

    @Test fun `zero limit is OK when nothing spent and EXCEEDED otherwise`() {
        assertEquals(BudgetStatus.OK, BudgetCalculator.status(0, 0))
        assertEquals(BudgetStatus.EXCEEDED, BudgetCalculator.status(0, 1))
    }

    @Test fun `progress matches mockup numbers`() {
        // 7 650 000 of 10 000 000 with 16 days left (Dec 16 -> Dec 31)
        val p = BudgetCalculator.progress(10_000_000, 7_650_000, LocalDate.of(2026, 12, 16))
        assertEquals(2_350_000, p.remaining)
        assertEquals(76, p.percent)
        assertEquals(BudgetStatus.OK, p.status)
        assertEquals(16, p.daysLeft)
        assertEquals(2_350_000 / 16, p.dailyAllowance)
        assertEquals(0.765f, p.barFraction, 0.0001f)
    }

    @Test fun `over budget has negative remaining, zero allowance and full bar`() {
        val p = BudgetCalculator.progress(1_000_000, 1_250_000, 10)
        assertEquals(-250_000, p.remaining)
        assertEquals(125, p.percent)
        assertEquals(0, p.dailyAllowance)
        assertEquals(1f, p.barFraction, 0f)
        assertEquals(BudgetStatus.EXCEEDED, p.status)
    }

    @Test fun `percent is rounded down so 79_9 percent never shows 80`() {
        val p = BudgetCalculator.progress(1_000, 799, 5)
        assertEquals(79, p.percent)
        assertEquals(BudgetStatus.OK, p.status)
    }

    @Test fun `days left counts today and handles month ends and leap years`() {
        assertEquals(31, BudgetCalculator.daysLeftInMonth(LocalDate.of(2026, 1, 1)))
        assertEquals(1, BudgetCalculator.daysLeftInMonth(LocalDate.of(2026, 1, 31)))
        assertEquals(1, BudgetCalculator.daysLeftInMonth(LocalDate.of(2028, 2, 29)))
        assertEquals(2, BudgetCalculator.daysLeftInMonth(LocalDate.of(2028, 2, 28)))
    }

    @Test fun `zero days left does not divide by zero`() {
        val p = BudgetCalculator.progress(1_000, 100, 0)
        assertEquals(900, p.dailyAllowance)
    }

    @Test fun `negative spent is treated as zero`() {
        val p = BudgetCalculator.progress(1_000, -50, 10)
        assertEquals(0, p.spent)
        assertEquals(1_000, p.remaining)
    }

    @Test fun `spent by category sums per id`() {
        val m = BudgetCalculator.spentByCategory(listOf(1L to 100L, 2L to 50L, 1L to 25L))
        assertEquals(125L, m[1L])
        assertEquals(50L, m[2L])
        assertTrue(m[3L] == null)
    }
}
