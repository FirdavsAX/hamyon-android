package uz.hamyon.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.hamyon.app.R
import uz.hamyon.app.data.CategoryNames
import uz.hamyon.app.data.TxItem
import uz.hamyon.app.data.db.CategoryEntity
import uz.hamyon.app.domain.BudgetProgress
import uz.hamyon.app.domain.BudgetStatus
import uz.hamyon.app.domain.Money
import uz.hamyon.app.domain.Months
import uz.hamyon.app.ui.theme.Hamyon
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun money(amount: Long): String = Money.format(amount, stringResource(R.string.currency))

@Composable
fun categoryName(category: CategoryEntity?): String = CategoryNames.resolve(LocalContext.current, category)

@Composable
fun monthLabel(ym: YearMonth): String {
    val months = stringArrayResource(R.array.months)
    return "${months[ym.monthValue - 1]} ${ym.year}"
}

@Composable
fun dayLabel(date: LocalDate): String {
    val today = LocalDate.now()
    val months = stringArrayResource(R.array.months)
    val base = "${date.dayOfMonth} ${months[date.monthValue - 1].lowercase()}" +
        if (date.year != today.year) " ${date.year}" else ""
    return when (date) {
        today -> "${stringResource(R.string.today)} · $base"
        today.minusDays(1) -> "${stringResource(R.string.yesterday)} · $base"
        else -> base
    }
}

@Composable
fun budgetColor(status: BudgetStatus): Color = when (status) {
    BudgetStatus.OK -> Hamyon.colors.accent
    BudgetStatus.WARNING -> Hamyon.colors.warn
    BudgetStatus.EXCEEDED -> Hamyon.colors.bad
}

@Composable
fun Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Hamyon.colors.card)
            .border(1.dp, Hamyon.colors.line, shape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(padding),
        content = content,
    )
}

@Composable
fun CategoryBadge(category: CategoryEntity?, size: Dp = 42.dp) {
    val color = Color(category?.color ?: 0xFF7A8494)
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.31f))
            .background(color.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            CategoryIcons.get(category?.icon),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

@Composable
fun TagChip(tag: String) {
    Text(
        "#$tag",
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = Hamyon.colors.fg,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Hamyon.colors.chip)
            .padding(horizontal = 7.dp, vertical = 1.dp),
        maxLines = 1,
    )
}

@Composable
fun TransactionRow(item: TxItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CategoryBadge(item.category)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val name = categoryName(item.category)
            Text(
                item.tx.note.ifBlank { name },
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = Hamyon.colors.fg,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(name, fontSize = 12.sp, color = Hamyon.colors.muted, maxLines = 1)
                item.tags.take(2).forEach { TagChip(it) }
                if (item.tx.receiptPath != null) {
                    Icon(
                        Icons.Rounded.PhotoCamera,
                        contentDescription = stringResource(R.string.receipt_attached),
                        tint = Hamyon.colors.muted,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        Text(
            Money.signed(item.tx.amount, item.tx.isIncome),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (item.tx.isIncome) Hamyon.colors.income else Hamyon.colors.fg,
            maxLines = 1,
        )
    }
}

@Composable
fun DayHeader(date: LocalDate, expenseTotal: Long) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(dayLabel(date), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Hamyon.colors.muted)
        if (expenseTotal > 0) {
            Text(
                "−" + money(expenseTotal),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Hamyon.colors.muted,
            )
        }
    }
}

/** Groups items by local day, keeping order (newest first). */
fun groupByDay(items: List<TxItem>): List<Pair<LocalDate, List<TxItem>>> =
    items.groupBy { Months.toDate(it.tx.date) }.toList()

@Composable
fun ProgressBar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 10.dp) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(99.dp))
            .background(Hamyon.colors.chip),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(height)
                .clip(RoundedCornerShape(99.dp))
                .background(color),
        )
    }
}

@Composable
fun StatusPill(status: BudgetStatus) {
    val (text, fg, bg) = when (status) {
        BudgetStatus.OK -> Triple(stringResource(R.string.budget_ok), Hamyon.colors.accent, Hamyon.colors.accentBg)
        BudgetStatus.WARNING -> Triple(stringResource(R.string.budget_warning), Hamyon.colors.warn, Hamyon.colors.warnBg)
        BudgetStatus.EXCEEDED -> Triple(stringResource(R.string.budget_exceeded), Hamyon.colors.bad, Hamyon.colors.badBg)
    }
    Text(
        text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = fg,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
fun BudgetSummary(progress: BudgetProgress) {
    val color = budgetColor(progress.status)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.monthly_budget), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(R.string.budget_of, Money.group(progress.spent), Money.group(progress.limit)),
                fontSize = 13.sp,
                color = Hamyon.colors.muted,
            )
        }
        ProgressBar(progress.barFraction, color)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                stringResource(R.string.spent_percent, progress.percent),
                fontSize = 12.sp,
                color = if (progress.status == uz.hamyon.app.domain.BudgetStatus.OK) Hamyon.colors.muted else color,
                fontWeight = FontWeight.SemiBold,
            )
            val left = if (progress.remaining >= 0) {
                stringResource(R.string.left_amount, money(progress.remaining))
            } else {
                stringResource(R.string.over_amount, money(-progress.remaining))
            }
            Text(
                "$left · ${stringResource(R.string.days_left, progress.daysLeft)}",
                fontSize = 12.sp,
                color = Hamyon.colors.muted,
            )
        }
    }
}

@Composable
fun MonthSwitcher(month: YearMonth, onChange: (YearMonth) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onChange(month.minusMonths(1)) }) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
        }
        Text(
            monthLabel(month),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.width(150.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        IconButton(onClick = { onChange(month.plusMonths(1)) }, enabled = month < YearMonth.now()) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, color = Hamyon.colors.muted, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun VSpace(h: Dp) = Spacer(Modifier.height(h))
