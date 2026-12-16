package uz.hamyon.app.domain

import kotlin.math.abs

/** UZS amounts are whole so'm stored as Long. Formatting groups thousands with spaces: 1 250 000. */
object Money {
    fun group(amount: Long): String {
        val digits = abs(amount).toString()
        val sb = StringBuilder()
        digits.forEachIndexed { i, c ->
            if (i > 0 && (digits.length - i) % 3 == 0) sb.append(' ')
            sb.append(c)
        }
        return sb.toString()
    }

    /** "1 250 000 so'm" */
    fun format(amount: Long, currency: String): String = "${group(amount)} $currency"

    /** "+1 250 000" for income, "−186 400" for expenses (true minus sign). */
    fun signed(amount: Long, isIncome: Boolean): String =
        (if (isIncome) "+" else "−") + group(amount)

    /** Accepts user input like "1 250 000", "1250000", "1,250,000". Returns null if empty or invalid. */
    fun parse(input: String): Long? {
        val digits = input.filter { it.isDigit() }
        if (digits.isEmpty() || digits.length > 15) return null
        return digits.toLongOrNull()
    }

    /** Formats raw digits while the user types: "1250000" -> "1 250 000". */
    fun formatInput(input: String): String {
        val v = parse(input) ?: return ""
        return group(v)
    }
}
