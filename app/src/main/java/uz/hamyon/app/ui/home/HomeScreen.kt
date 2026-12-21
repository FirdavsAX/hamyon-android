package uz.hamyon.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import uz.hamyon.app.R
import uz.hamyon.app.data.HamyonRepository
import uz.hamyon.app.data.TxItem
import uz.hamyon.app.domain.BudgetCalculator
import uz.hamyon.app.domain.BudgetProgress
import uz.hamyon.app.domain.DebtSummary
import uz.hamyon.app.domain.Money
import uz.hamyon.app.ui.components.BudgetSummary
import uz.hamyon.app.ui.components.Card
import uz.hamyon.app.ui.components.DayHeader
import uz.hamyon.app.ui.components.EmptyState
import uz.hamyon.app.ui.components.MonthSwitcher
import uz.hamyon.app.ui.components.SectionTitle
import uz.hamyon.app.ui.components.TransactionRow
import uz.hamyon.app.ui.components.groupByDay
import uz.hamyon.app.ui.components.money
import uz.hamyon.app.ui.theme.AmountStyle
import uz.hamyon.app.ui.theme.Hamyon
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class HomeState(
    val month: YearMonth = YearMonth.now(),
    val income: Long = 0,
    val expense: Long = 0,
    val budget: BudgetProgress? = null,
    val recent: List<TxItem> = emptyList(),
    val debts: DebtSummary = DebtSummary(0, 0, 0),
) {
    val balance: Long get() = income - expense
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(repo: HamyonRepository) : ViewModel() {
    val month = MutableStateFlow(YearMonth.now())

    val state: StateFlow<HomeState> = month.flatMapLatest { ym ->
        combine(repo.transactionsIn(ym), repo.budgets, repo.debts) { txs, budgets, debts ->
            val income = txs.filter { it.tx.isIncome }.sumOf { it.tx.amount }
            val expense = txs.filter { !it.tx.isIncome }.sumOf { it.tx.amount }
            val overall = budgets.firstOrNull { it.categoryId == null }
            val today = LocalDate.now()
            val daysLeft = if (ym == YearMonth.from(today)) BudgetCalculator.daysLeftInMonth(today) else 0
            HomeState(
                month = ym,
                income = income,
                expense = expense,
                budget = overall?.let { BudgetCalculator.progress(it.limitAmount, expense, daysLeft) },
                recent = txs.take(8),
                debts = DebtSummary.of(debts),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeState())
}

@Composable
fun HomeScreen(
    contentPadding: PaddingValues,
    onOpenSettings: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
    onOpenDebts: () -> Unit,
    vm: HomeViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val c = Hamyon.colors
    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.app_name),
                        fontSize = 13.sp,
                        color = c.muted,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                    MonthSwitcher(s.month, onChange = { vm.month.value = it })
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.card)
                        .border(1.dp, c.line, RoundedCornerShape(14.dp)),
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.settings_title), tint = c.muted)
                }
            }
        }
        item {
            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(c.accent)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.month_balance), color = c.onAccent.copy(alpha = .85f), fontSize = 13.sp)
                    Text(
                        (if (s.balance < 0) "−" else "") + money(s.balance),
                        style = AmountStyle,
                        color = c.onAccent,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MiniStat(stringResource(R.string.income), "+" + Money.group(s.income), Modifier.weight(1f))
                    MiniStat(stringResource(R.string.expense), "−" + Money.group(s.expense), Modifier.weight(1f))
                }
            }
        }
        s.budget?.let { b ->
            item {
                Card(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), onClick = onOpenBudgets, padding = 14.dp) {
                    BudgetSummary(b)
                }
            }
        }
        item {
            Card(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), onClick = onOpenDebts, padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.accentBg),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Handshake, null, tint = c.accent, modifier = Modifier.size(22.dp)) }
                    Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.debts_title), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (s.debts.openCount > 0) {
                                stringResource(R.string.debts_open_count, s.debts.openCount)
                            } else {
                                stringResource(R.string.debts_none_short)
                            },
                            fontSize = 12.sp,
                            color = c.muted,
                        )
                    }
                    if (s.debts.outstanding > 0) {
                        Text(money(s.debts.outstanding), fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.muted)
                }
            }
        }
        item {
            SectionTitle(stringResource(R.string.recent)) {
                TextButton(onClick = onOpenHistory) { Text(stringResource(R.string.see_all), fontWeight = FontWeight.SemiBold) }
            }
        }
        if (s.recent.isEmpty()) {
            item { EmptyState(stringResource(R.string.no_transactions)) }
        }
        groupByDay(s.recent).forEach { (date, items) ->
            item(key = "d$date") { DayHeader(date, items.filter { !it.tx.isIncome }.sumOf { it.tx.amount }) }
            items(items, key = { it.tx.id }) { t -> TransactionRow(t) { onOpenTransaction(t.tx.id) } }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier) {
    val c = Hamyon.colors
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, fontSize = 12.sp, color = c.onAccent.copy(alpha = .85f))
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.onAccent, maxLines = 1)
        }
    }
}
