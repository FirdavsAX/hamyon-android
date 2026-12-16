package uz.hamyon.app.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import uz.hamyon.app.MainActivity
import uz.hamyon.app.R
import uz.hamyon.app.data.HamyonRepository
import uz.hamyon.app.data.WidgetSnapshot
import uz.hamyon.app.domain.BudgetCalculator
import uz.hamyon.app.domain.BudgetStatus
import uz.hamyon.app.domain.Money
import uz.hamyon.app.ui.theme.DarkColors
import uz.hamyon.app.ui.theme.HamyonColors
import uz.hamyon.app.ui.theme.LightColors
import java.time.LocalDate

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun repository(): HamyonRepository
}

object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        runCatching { SmallWidget().updateAll(context) }
        runCatching { WideWidget().updateAll(context) }
    }
}

private suspend fun loadSnapshot(context: Context): WidgetSnapshot =
    EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
        .repository()
        .widgetSnapshot()

private fun colorsFor(context: Context): HamyonColors {
    val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    return if (night) DarkColors else LightColors
}

private fun statusColor(c: HamyonColors, status: BudgetStatus): Color = when (status) {
    BudgetStatus.OK -> c.accent
    BudgetStatus.WARNING -> c.warn
    BudgetStatus.EXCEEDED -> c.bad
}

private fun openApp(context: Context) = actionStartActivity(
    Intent(context, MainActivity::class.java).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
)

private fun addAction(context: Context) = actionStartActivity(
    Intent(context, MainActivity::class.java)
        .setAction(MainActivity.ACTION_ADD)
        .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
)

/** 2x2: this month's spending and the overall budget bar. */
class SmallWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = loadSnapshot(context)
        provideContent { SmallContent(snap) }
    }

    @Composable
    private fun SmallContent(s: WidgetSnapshot) {
        val context = LocalContext.current
        val c = colorsFor(context)
        val currency = context.getString(R.string.currency)
        Column(
            GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .cornerRadius(22.dp)
                .background(c.card)
                .padding(14.dp)
                .clickable(openApp(context)),
        ) {
            Text(
                context.getString(R.string.widget_month_expense),
                style = TextStyle(color = ColorProvider(c.muted), fontSize = 12.sp, fontWeight = FontWeight.Medium),
            )
            Spacer(GlanceModifier.height(4.dp))
            Text(
                Money.group(s.expense),
                style = TextStyle(color = ColorProvider(c.fg), fontSize = 22.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            Text(currency, style = TextStyle(color = ColorProvider(c.muted), fontSize = 12.sp))
            Spacer(GlanceModifier.defaultWeight())
            val limit = s.budgetLimit
            if (limit != null && limit > 0) {
                val p = BudgetCalculator.progress(limit, s.expense, LocalDate.now())
                LinearProgressIndicator(
                    progress = p.barFraction,
                    modifier = GlanceModifier.fillMaxWidth().height(8.dp),
                    color = ColorProvider(statusColor(c, p.status)),
                    backgroundColor = ColorProvider(c.chip),
                )
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    "${p.percent}% · ${context.getString(R.string.left_amount, Money.group(p.remaining.coerceAtLeast(0)))}",
                    style = TextStyle(color = ColorProvider(statusColor(c, p.status)), fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                )
            } else {
                Text(
                    context.getString(R.string.widget_no_budget),
                    style = TextStyle(color = ColorProvider(c.muted), fontSize = 11.sp),
                )
            }
        }
    }
}

/** 4x2: balance, income/expense and a quick add button. */
class WideWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = loadSnapshot(context)
        provideContent { WideContent(snap) }
    }

    @Composable
    private fun WideContent(s: WidgetSnapshot) {
        val context = LocalContext.current
        val c = colorsFor(context)
        val currency = context.getString(R.string.currency)
        Column(
            GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .cornerRadius(22.dp)
                .background(c.accent)
                .padding(16.dp)
                .clickable(openApp(context)),
        ) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(GlanceModifier.defaultWeight()) {
                    Text(
                        context.getString(R.string.month_balance),
                        style = TextStyle(color = ColorProvider(c.onAccent), fontSize = 12.sp),
                    )
                    Text(
                        (if (s.balance < 0) "−" else "") + Money.format(s.balance, currency),
                        style = TextStyle(color = ColorProvider(c.onAccent), fontSize = 22.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }
                Box(
                    GlanceModifier
                        .size(44.dp)
                        .cornerRadius(14.dp)
                        .background(c.onAccent)
                        .clickable(addAction(context)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+", style = TextStyle(color = ColorProvider(c.accent), fontSize = 26.sp, fontWeight = FontWeight.Bold))
                }
            }
            Spacer(GlanceModifier.defaultWeight())
            Row(GlanceModifier.fillMaxWidth()) {
                Stat(context.getString(R.string.income), "+" + Money.group(s.income), c, GlanceModifier.defaultWeight())
                Spacer(GlanceModifier.width(8.dp))
                Stat(context.getString(R.string.expense), "−" + Money.group(s.expense), c, GlanceModifier.defaultWeight())
            }
            val limit = s.budgetLimit
            if (limit != null && limit > 0) {
                val p = BudgetCalculator.progress(limit, s.expense, LocalDate.now())
                Spacer(GlanceModifier.height(8.dp))
                LinearProgressIndicator(
                    progress = p.barFraction,
                    modifier = GlanceModifier.fillMaxWidth().height(6.dp),
                    color = ColorProvider(if (p.status == BudgetStatus.OK) c.onAccent else statusColor(DarkColors, p.status)),
                    backgroundColor = ColorProvider(c.onAccent.copy(alpha = 0.25f)),
                )
            }
        }
    }

    @Composable
    private fun Stat(label: String, value: String, c: HamyonColors, modifier: GlanceModifier) {
        Column(
            modifier
                .cornerRadius(12.dp)
                .background(c.onAccent.copy(alpha = 0.16f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Text(label, style = TextStyle(color = ColorProvider(c.onAccent), fontSize = 11.sp))
            Text(value, style = TextStyle(color = ColorProvider(c.onAccent), fontSize = 14.sp, fontWeight = FontWeight.Bold), maxLines = 1)
        }
    }
}

class SmallWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmallWidget()
}

class WideWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WideWidget()
}
