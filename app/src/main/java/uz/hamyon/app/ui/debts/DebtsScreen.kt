package uz.hamyon.app.ui.debts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.hamyon.app.R
import uz.hamyon.app.data.HamyonRepository
import uz.hamyon.app.data.db.DebtEntity
import uz.hamyon.app.domain.DebtSummary
import uz.hamyon.app.domain.Money
import uz.hamyon.app.ui.components.EmptyState
import uz.hamyon.app.ui.components.ProgressBar
import uz.hamyon.app.ui.components.SectionTitle
import uz.hamyon.app.ui.components.money
import uz.hamyon.app.ui.theme.AmountStyle
import uz.hamyon.app.ui.theme.Hamyon
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

data class DebtsState(
    val open: List<DebtEntity> = emptyList(),
    val closed: List<DebtEntity> = emptyList(),
    val summary: DebtSummary = DebtSummary(0, 0, 0),
)

@HiltViewModel
class DebtsViewModel @Inject constructor(private val repo: HamyonRepository) : ViewModel() {
    val state: StateFlow<DebtsState> = repo.debts.map { all ->
        DebtsState(
            open = all.filter { !it.isClosed },
            closed = all.filter { it.isClosed },
            summary = DebtSummary.of(all),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DebtsState())

    fun addReturn(id: Long, amount: Long) = viewModelScope.launch { repo.addDebtReturn(id, amount) }
    fun markReturned(id: Long) = viewModelScope.launch { repo.markDebtReturned(id) }
    fun reopen(id: Long) = viewModelScope.launch { repo.reopenDebt(id) }
    fun delete(d: DebtEntity) = viewModelScope.launch { repo.deleteDebt(d) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    vm: DebtsViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val c = Hamyon.colors
    var selected by remember { mutableStateOf<DebtEntity?>(null) }
    var returning by remember { mutableStateOf<DebtEntity?>(null) }
    var deleting by remember { mutableStateOf<DebtEntity?>(null) }

    Scaffold(
        containerColor = c.bg,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.debts_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = c.bg),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                containerColor = c.accent,
                contentColor = c.onAccent,
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text(stringResource(R.string.debt_add)) },
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = 120.dp),
        ) {
            item { SummaryCard(s.summary) }
            if (s.open.isEmpty() && s.closed.isEmpty()) {
                item { EmptyState(stringResource(R.string.debts_empty)) }
            }
            if (s.open.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.debts_open)) }
                items(s.open, key = { it.id }) { d -> DebtRow(d) { selected = d } }
            }
            if (s.closed.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.debts_closed)) }
                items(s.closed, key = { it.id }) { d -> DebtRow(d) { selected = d } }
            }
        }
    }

    selected?.let { d ->
        DebtActionsDialog(
            debt = d,
            onDismiss = { selected = null },
            onFullReturn = { vm.markReturned(d.id); selected = null },
            onPartialReturn = { returning = d; selected = null },
            onReopen = { vm.reopen(d.id); selected = null },
            onEdit = { selected = null; onEdit(d.id) },
            onDelete = { deleting = d; selected = null },
        )
    }

    returning?.let { d ->
        PartialReturnDialog(
            debt = d,
            onDismiss = { returning = null },
            onConfirm = { amount -> vm.addReturn(d.id, amount); returning = null },
        )
    }

    deleting?.let { d ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.debt_delete_title)) },
            text = { Text(stringResource(R.string.debt_delete_text, d.person, money(d.amount))) },
            confirmButton = {
                TextButton(onClick = { vm.delete(d); deleting = null }) {
                    Text(stringResource(R.string.delete), color = c.bad)
                }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun SummaryCard(summary: DebtSummary) {
    val c = Hamyon.colors
    Column(
        Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(c.accent)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(stringResource(R.string.debts_outstanding), color = c.onAccent.copy(alpha = .85f), fontSize = 13.sp)
        Text(money(summary.outstanding), style = AmountStyle, color = c.onAccent)
        Text(
            stringResource(R.string.debts_open_count, summary.openCount),
            color = c.onAccent.copy(alpha = .85f),
            fontSize = 13.sp,
        )
    }
}

@Composable
fun DebtRow(d: DebtEntity, onClick: () -> Unit) {
    val c = Hamyon.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(if (d.isClosed) c.chip else c.accentBg),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                d.person.trim().take(1).uppercase().ifBlank { "?" },
                fontWeight = FontWeight.Bold,
                color = if (d.isClosed) c.muted else c.accent,
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                d.person,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = c.fg,
            )
            Text(
                debtDateTime(d.givenAt) + if (d.note.isNotBlank()) " · ${d.note}" else "",
                fontSize = 12.sp,
                color = c.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!d.isClosed && d.returned > 0) {
                ProgressBar(d.returned.toFloat() / d.amount, c.accent, height = 5.dp)
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                Money.group(if (d.isClosed) d.amount else d.remaining),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (d.isClosed) c.muted else c.fg,
                maxLines = 1,
            )
            val sub = when {
                d.isClosed -> stringResource(R.string.debt_returned_label)
                d.returned > 0 -> stringResource(R.string.debt_of_total, Money.group(d.amount))
                else -> null
            }
            if (sub != null) Text(sub, fontSize = 11.sp, color = c.muted, maxLines = 1)
        }
    }
}

