package uz.hamyon.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Custom name; empty for built-in categories, which are shown by [key] in the current language. */
    val name: String,
    /** Built-in category key (food, transport, ...) or null for user categories. */
    val key: String? = null,
    val icon: String,
    val color: Long,
    val isIncome: Boolean,
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("categoryId"), Index("date")],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Always positive, whole so'm. */
    val amount: Long,
    val isIncome: Boolean,
    val categoryId: Long,
    val note: String = "",
    /** Epoch millis. */
    val date: Long,
    /** Comma separated, lower case. */
    val tags: String = "",
    /** Absolute path of the receipt image inside app storage, or null. */
    val receiptPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

/** One budget per category per month is not needed: budgets repeat every month.
 *  categoryId == null means the overall monthly budget. */
@Entity(
    tableName = "budgets",
    indices = [Index(value = ["categoryId"], unique = true)],
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long?,
    val limitAmount: Long,
)

/**
 * Money lent to someone. [returned] grows with each (partial) return; the debt is closed when it
 * reaches [amount]. Added in database version 2.
 */
@Entity(tableName = "debts", indices = [Index("givenAt")])
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Who the money was given to. */
    val person: String,
    /** Always positive, whole so'm. */
    val amount: Long,
    /** How much has come back so far, 0..amount. */
    val returned: Long = 0,
    /** When the money was given, epoch millis (date and time). */
    val givenAt: Long,
    val note: String = "",
    /** When the debt was fully returned, epoch millis, or null while it is open. */
    val closedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val remaining: Long get() = (amount - returned).coerceAtLeast(0)
    val isClosed: Boolean get() = remaining == 0L
}
