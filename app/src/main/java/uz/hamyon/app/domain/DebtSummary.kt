package uz.hamyon.app.domain

import uz.hamyon.app.data.db.DebtEntity

/** Totals for money lent to people. */
data class DebtSummary(
    /** Still to come back, over all open debts. */
    val outstanding: Long,
    val openCount: Int,
    /** Everything ever lent, including returned debts. */
    val totalLent: Long,
) {
    companion object {
        fun of(debts: List<DebtEntity>): DebtSummary {
            val open = debts.filter { !it.isClosed }
            return DebtSummary(
                outstanding = open.sumOf { it.remaining },
                openCount = open.size,
                totalLent = debts.sumOf { it.amount },
            )
        }
    }
}
