package uz.hamyon.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [CategoryEntity::class, TransactionEntity::class, BudgetEntity::class, DebtEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class HamyonDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun debtDao(): DebtDao

    companion object {
        /** v1 -> v2: adds the debts table. Existing tables and rows are not touched. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `debts` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`person` TEXT NOT NULL, " +
                        "`amount` INTEGER NOT NULL, " +
                        "`returned` INTEGER NOT NULL, " +
                        "`givenAt` INTEGER NOT NULL, " +
                        "`note` TEXT NOT NULL, " +
                        "`closedAt` INTEGER, " +
                        "`createdAt` INTEGER NOT NULL)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_givenAt` ON `debts` (`givenAt`)")
            }
        }

        val ALL_MIGRATIONS = arrayOf(MIGRATION_1_2)
    }
}
