package uz.hamyon.app.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringArrayResource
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
import uz.hamyon.app.data.db.CategoryEntity
import uz.hamyon.app.domain.Money
import uz.hamyon.app.domain.Months
import uz.hamyon.app.ui.components.Card
import uz.hamyon.app.ui.components.CategoryBadge
import uz.hamyon.app.ui.components.EmptyState
import uz.hamyon.app.ui.components.MonthSwitcher
import uz.hamyon.app.ui.components.ProgressBar
import uz.hamyon.app.ui.components.SectionTitle
import uz.hamyon.app.ui.components.categoryName
import uz.hamyon.app.ui.components.money
import uz.hamyon.app.ui.theme.Hamyon
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class CategoryShare(val category: CategoryEntity?, val amount: Long, val fraction: Float)

data class StatsState(
    val month: YearMonth = YearMonth.now(),
    val totalExpense: Long = 0,
    val totalIncome: Long = 0,
    val avgPerDay: Long = 0,
    val shares: List<CategoryShare> = emptyList(),
    val lastMonths: List<Pair<YearMonth, Long>> = emptyList(),
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatsViewModel @Inject constructor(repo: HamyonRepository) : ViewModel() {
    val month = MutableStateFlow(YearMonth.now())

    val state: StateFlow<StatsState> = month.flatMapLatest { ym ->
        val first = ym.minusMonths(5)
        combine(
            repo.transactionsIn(ym),
            repo.transactionsBetween(Months.startMillis(first), Months.endMillis(ym)),
        ) { txs, range ->
            val expenses = txs.filter { !it.tx.isIncome }
            val total = expenses.sumOf { it.tx.amount }
            val shares = expenses.groupBy { it.tx.categoryId }
                .map { (_, list) ->
                    val sum = list.sumOf { it.tx.amount }
                    CategoryShare(list.first().category, sum, if (total > 0) sum.toFloat() / total else 0f)
                }
                .sortedByDescending { it.amount }
            val today = LocalDate.now()
            val days = if (ym == YearMonth.from(today)) today.dayOfMonth else ym.lengthOfMonth()
            val byMonth = range.filter { !it.isIncome }.groupBy { Months.yearMonth(it.date) }
                .mapValues { (_, v) -> v.sumOf { it.amount } }
            StatsState(
                month = ym,
                totalExpense = total,
                totalIncome = txs.filter { it.tx.isIncome }.sumOf { it.tx.amount },
                avgPerDay = if (days > 0) total / days else 0,
                shares = shares,
                lastMonths = (0..5).map { first.plusMonths(it.toLong()) }.map { it to (byMonth[it] ?: 0L) },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StatsState())
}

@Composable
fun StatsScreen(contentPadding: PaddingValues, vm: StatsViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val c = Hamyon.colors
    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 20.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.nav_stats), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            }
            MonthSwitcher(s.month, onChange = { vm.month.value = it }, modifier = Modifier.padding(start = 8.dp))
        }
        item {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(Modifier.weight(1f), padding = 14.dp) {
                    Text(stringResource(R.string.total_expense), fontSize = 12.sp, color = c.muted)
                    Text(Money.group(s.totalExpense), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                }
                Card(Modifier.weight(1f), padding = 14.dp) {
                    Text(stringResource(R.string.avg_per_day), fontSize = 12.sp, color = c.muted)
                    Text(Money.group(s.avgPerDay), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        item { SectionTitle(stringResource(R.string.stats_by_category)) }
        if (s.shares.isEmpty()) {
            item { EmptyState(stringResource(R.string.stats_empty)) }
        } else {
            item {
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Donut(s.shares, Modifier.size(200.dp), track = c.chip)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.expense), fontSize = 12.sp, color = c.muted)
                        Text(Money.group(s.totalExpense), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        Text(stringResource(R.string.currency), fontSize = 12.sp, color = c.muted)
                    }
                }
            }
            items(s.shares, key = { it.category?.id ?: -1L }) { share ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CategoryBadge(share.category, size = 38.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(categoryName(share.category), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(money(share.amount), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ProgressBar(share.fraction, Color(share.category?.color ?: 0xFF7A8494), Modifier.weight(1f), height = 6.dp)
                            Text("${(share.fraction * 100).toInt()}%", fontSize = 12.sp, color = c.muted)
                        }
                    }
                }
            }
        }
        item { SectionTitle(stringResource(R.string.stats_last_months)) }
        item { MonthBars(s.lastMonths, s.month) }
    }
}

@Composable
private fun Donut(shares: List<CategoryShare>, modifier: Modifier, track: Color) {
    Canvas(modifier) {
        val stroke = 26.dp.toPx()
        val inset = stroke / 2
        val arcSize = Size(size.width - stroke, size.height - stroke)
        drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
        var start = -90f
        val gap = if (shares.size > 1) 1.5f else 0f
        shares.forEach { s ->
            val sweep = 360f * s.fraction
            if (sweep > gap) {
                drawArc(
                    Color(s.category?.color ?: 0xFF7A8494),
                    start + gap / 2,
                    sweep - gap,
                    false,
                    Offset(inset, inset),
                    arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Butt),
                )
            }
            start += sweep
        }
    }
}

@Composable
private fun MonthBars(data: List<Pair<YearMonth, Long>>, selected: YearMonth) {
    val c = Hamyon.colors
    val months = stringArrayResource(R.array.months)
    val max = (data.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(1L)
    Card(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().height(160.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom,
        ) {
            data.forEach { (ym, v) ->
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Text(compact(v), fontSize = 10.sp, color = c.muted, maxLines = 1)
                    Box(
                        Modifier
                            .padding(top = 4.dp)
                            .size(width = 22.dp, height = (110f * v / max).coerceAtLeast(3f).dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (ym == selected) c.accent else c.accent.copy(alpha = 0.35f)),
                    )
                    Text(
                        months[ym.monthValue - 1].take(3),
                        fontSize = 11.sp,
                        color = if (ym == selected) c.fg else c.muted,
                        fontWeight = if (ym == selected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

/** 1 250 000 -> 1.3M, 186 400 -> 186K */
private fun compact(v: Long): String = when {
    v >= 1_000_000 -> String.format(java.util.Locale.US, "%.1fM", v / 1_000_000.0)
    v >= 1_000 -> "${v / 1000}K"
    v == 0L -> ""
    else -> v.toString()
}
