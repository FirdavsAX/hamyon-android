package uz.hamyon.app.data

import uz.hamyon.app.data.db.CategoryEntity
import uz.hamyon.app.data.db.TransactionEntity
import uz.hamyon.app.domain.Tags

data class TxItem(
    val tx: TransactionEntity,
    val category: CategoryEntity?,
) {
    val tags: List<String> get() = Tags.parse(tx.tags)
}

data class WidgetSnapshot(
    val income: Long,
    val expense: Long,
    val budgetLimit: Long?,
) {
    val balance: Long get() = income - expense
}