@Composable
private fun DebtActionsDialog(
    debt: DebtEntity,
    onDismiss: () -> Unit,
    onFullReturn: () -> Unit,
    onPartialReturn: () -> Unit,
    onReopen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = Hamyon.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(debt.person) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.debt_given_on, debtDateTime(debt.givenAt)), color = c.muted, fontSize = 13.sp)
                Text(stringResource(R.string.debt_amount_line, money(debt.amount)), fontSize = 14.sp)
                if (debt.returned > 0) {
                    Text(stringResource(R.string.debt_returned_line, money(debt.returned)), fontSize = 14.sp)
                }
                if (!debt.isClosed) {
                    Text(
                        stringResource(R.string.debt_remaining_line, money(debt.remaining)),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    debt.closedAt?.let {
                        Text(stringResource(R.string.debt_closed_on, debtDateTime(it)), color = c.muted, fontSize = 13.sp)
                    }
                }
                if (debt.note.isNotBlank()) Text(debt.note, color = c.muted, fontSize = 13.sp)
                Column(Modifier.padding(top = 8.dp)) {
                    if (!debt.isClosed) {
                        TextButton(onClick = onFullReturn) { Text(stringResource(R.string.debt_mark_returned)) }
                        TextButton(onClick = onPartialReturn) { Text(stringResource(R.string.debt_partial_return)) }
                    } else {
                        TextButton(onClick = onReopen) { Text(stringResource(R.string.debt_reopen)) }
                    }
                    TextButton(onClick = onEdit) { Text(stringResource(R.string.edit)) }
                    TextButton(onClick = onDelete) { Text(stringResource(R.string.delete), color = c.bad) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
private fun PartialReturnDialog(debt: DebtEntity, onDismiss: () -> Unit, onConfirm: (Long) -> Unit) {
    var text by remember { mutableStateOf("") }
    val value = Money.parse(text)
    val valid = value != null && value > 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.debt_partial_return)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.debt_remaining_line, money(debt.remaining)), fontSize = 14.sp)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = Money.formatInput(it) },
                    label = { Text(stringResource(R.string.debt_return_amount)) },
                    suffix = { Text(stringResource(R.string.currency)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { value?.let(onConfirm) }, enabled = valid) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun debtDateTime(millis: Long): String {
    val dt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val months = androidx.compose.ui.res.stringArrayResource(R.array.months)
    val now = java.time.LocalDate.now()
    val date = dt.toLocalDate()
    val day = "${date.dayOfMonth} ${months[date.monthValue - 1].lowercase()}" +
        if (date.year != now.year) " ${date.year}" else ""
    return "$day, %02d:%02d".format(dt.hour, dt.minute)
}
