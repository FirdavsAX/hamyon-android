package uz.hamyon.app.data

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import uz.hamyon.app.data.db.BudgetEntity
import uz.hamyon.app.data.db.CategoryEntity
import uz.hamyon.app.data.db.DebtEntity
import uz.hamyon.app.data.db.TransactionEntity
import uz.hamyon.app.domain.Csv
import uz.hamyon.app.domain.Months
import java.io.File
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local-only backup: a .zip with data.json and the receipt images, written to a file the user picks.
 * Nothing is uploaded anywhere.
 */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: HamyonRepository,
) {
    private val receiptsDir: File get() = File(context.filesDir, "receipts").apply { mkdirs() }

    suspend fun exportCsv(uri: Uri) = withContext(Dispatchers.IO) {
        val (cats, txs, _) = repository.snapshotAll()
        val byId = cats.associateBy { it.id }
        val fmt = DateTimeFormatter.ISO_LOCAL_DATE
        val out = context.contentResolver.openOutputStream(uri) ?: error("Cannot open file")
        out.bufferedWriter(Charsets.UTF_8).use { w ->
            w.write("﻿") // BOM so Excel opens UTF-8 correctly
            w.write(Csv.row(listOf("date", "type", "category", "amount_uzs", "note", "tags")))
            w.write("\r\n")
            txs.sortedBy { it.date }.forEach { t ->
                w.write(
                    Csv.row(
                        listOf(
                            Months.toDate(t.date).format(fmt),
                            if (t.isIncome) "income" else "expense",
                            CategoryNames.resolve(context, byId[t.categoryId]),
                            (if (t.isIncome) t.amount else -t.amount).toString(),
                            t.note,
                            t.tags.split(',').filter { it.isNotBlank() }.joinToString(" ") { "#$it" },
                        ),
                    ),
                )
                w.write("\r\n")
            }
        }
    }

    suspend fun backup(uri: Uri) = withContext(Dispatchers.IO) {
        val (cats, txs, budgets) = repository.snapshotAll()
        val debts = repository.allDebts()
        val json = JSONObject().apply {
            put("format", "hamyon-backup")
            put("version", 1)
            put("createdAt", System.currentTimeMillis())
            put("categories", JSONArray(cats.map { it.toJson() }))
            put("transactions", JSONArray(txs.map { it.toJson() }))
            put("budgets", JSONArray(budgets.map { it.toJson() }))
            put("debts", JSONArray(debts.map { it.toJson() }))
        }
        val out = context.contentResolver.openOutputStream(uri) ?: error("Cannot open file")
        ZipOutputStream(out.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry("data.json"))
            zip.write(json.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            txs.mapNotNull { it.receiptPath }.map { File(it) }.filter { it.exists() }.forEach { f ->
                zip.putNextEntry(ZipEntry("receipts/${f.name}"))
                f.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    suspend fun restore(uri: Uri) = withContext(Dispatchers.IO) {
        var json: JSONObject? = null
        val input = context.contentResolver.openInputStream(uri) ?: error("Cannot open file")
        val restoredFiles = mutableListOf<File>()
        ZipInputStream(input.buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                when {
                    name == "data.json" -> json = JSONObject(zip.readBytes().toString(Charsets.UTF_8))
                    name.startsWith("receipts/") && !entry.isDirectory -> {
                        val fileName = File(name).name
                        // Only plain file names, never paths that escape the receipts folder.
                        if (fileName.isNotBlank() && !fileName.contains("..")) {
                            val target = File(receiptsDir, fileName)
                            target.outputStream().use { zip.copyTo(it) }
                            restoredFiles += target
                        }
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        val data = json ?: error("data.json not found")
        require(data.optString("format") == "hamyon-backup") { "Not a Hamyon backup" }
        val cats = data.getJSONArray("categories").objects().map { it.toCategory() }
        val txs = data.getJSONArray("transactions").objects().map { o ->
            o.toTransaction().let { t ->
                t.copy(receiptPath = t.receiptPath?.let { p -> File(receiptsDir, File(p).name).absolutePath })
            }
        }
        val budgets = data.getJSONArray("budgets").objects().map { it.toBudget() }
        // Backups made before v1.1.0 have no "debts": the current debts are kept then.
        val debts = data.optJSONArray("debts")?.objects()?.map { it.toDebt() }
        repository.replaceAll(cats, txs, budgets, debts)
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

    private fun CategoryEntity.toJson() = JSONObject().apply {
        put("id", id); put("name", name); put("key", key ?: JSONObject.NULL)
        put("icon", icon); put("color", color); put("isIncome", isIncome); put("sortOrder", sortOrder)
    }

    private fun JSONObject.toCategory() = CategoryEntity(
        id = getLong("id"),
        name = optString("name"),
        key = if (isNull("key")) null else optString("key"),
        icon = optString("icon", "other"),
        color = getLong("color"),
        isIncome = getBoolean("isIncome"),
        sortOrder = optInt("sortOrder"),
    )

    private fun TransactionEntity.toJson() = JSONObject().apply {
        put("id", id); put("amount", amount); put("isIncome", isIncome); put("categoryId", categoryId)
        put("note", note); put("date", date); put("tags", tags)
        put("receiptPath", receiptPath ?: JSONObject.NULL); put("createdAt", createdAt)
    }

    private fun JSONObject.toTransaction() = TransactionEntity(
        id = getLong("id"),
        amount = getLong("amount"),
        isIncome = getBoolean("isIncome"),
        categoryId = getLong("categoryId"),
        note = optString("note"),
        date = getLong("date"),
        tags = optString("tags"),
        receiptPath = if (isNull("receiptPath")) null else optString("receiptPath"),
        createdAt = optLong("createdAt", System.currentTimeMillis()),
    )

    private fun BudgetEntity.toJson() = JSONObject().apply {
        put("id", id); put("categoryId", categoryId ?: JSONObject.NULL); put("limitAmount", limitAmount)
    }

    private fun JSONObject.toBudget() = BudgetEntity(
        id = getLong("id"),
        categoryId = if (isNull("categoryId")) null else getLong("categoryId"),
        limitAmount = getLong("limitAmount"),
    )

    private fun DebtEntity.toJson() = JSONObject().apply {
        put("id", id); put("person", person); put("amount", amount); put("returned", returned)
        put("givenAt", givenAt); put("note", note); put("closedAt", closedAt ?: JSONObject.NULL)
        put("createdAt", createdAt)
    }

    private fun JSONObject.toDebt() = DebtEntity(
        id = getLong("id"),
        person = optString("person"),
        amount = getLong("amount"),
        returned = optLong("returned"),
        givenAt = getLong("givenAt"),
        note = optString("note"),
        closedAt = if (isNull("closedAt")) null else optLong("closedAt"),
        createdAt = optLong("createdAt", System.currentTimeMillis()),
    )
}
