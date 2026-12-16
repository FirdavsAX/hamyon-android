package uz.hamyon.app.ui.edit

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.hamyon.app.R
import uz.hamyon.app.data.HamyonRepository
import uz.hamyon.app.data.ReceiptStore
import uz.hamyon.app.data.db.CategoryEntity
import uz.hamyon.app.data.db.TransactionEntity
import uz.hamyon.app.domain.Money
import uz.hamyon.app.domain.Months
import uz.hamyon.app.domain.Tags
import uz.hamyon.app.ui.components.CategoryBadge
import uz.hamyon.app.ui.components.ReceiptImage
import uz.hamyon.app.ui.components.categoryName
import uz.hamyon.app.ui.components.dayLabel
import uz.hamyon.app.ui.theme.AmountStyle
import uz.hamyon.app.ui.theme.Hamyon
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import javax.inject.Inject

data class EditForm(
    val id: Long = 0,
    val isIncome: Boolean = false,
    val amount: String = "",
    val categoryId: Long? = null,
    val date: LocalDate = LocalDate.now(),
    val note: String = "",
    val tags: String = "",
    val receiptPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val originalTime: LocalTime? = null,
)

@HiltViewModel
class EditViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repo: HamyonRepository,
    private val receipts: ReceiptStore,
) : ViewModel() {
    private val editId: Long = savedState.get<Long>("id") ?: 0L
    private val startIncome: Boolean = savedState.get<Boolean>("income") ?: false

    private val _form = MutableStateFlow(EditForm(isIncome = startIncome))
    val form: StateFlow<EditForm> = _form.asStateFlow()

    val categories: StateFlow<List<CategoryEntity>> =
        repo.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Receipt files picked in this session but not saved: cleaned up if the user leaves. */
    private val pickedReceipts = mutableListOf<String>()
    private var originalReceipt: String? = null

    val isEdit: Boolean get() = editId != 0L

    init {
        if (editId != 0L) {
            viewModelScope.launch {
                repo.getTransaction(editId)?.let { t ->
                    val dt = Instant.ofEpochMilli(t.date).atZone(ZoneId.systemDefault())
                    originalReceipt = t.receiptPath
                    _form.value = EditForm(
                        id = t.id,
                        isIncome = t.isIncome,
                        amount = Money.group(t.amount),
                        categoryId = t.categoryId,
                        date = dt.toLocalDate(),
                        note = t.note,
                        tags = Tags.parse(t.tags).joinToString(", "),
                        receiptPath = t.receiptPath,
                        createdAt = t.createdAt,
                        originalTime = dt.toLocalTime(),
                    )
                }
            }
        }
    }

    fun update(f: EditForm) { _form.value = f }

    fun setIncome(income: Boolean) {
        val f = _form.value
        if (f.isIncome == income) return
        _form.value = f.copy(isIncome = income, categoryId = null)
    }

    fun attachReceipt(uri: android.net.Uri) = viewModelScope.launch {
        runCatching { receipts.import(uri) }.onSuccess { path ->
            val old = _form.value.receiptPath
            if (old != null && old in pickedReceipts) repo.deleteReceiptFile(old)
            pickedReceipts += path
            _form.value = _form.value.copy(receiptPath = path)
        }
    }

    fun removeReceipt() {
        val old = _form.value.receiptPath
        if (old != null && old in pickedReceipts) repo.deleteReceiptFile(old)
        _form.value = _form.value.copy(receiptPath = null)
    }

    /** Returns null on success or a string resource id describing the problem. */
    fun save(onDone: () -> Unit): Int? {
        val f = _form.value
        val amount = Money.parse(f.amount)
        if (amount == null || amount <= 0) return R.string.amount_required
        val cat = f.categoryId ?: return R.string.category_required
        val time = f.originalTime ?: if (f.date == LocalDate.now()) LocalTime.now() else LocalTime.NOON
        val millis = f.date.atTime(time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val tx = TransactionEntity(
            id = f.id,
            amount = amount,
            isIncome = f.isIncome,
            categoryId = cat,
            note = f.note.trim(),
            date = millis,
            tags = Tags.join(Tags.parse(f.tags)),
            receiptPath = f.receiptPath,
            createdAt = f.createdAt,
        )
        viewModelScope.launch {
            repo.saveTransaction(tx)
            pickedReceipts.remove(f.receiptPath)
            if (originalReceipt != null && originalReceipt != f.receiptPath) repo.deleteReceiptFile(originalReceipt)
            pickedReceipts.forEach { repo.deleteReceiptFile(it) }
            pickedReceipts.clear()
            onDone()
        }
        return null
    }

    override fun onCleared() {
        pickedReceipts.forEach { repo.deleteReceiptFile(it) }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditScreen(onBack: () -> Unit, vm: EditViewModel = hiltViewModel()) {
    val f by vm.form.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val c = Hamyon.colors
    var error by remember { mutableStateOf<Int?>(null) }
    var showDate by remember { mutableStateOf(false) }
    var amountField by remember { mutableStateOf(TextFieldValue(f.amount, TextRange(f.amount.length))) }
    LaunchedEffect(f.amount) {
        if (f.amount != amountField.text) amountField = TextFieldValue(f.amount, TextRange(f.amount.length))
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.attachReceipt(uri)
    }

    Column(Modifier.fillMaxSize().background(c.bg).navigationBarsPadding()) {
        TopAppBar(
            title = { Text(stringResource(if (vm.isEdit) R.string.edit_transaction else R.string.new_transaction)) },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = c.bg),
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !f.isIncome,
                    onClick = { vm.setIncome(false) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text(stringResource(R.string.expense)) }
                SegmentedButton(
                    selected = f.isIncome,
                    onClick = { vm.setIncome(true) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text(stringResource(R.string.income)) }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.amount), color = c.muted, fontSize = 13.sp)
                OutlinedTextField(
                    value = amountField,
                    onValueChange = { v ->
                        val formatted = Money.formatInput(v.text)
                        amountField = TextFieldValue(formatted, TextRange(formatted.length))
                        vm.update(f.copy(amount = formatted))
                        error = null
                    },
                    textStyle = AmountStyle.copy(
                        textAlign = TextAlign.Center,
                        color = if (f.isIncome) c.income else c.fg,
                    ),
                    placeholder = {
                        Text("0", style = AmountStyle, color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    },
                    suffix = { Text(stringResource(R.string.currency), color = c.muted) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    isError = error == R.string.amount_required,
                )
            }

            Text(stringResource(R.string.category), fontWeight = FontWeight.SemiBold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.filter { it.isIncome == f.isIncome }.forEach { cat ->
                    val selected = f.categoryId == cat.id
                    Column(
                        Modifier
                            .width(76.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) c.accentBg else c.card)
                            .border(if (selected) 2.dp else 1.dp, if (selected) c.accent else c.line, RoundedCornerShape(14.dp))
                            .clickable { vm.update(f.copy(categoryId = cat.id)); error = null }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CategoryBadge(cat, size = 36.dp)
                        Text(
                            categoryName(cat),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            if (error == R.string.category_required) {
                Text(stringResource(R.string.category_required), color = c.bad, fontSize = 13.sp)
            }

            OutlinedButton(onClick = { showDate = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Rounded.CalendarMonth, null)
                Text("  ${stringResource(R.string.date)}: ${dayLabel(f.date)}")
            }

            OutlinedTextField(
                value = f.note,
                onValueChange = { vm.update(f.copy(note = it)) },
                label = { Text(stringResource(R.string.note)) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
            OutlinedTextField(
                value = f.tags,
                onValueChange = { vm.update(f.copy(tags = it)) },
                label = { Text(stringResource(R.string.tags)) },
                placeholder = { Text("oila, ish") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )

            val receipt = f.receiptPath
            if (receipt == null) {
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.AddAPhoto, null)
                    Text("  " + stringResource(R.string.attach_receipt))
                }
            } else {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.chip),
                ) {
                    ReceiptImage(receipt, Modifier.fillMaxSize(), maxSize = 900)
                    IconButton(
                        onClick = { vm.removeReceipt() },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.card),
                    ) { Icon(Icons.Rounded.Close, stringResource(R.string.remove)) }
                }
            }
            Box(Modifier.height(8.dp))
        }
        Row(Modifier.fillMaxWidth().padding(16.dp)) {
            Button(
                onClick = { error = vm.save(onBack) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text(stringResource(R.string.save), fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
    }

    if (showDate) {
        val initial = f.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        vm.update(f.copy(date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate(), originalTime = null))
                    }
                    showDate = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state = state) }
    }
}
