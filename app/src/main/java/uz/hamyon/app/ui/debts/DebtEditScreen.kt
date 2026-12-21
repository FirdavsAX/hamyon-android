package uz.hamyon.app.ui.debts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.hamyon.app.R
import uz.hamyon.app.data.HamyonRepository
import uz.hamyon.app.data.db.DebtEntity
import uz.hamyon.app.domain.Money
import uz.hamyon.app.ui.components.dayLabel
import uz.hamyon.app.ui.theme.AmountStyle
import uz.hamyon.app.ui.theme.Hamyon
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import javax.inject.Inject

data class DebtForm(
    val id: Long = 0,
    val person: String = "",
    val amount: String = "",
    val date: LocalDate = LocalDate.now(),
    val time: LocalTime = LocalTime.now().withSecond(0).withNano(0),
    val note: String = "",
    val returned: Long = 0,
    val closedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@HiltViewModel
class DebtEditViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repo: HamyonRepository,
) : ViewModel() {
    private val editId: Long = savedState.get<Long>("id") ?: 0L
    val isEdit: Boolean get() = editId != 0L

    private val _form = MutableStateFlow(DebtForm())
    val form: StateFlow<DebtForm> = _form.asStateFlow()

    /** People money was lent to before, most recent first, to fill the name with one tap. */
    val knownPeople: StateFlow<List<String>> = repo.debts
        .map { list -> list.map { it.person.trim() }.filter { it.isNotEmpty() }.distinct().take(8) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        if (editId != 0L) {
            viewModelScope.launch {
                repo.getDebt(editId)?.let { d ->
                    val dt = Instant.ofEpochMilli(d.givenAt).atZone(ZoneId.systemDefault())
                    _form.value = DebtForm(
                        id = d.id,
                        person = d.person,
                        amount = Money.group(d.amount),
                        date = dt.toLocalDate(),
                        time = dt.toLocalTime().withSecond(0).withNano(0),
                        note = d.note,
                        returned = d.returned,
                        closedAt = d.closedAt,
                        createdAt = d.createdAt,
                    )
                }
            }
        }
    }

    fun update(f: DebtForm) { _form.value = f }

    /** Returns null on success or a string resource id describing the problem. */
    fun save(onDone: () -> Unit): Int? {
        val f = _form.value
        val person = f.person.trim()
        if (person.isEmpty()) return R.string.debt_person_required
        val amount = Money.parse(f.amount)
        if (amount == null || amount <= 0) return R.string.amount_required
        val millis = f.date.atTime(f.time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val debt = DebtEntity(
            id = f.id,
            person = person,
            amount = amount,
            returned = f.returned,
            givenAt = millis,
            note = f.note.trim(),
            closedAt = f.closedAt,
            createdAt = f.createdAt,
        )
        viewModelScope.launch {
            repo.saveDebt(debt)
            onDone()
        }
        return null
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DebtEditScreen(onBack: () -> Unit, vm: DebtEditViewModel = hiltViewModel()) {
    val f by vm.form.collectAsStateWithLifecycle()
    val people by vm.knownPeople.collectAsStateWithLifecycle()
    val c = Hamyon.colors
    var error by remember { mutableStateOf<Int?>(null) }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    var amountField by remember { mutableStateOf(TextFieldValue(f.amount, TextRange(f.amount.length))) }
    LaunchedEffect(f.amount) {
        if (f.amount != amountField.text) amountField = TextFieldValue(f.amount, TextRange(f.amount.length))
    }

    Column(Modifier.fillMaxSize().background(c.bg).navigationBarsPadding()) {
        TopAppBar(
            title = { Text(stringResource(if (vm.isEdit) R.string.debt_edit else R.string.debt_new)) },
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
            OutlinedTextField(
                value = f.person,
                onValueChange = { vm.update(f.copy(person = it)); error = null },
                label = { Text(stringResource(R.string.debt_person)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                isError = error == R.string.debt_person_required,
                supportingText = if (error == R.string.debt_person_required) {
                    { Text(stringResource(R.string.debt_person_required)) }
                } else null,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
            if (people.isNotEmpty() && !vm.isEdit) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    people.forEach { name ->
                        SuggestionChip(onClick = { vm.update(f.copy(person = name)); error = null }, label = { Text(name) })
                    }
                }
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
                    textStyle = AmountStyle.copy(textAlign = TextAlign.Center, color = c.fg),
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
                if (error == R.string.amount_required) {
                    Text(stringResource(R.string.amount_required), color = c.bad, fontSize = 13.sp)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showDate = true }, modifier = Modifier.weight(1.4f), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.CalendarMonth, null)
                    Text("  " + dayLabel(f.date), maxLines = 1)
                }
                OutlinedButton(onClick = { showTime = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.Schedule, null)
                    Text("  %02d:%02d".format(f.time.hour, f.time.minute), maxLines = 1)
                }
            }

            OutlinedTextField(
                value = f.note,
                onValueChange = { vm.update(f.copy(note = it)) },
                label = { Text(stringResource(R.string.note)) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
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
                        vm.update(f.copy(date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()))
                    }
                    showDate = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state = state) }
    }

    if (showTime) {
        val state = rememberTimePickerState(initialHour = f.time.hour, initialMinute = f.time.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTime = false },
            title = { Text(stringResource(R.string.time)) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    vm.update(f.copy(time = LocalTime.of(state.hour, state.minute)))
                    showTime = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
