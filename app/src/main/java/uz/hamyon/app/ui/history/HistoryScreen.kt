package uz.hamyon.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.hamyon.app.R
import uz.hamyon.app.data.CategoryNames
import uz.hamyon.app.data.HamyonRepository
import uz.hamyon.app.data.TxItem
import uz.hamyon.app.data.db.CategoryEntity
import uz.hamyon.app.data.db.TransactionEntity
import uz.hamyon.app.ui.components.DayHeader
import uz.hamyon.app.ui.components.EmptyState
import uz.hamyon.app.ui.components.LocalSnackbar
import uz.hamyon.app.ui.components.TransactionRow
import uz.hamyon.app.ui.components.categoryName
import uz.hamyon.app.ui.components.groupByDay
import uz.hamyon.app.ui.theme.Hamyon
import javax.inject.Inject

enum class TypeFilter { ALL, EXPENSE, INCOME }

data class HistoryState(
    val items: List<TxItem> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val query: String = "",
    val type: TypeFilter = TypeFilter.ALL,
    val categoryId: Long? = null,
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repo: HamyonRepository,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
) : ViewModel() {
    val query = MutableStateFlow("")
    val type = MutableStateFlow(TypeFilter.ALL)
    val categoryId = MutableStateFlow<Long?>(null)

    val state: StateFlow<HistoryState> = combine(
        repo.transactions, repo.categories, query, type, categoryId,
    ) { all, cats, q, t, cat ->
        val needle = q.trim().lowercase()
        val filtered = all.filter { item ->
            (t == TypeFilter.ALL || (t == TypeFilter.INCOME) == item.tx.isIncome) &&
                (cat == null || item.tx.categoryId == cat) &&
                (
                    needle.isEmpty() ||
                        item.tx.note.lowercase().contains(needle) ||
                        item.tx.tags.contains(needle.removePrefix("#")) ||
                        CategoryNames.resolve(context, item.category).lowercase().contains(needle) ||
                        item.tx.amount.toString().contains(needle.filter { it.isDigit() }.ifEmpty { "\u0000" })
                    )
        }
        HistoryState(filtered, cats, q, t, cat)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistoryState())

    fun delete(tx: TransactionEntity) = viewModelScope.launch { repo.deleteTransaction(tx) }
    fun undo(tx: TransactionEntity) = viewModelScope.launch { repo.restoreTransaction(tx) }
    fun finalizeDelete(tx: TransactionEntity) = repo.deleteReceiptFile(tx.receiptPath)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    contentPadding: PaddingValues,
    onOpenTransaction: (Long) -> Unit,
    vm: HistoryViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val deletedMsg = stringResource(R.string.deleted)
    val undoLabel = stringResource(R.string.undo)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item {
            Text(
                stringResource(R.string.nav_history),
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp),
            )
        }
        item {
            OutlinedTextField(
                value = s.query,
                onValueChange = { vm.query.value = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text(stringResource(R.string.search)) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (s.query.isNotEmpty()) {
                        IconButton(onClick = { vm.query.value = "" }) { Icon(Icons.Rounded.Close, null) }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )
        }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = s.type == TypeFilter.ALL && s.categoryId == null,
                        onClick = { vm.type.value = TypeFilter.ALL; vm.categoryId.value = null },
                        label = { Text(stringResource(R.string.filter_all)) },
                    )
                }
                item {
                    FilterChip(
                        selected = s.type == TypeFilter.EXPENSE,
                        onClick = { vm.type.value = if (s.type == TypeFilter.EXPENSE) TypeFilter.ALL else TypeFilter.EXPENSE },
                        label = { Text(stringResource(R.string.expense)) },
                    )
                }
                item {
                    FilterChip(
                        selected = s.type == TypeFilter.INCOME,
                        onClick = { vm.type.value = if (s.type == TypeFilter.INCOME) TypeFilter.ALL else TypeFilter.INCOME },
                        label = { Text(stringResource(R.string.income)) },
                    )
                }
                items(s.categories, key = { "c${it.id}" }) { cat ->
                    FilterChip(
                        selected = s.categoryId == cat.id,
                        onClick = { vm.categoryId.value = if (s.categoryId == cat.id) null else cat.id },
                        label = { Text(categoryName(cat)) },
                    )
                }
            }
        }
        if (s.items.isEmpty()) {
            item { EmptyState(stringResource(R.string.no_transactions)) }
        }
        groupByDay(s.items).forEach { (date, dayItems) ->
            item(key = "d$date") { DayHeader(date, dayItems.filter { !it.tx.isIncome }.sumOf { it.tx.amount }) }
            items(dayItems, key = { it.tx.id }) { item ->
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.EndToStart || value == SwipeToDismissBoxValue.StartToEnd) {
                            val tx = item.tx
                            vm.delete(tx)
                            scope.launch {
                                val r = snackbar.showSnackbar(
                                    message = deletedMsg,
                                    actionLabel = undoLabel,
                                    withDismissAction = true,
                                    duration = SnackbarDuration.Long,
                                )
                                if (r == SnackbarResult.ActionPerformed) vm.undo(tx) else vm.finalizeDelete(tx)
                            }
                            true
                        } else {
                            false
                        }
                    },
                )
                SwipeToDismissBox(
                    state = dismissState,
                    modifier = Modifier.animateItem(),
                    backgroundContent = {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Hamyon.colors.badBg)
                                .padding(horizontal = 24.dp),
                            contentAlignment = if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                                Alignment.CenterStart
                            } else {
                                Alignment.CenterEnd
                            },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = Hamyon.colors.bad)
                                Text(stringResource(R.string.delete), color = Hamyon.colors.bad, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    },
                ) {
                    Box(Modifier.background(Hamyon.colors.bg)) {
                        TransactionRow(item) { onOpenTransaction(item.tx.id) }
                    }
                }
            }
        }
    }
}
