package uz.hamyon.app.data.db

import android.app.Application
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The database exactly as v1.0.0 shipped it: same entities, version 1. */
@Database(
    entities = [CategoryEntity::class, TransactionEntity::class, BudgetEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class HamyonDatabaseV1 : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
}

/**
 * Upgrading the app must keep everything already saved on the phone. This writes data with the
 * v1 schema, then opens the same file with the current database and its migrations. Room checks
 * that the migrated schema matches the entities exactly and throws if it does not.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class MigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val name = "migration-test.db"

    @Test
    fun v1DataIsKeptAfterUpgrade(): Unit = runBlocking {
        context.deleteDatabase(name)

        val v1 = Room.databaseBuilder(context, HamyonDatabaseV1::class.java, name).build()
        v1.categoryDao().insertAll(
            listOf(
                CategoryEntity(id = 1, name = "", key = "food", icon = "food", color = 0xFF16A34A, isIncome = false),
                CategoryEntity(id = 2, name = "Maosh", icon = "salary", color = 0xFF2563EB, isIncome = true),
            ),
        )
        v1.transactionDao().insertAll(
            listOf(
                TransactionEntity(id = 10, amount = 125_000, isIncome = false, categoryId = 1, note = "Bozor", date = 1_700_000_000_000, tags = "oila"),
                TransactionEntity(id = 11, amount = 5_000_000, isIncome = true, categoryId = 2, date = 1_700_100_000_000),
            ),
        )
        v1.budgetDao().upsert(BudgetEntity(categoryId = null, limitAmount = 3_000_000))
        v1.close()

        val v2 = Room.databaseBuilder(context, HamyonDatabase::class.java, name)
            .addMigrations(*HamyonDatabase.ALL_MIGRATIONS)
            .build()
        try {
            assertEquals(2, v2.categoryDao().getAll().size)
            val txs = v2.transactionDao().getAll()
            assertEquals(listOf(11L, 10L), txs.map { it.id })
            assertEquals("Bozor", txs.first { it.id == 10L }.note)
            assertEquals(125_000L, txs.first { it.id == 10L }.amount)
            assertEquals(3_000_000L, v2.budgetDao().getAll().single().limitAmount)
            assertEquals(2, v2.openHelper.readableDatabase.version)

            // The new table works.
            val id = v2.debtDao().upsert(DebtEntity(person = "Aziz", amount = 200_000, givenAt = 1_700_200_000_000))
            val debt = v2.debtDao().getById(id)!!
            assertEquals("Aziz", debt.person)
            assertEquals(0L, debt.returned)
            assertNull(debt.closedAt)
        } finally {
            v2.close()
            context.deleteDatabase(name)
        }
    }
}
