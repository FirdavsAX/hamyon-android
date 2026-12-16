package uz.hamyon.app.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.hamyon.app.R
import uz.hamyon.app.data.HamyonRepository
import uz.hamyon.app.data.TxItem
import uz.hamyon.app.domain.Money
import uz.hamyon.app.domain.Months
import uz.hamyon.app.ui.components.Card
import uz.hamyon.app.ui.components.CategoryBadge
import uz.hamyon.app.ui.components.ReceiptImage
import uz.hamyon.app.ui.components.TagChip
import uz.hamyon.app.ui.components.categoryName
import uz.hamyon.app.ui.components.dayLabel
import uz.hamyon.app.ui.components.money
import uz.hamyon.app.ui.theme.AmountStyle
import uz.hamyon.app.ui.theme.Hamyon
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class DetailViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repo: HamyonRepository,
) : ViewModel() {
    private val id: Long = savedState.get<Long>("id") ?: 0L
    val item: StateFlow<TxItem?> = repo.transaction(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun delete(onDone: () -> Unit) {
        val tx = item.value?.tx ?: return
        viewModelScope.launch {
            repo.deleteTransaction(tx)
            repo.deleteReceiptFile(tx.receiptPath)
            onDone()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(onBack: () -> Unit, onEdit: (Long) -> Unit, vm: DetailViewModel = hiltViewModel()) {
    val item by vm.item.collectAsStateWithLifecycle()
    val c = Hamyon.colors
    var confirmDelete by remember { mutableStateOf(false) }
    var fullReceipt by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(c.bg).navigationBarsPadding()) {
        TopAppBar(
            title = { Text(stringResource(R.string.details)) },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
            },
            actions = {
                item?.let { t ->
                    IconButton(onClick = { onEdit(t.tx.id) }) { Icon(Icons.Rounded.Edit, stringResource(R.string.edit)) }
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Rounded.Delete, stringResource(R.string.delete)) }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = c.bg),
        )
        val t = item ?: return@Column
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoryBadge(t.category, size = 64.dp)
                Text(
                    (if (t.tx.isIncome) "+" else "−") + money(t.tx.amount),
                    style = AmountStyle,
                    color = if (t.tx.isIncome) c.income else c.fg,
                )
                Text(t.tx.note.ifBlank { categoryName(t.category) }, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Card {
                val dt = Months.toDate(t.tx.date)
                val time = java.time.Instant.ofEpochMilli(t.tx.date).atZone(java.time.ZoneId.systemDefault())
                    .toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))
                InfoRow(stringResource(R.string.category), categoryName(t.category))
                HorizontalDivider(color = c.line, modifier = Modifier.padding(vertical = 10.dp))
                InfoRow(stringResource(R.string.date), "${dayLabel(dt)}, $time")
                HorizontalDivider(color = c.line, modifier = Modifier.padding(vertical = 10.dp))
                InfoRow(stringResource(if (t.tx.isIncome) R.string.income else R.string.expense), Money.group(t.tx.amount))
                if (t.tags.isNotEmpty()) {
                    HorizontalDivider(color = c.line, modifier = Modifier.padding(vertical = 10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        t.tags.forEach { TagChip(it) }
                    }
                }
            }
            t.tx.receiptPath?.let { path ->
                Text(stringResource(R.string.receipt), fontWeight = FontWeight.SemiBold)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.chip)
                        .clickable { fullReceipt = true },
                ) {
                    ReceiptImage(path, Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
                }
            }
        }
        if (fullReceipt) {
            t.tx.receiptPath?.let { path ->
                Dialog(onDismissRequest = { fullReceipt = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(androidx.compose.ui.graphics.Color.Black)
                            .clickable { fullReceipt = false },
                        contentAlignment = Alignment.Center,
                    ) {
                        ReceiptImage(path, Modifier.fillMaxWidth(), maxSize = 2400, contentScale = ContentScale.Fit)
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.delete(onBack) }) {
                    Text(stringResource(R.string.delete), color = c.bad)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Hamyon.colors.muted, fontSize = 14.sp)
        Text(value, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}
