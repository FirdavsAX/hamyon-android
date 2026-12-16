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
