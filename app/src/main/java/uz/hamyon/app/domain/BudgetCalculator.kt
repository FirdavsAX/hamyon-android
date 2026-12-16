package uz.hamyon.app.domain

import java.time.LocalDate

enum class BudgetStatus { OK, WARNING, EXCEEDED }

data class BudgetProgress(
    val limit: Long,
    val spent: Long,
    /** Negative when over budget. */
    val remaining: Long,
    /** spent / limit, not clamped (1.25 = 125%). */
    val ratio: Double,
    /** Whole percent, rounded down. */
    val percent: Int,
    val status: BudgetStatus,
    /** How much can still be spent per remaining day (0 when nothing is left). */
    val dailyAllowance: Long,
    val daysLeft: Int,
) {
    /** For progress bars: 0f..1f */
    val barFraction: Float get() = ratio.coerceIn(0.0, 1.0).toFloat()
}

object BudgetCalculator {
    const val WARNING_RATIO = 0.8
    const val EXCEEDED_RATIO = 1.0

    fun status(limit: Long, spent: Long): BudgetStatus {
        if (limit <= 0) return if (spent > 0) BudgetStatus.EXCEEDED else BudgetStatus.OK
        val ratio = spent.toDouble() / limit
        return when {
            ratio >= EXCEEDED_RATIO -> BudgetStatus.EXCEEDED
            ratio >= WARNING_RATIO -> BudgetStatus.WARNING
            else -> BudgetStatus.OK
        }
    }

    /** Days left in the month including [today]. */
    fun daysLeftInMonth(today: LocalDate): Int = today.lengthOfMonth() - today.dayOfMonth + 1

    fun progress(limit: Long, spent: Long, daysLeft: Int): BudgetProgress {
        val safeSpent = spent.coerceAtLeast(0)
        val ratio = if (limit > 0) safeSpent.toDouble() / limit else if (safeSpent > 0) Double.POSITIVE_INFINITY else 0.0
        val percent = when {
            limit <= 0 -> if (safeSpent > 0) 100 else 0
            else -> ((safeSpent * 100) / limit).toInt()
        }
        val remaining = limit - safeSpent
        val days = daysLeft.coerceAtLeast(1)
        val daily = if (remaining > 0) remaining / days else 0L
        return BudgetProgress(
            limit = limit,
            spent = safeSpent,
            remaining = remaining,
            ratio = ratio,
            percent = percent,
            status = status(limit, safeSpent),
            dailyAllowance = daily,
            daysLeft = daysLeft,
        )
    }

    fun progress(limit: Long, spent: Long, today: LocalDate): BudgetProgress =
        progress(limit, spent, daysLeftInMonth(today))

    /** Spending per category for budgets: sums expense amounts by categoryId. */
    fun spentByCategory(expenses: List<Pair<Long, Long>>): Map<Long, Long> =
        expenses.groupBy({ it.first }, { it.second }).mapValues { (_, v) -> v.sum() }
}
