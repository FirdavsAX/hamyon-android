package uz.hamyon.app.data

import android.content.Context
import androidx.room.withTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import uz.hamyon.app.data.db.BudgetEntity
import uz.hamyon.app.data.db.CategoryEntity
import uz.hamyon.app.data.db.DebtEntity
import uz.hamyon.app.data.db.HamyonDatabase
import uz.hamyon.app.data.db.TransactionEntity
import uz.hamyon.app.di.AppScope
import uz.hamyon.app.domain.Months
import uz.hamyon.app.widget.WidgetUpdater
import java.io.File
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HamyonRepository @Inject constructor(
    private val db: HamyonDatabase,
    @ApplicationContext private val context: Context,
    @AppScope private val scope: CoroutineScope,
) {
    private val categoryDao = db.categoryDao()
    private val txDao = db.transactionDao()
    private val budgetDao = db.budgetDao()
    private val debtDao = db.debtDao()

    val categories: Flow<List<CategoryEntity>> = categoryDao.observeAll()
    val budgets: Flow<List<BudgetEntity>> = budgetDao.observeAll()
    val debts: Flow<List<DebtEntity>> = debtDao.observeAll()

    val transactions: Flow<List<TxItem>> =
        combine(txDao.observeAll(), categories) { txs, cats -> join(txs, cats) }

    fun transactionsIn(month: YearMonth): Flow<List<TxItem>> =
        combine(
            txDao.observeBetween(Months.startMillis(month), Months.endMillis(month)),
            categories,
        ) { txs, cats -> join(txs, cats) }

    fun transactionsBetween(start: Long, end: Long): Flow<List<TransactionEntity>> =
        txDao.observeBetween(start, end)

    fun transaction(id: Long): Flow<TxItem?> =
        combine(txDao.observeById(id), categories) { tx, cats ->
            tx?.let { TxItem(it, cats.firstOrNull { c -> c.id == it.categoryId }) }
        }

    suspend fun getTransaction(id: Long): TransactionEntity? = txDao.getById(id)

    private fun join(txs: List<TransactionEntity>, cats: List<CategoryEntity>): List<TxItem> {
        val byId = cats.associateBy { it.id }
        return txs.map { TxItem(it, byId[it.categoryId]) }
    }

    suspend fun ensureDefaults() {
        if (categoryDao.count() == 0) {
            categoryDao.insertAll(DefaultCategories.all())
        }
    }

    suspend fun saveTransaction(tx: TransactionEntity): Long {
        val id = txDao.upsert(tx)
        changed()
        return id
    }

    /** Deletes the row but keeps the receipt file so that Undo can bring it back. */
    suspend fun deleteTransaction(tx: TransactionEntity) {
        txDao.delete(tx)
        changed()
    }

    suspend fun restoreTransaction(tx: TransactionEntity) {
        txDao.upsert(tx)
        changed()
    }

    fun deleteReceiptFile(path: String?) {
        if (path.isNullOrBlank()) return
        val file = File(path)
        val receipts = File(context.filesDir, "receipts")
        if (file.parentFile?.canonicalPath == receipts.canonicalPath) file.delete()
    }

    suspend fun saveCategory(category: CategoryEntity) {
        if (category.id == 0L) categoryDao.insert(category) else categoryDao.update(category)
        changed()
    }

    /** Returns false when the category still has transactions. */
    suspend fun deleteCategory(category: CategoryEntity): Boolean {
        if (txDao.countForCategory(category.id) > 0) return false
        budgetDao.deleteForCategory(category.id)
        categoryDao.delete(category)
        changed()
        return true
    }

    suspend fun setBudget(categoryId: Long?, limit: Long) {
        db.withTransaction {
            if (categoryId == null) budgetDao.deleteOverall() else budgetDao.deleteForCategory(categoryId)
            if (limit > 0) budgetDao.upsert(BudgetEntity(categoryId = categoryId, limitAmount = limit))
        }
        changed()
    }

    // ---- Debts (money lent to people) ----
    suspend fun getDebt(id: Long): DebtEntity? = debtDao.getById(id)

    suspend fun saveDebt(debt: DebtEntity): Long = debtDao.upsert(debt.normalized())

    suspend fun deleteDebt(debt: DebtEntity) = debtDao.delete(debt)

    /** Records that [amount] came back. Amounts above what is left are capped. */
    suspend fun addDebtReturn(id: Long, amount: Long) {
        val d = debtDao.getById(id) ?: return
        if (amount <= 0) return
        debtDao.upsert(d.copy(returned = d.returned + amount).normalized())
    }

    suspend fun markDebtReturned(id: Long) {
        val d = debtDao.getById(id) ?: return
        debtDao.upsert(d.copy(returned = d.amount).normalized())
    }

    /** Opens a closed debt again (for example after marking it returned by mistake). */
    suspend fun reopenDebt(id: Long) {
        val d = debtDao.getById(id) ?: return
        debtDao.upsert(d.copy(returned = 0, closedAt = null))
    }

    private fun DebtEntity.normalized(): DebtEntity {
        val r = returned.coerceIn(0, amount)
        val closed = r >= amount
        return copy(
            returned = r,
            closedAt = if (closed) (closedAt ?: System.currentTimeMillis()) else null,
        )
    }

    suspend fun widgetSnapshot(month: YearMonth = YearMonth.now()): WidgetSnapshot {
        val txs = txDao.getBetween(Months.startMillis(month), Months.endMillis(month))
        val income = txs.filter { it.isIncome }.sumOf { it.amount }
        val expense = txs.filter { !it.isIncome }.sumOf { it.amount }
        val overall = budgetDao.getAll().firstOrNull { it.categoryId == null }?.limitAmount
        return WidgetSnapshot(income, expense, overall)
    }

    // ---- Backup / restore helpers ----
    suspend fun snapshotAll(): Triple<List<CategoryEntity>, List<TransactionEntity>, List<BudgetEntity>> =
        Triple(categoryDao.getAll(), txDao.getAll(), budgetDao.getAll())

    suspend fun allDebts(): List<DebtEntity> = debtDao.getAll()

    suspend fun replaceAll(
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        /** null (a backup from before debts existed) keeps the current debts. */
        debts: List<DebtEntity>? = null,
    ) {
        db.withTransaction {
            if (debts != null) {
                debtDao.deleteAll()
                debtDao.insertAll(debts)
            }
            budgetDao.deleteAll()
            txDao.deleteAll()
            categoryDao.deleteAll()
            categoryDao.insertAll(categories)
            txDao.insertAll(transactions)
            budgetDao.insertAll(budgets)
        }
        changed()
    }

    private fun changed() {
        scope.launch { WidgetUpdater.updateAll(context) }
    }
}
