package uz.hamyon.app.ui.budgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.hamyon.app.R
import uz.hamyon.app.data.HamyonRepository
import uz.hamyon.app.data.db.CategoryEntity
import uz.hamyon.app.domain.BudgetCalculator
import uz.hamyon.app.domain.BudgetProgress
import uz.hamyon.app.domain.Money
import uz.hamyon.app.ui.components.BudgetSummary
import uz.hamyon.app.ui.components.Card
import uz.hamyon.app.ui.components.CategoryBadge
import uz.hamyon.app.ui.components.EmptyState
import uz.hamyon.app.ui.components.ProgressBar
import uz.hamyon.app.ui.components.SectionTitle
import uz.hamyon.app.ui.components.StatusPill
import uz.hamyon.app.ui.components.budgetColor
import uz.hamyon.app.ui.components.categoryName
import uz.hamyon.app.ui.components.money
import uz.hamyon.app.ui.theme.Hamyon
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class CategoryBudget(val category: CategoryEntity, val progress: BudgetProgress)

data class BudgetsState(
    val overall: BudgetProgress? = null,
    val perCategory: List<CategoryBudget> = emptyList(),
    val expenseCategories: List<CategoryEntity> = emptyList(),
)

@HiltViewModel
class BudgetsViewModel @Inject constructor(private val repo: HamyonRepository) : ViewModel() {
    val state: StateFlow<BudgetsState> = combine(
        repo.transactionsIn(YearMonth.now()),
        repo.budgets,
        repo.categories,
    ) { txs, budgets, cats ->
        val today = LocalDate.now()
        val daysLeft = BudgetCalculator.daysLeftInMonth(today)
        val expenses = txs.filter { !it.tx.isIncome }
        val totalSpent = expenses.sumOf { it.tx.amount }
        val spentByCat = BudgetCalculator.spentByCategory(expenses.map { it.tx.categoryId to it.tx.amount })
        val byId = cats.associateBy { it.id }
        BudgetsState(
            overall = budgets.firstOrNull { it.categoryId == null }
                ?.let { BudgetCalculator.progress(it.limitAmount, totalSpent, daysLeft) },
            perCategory = budgets.mapNotNull { b ->
                val cat = b.categoryId?.let { byId[it] } ?: return@mapNotNull null
                CategoryBudget(cat, BudgetCalculator.progress(b.limitAmount, spentByCat[cat.id] ?: 0L, daysLeft))
            }.sortedByDescending { it.progress.ratio },
            expenseCategories = cats.filter { !it.isIncome },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BudgetsState())

    fun setBudget(categoryId: Long?, limit: Long) = viewModelScope.launch { repo.setBudget(categoryId, limit) }
}

/** null target = overall budget. */
private data class BudgetEdit(val categoryId: Long?, val current: Long, val choosable: Boolean)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetsScreen(contentPadding: PaddingValues, vm: BudgetsViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val c = Hamyon.colors
    var edit by remember { mutableStateOf<BudgetEdit?>(null) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item {
            Text(
                stringResource(R.string.budgets_title),
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 12.dp),
            )
        }
        item {
            val o = s.overall
            if (o != null) {
                Card(
                    Modifier.padding(horizontal = 16.dp),
                    onClick = { edit = BudgetEdit(null, o.limit, false) },
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.budget_overall), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        StatusPill(o.status)
                    }
                    Text(
                        stringResource(R.string.daily_allowance, money(o.dailyAllowance)),
                        fontSize = 12.sp,
                        color = c.muted,
                        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
                    )
                    BudgetSummary(o)
                }
            } else {
                FilledTonalButton(
                    onClick = { edit = BudgetEdit(null, 0, false) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                ) {
                    Icon(Icons.Rounded.Add, null)
                    Text("  " + stringResource(R.string.budget_set_overall))
                }
            }
        }
        item {
            SectionTitle(stringResource(R.string.stats_by_category)) {
                TextButton(onClick = { edit = BudgetEdit(null, 0, true) }) {
                    Icon(Icons.Rounded.Add, null)
                    Text(stringResource(R.string.budget_add))
                }
            }
        }
        if (s.perCategory.isEmpty()) {
            item { EmptyState(stringResource(R.string.budget_none)) }
        }
        items(s.perCategory, key = { it.category.id }) { b ->
            val p = b.progress
            Card(
                Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                onClick = { edit = BudgetEdit(b.category.id, p.limit, false) },
                padding = 14.dp,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CategoryBadge(b.category, size = 38.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(categoryName(b.category), fontWeight = FontWeight.SemiBold)
                        Text(
                            stringResource(R.string.budget_of, Money.group(p.spent), Money.group(p.limit)),
                            fontSize = 12.sp,
                            color = c.muted,
                        )
                    }
                    Text("${p.percent}%", fontWeight = FontWeight.Bold, color = budgetColor(p.status))
                }
                ProgressBar(p.barFraction, budgetColor(p.status), Modifier.padding(top = 10.dp), height = 8.dp)
            }
        }
    }

    edit?.let { e ->
        var limit by remember(e) { mutableStateOf(if (e.current > 0) Money.group(e.current) else "") }
        var categoryId by remember(e) { mutableStateOf(e.categoryId) }
        val taken = s.perCategory.map { it.category.id }.toSet()
        AlertDialog(
            onDismissRequest = { edit = null },
            title = {
                Text(
                    when {
                        e.choosable -> stringResource(R.string.budget_add)
                        e.categoryId == null -> stringResource(R.string.budget_overall)
                        else -> categoryName(s.expenseCategories.firstOrNull { it.id == e.categoryId })
                    },
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (e.choosable) {
                        Text(stringResource(R.string.category), fontSize = 13.sp, color = c.muted)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            s.expenseCategories.filter { it.id !in taken }.forEach { cat ->
                                FilterChip(
                                    selected = categoryId == cat.id,
                                    onClick = { categoryId = cat.id },
                                    label = { Text(categoryName(cat)) },
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = limit,
                        onValueChange = { limit = Money.formatInput(it) },
                        label = { Text(stringResource(R.string.budget_limit)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = (Money.parse(limit) ?: 0) > 0 && (!e.choosable || categoryId != null),
                    onClick = {
                        vm.setBudget(categoryId, Money.parse(limit) ?: 0)
                        edit = null
                    },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                Row {
                    if (!e.choosable && e.current > 0) {
                        TextButton(onClick = { vm.setBudget(e.categoryId, 0); edit = null }) {
                            Text(stringResource(R.string.delete), color = c.bad)
                        }
                    }
                    TextButton(onClick = { edit = null }) { Text(stringResource(R.string.cancel)) }
                }
            },
        )
    }
}

