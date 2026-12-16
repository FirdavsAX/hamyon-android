package uz.hamyon.app.ui.categories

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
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
import uz.hamyon.app.data.db.CategoryEntity
import uz.hamyon.app.ui.components.CategoryBadge
import uz.hamyon.app.ui.components.CategoryIcons
import uz.hamyon.app.ui.components.LocalSnackbar
import uz.hamyon.app.ui.components.SectionTitle
import uz.hamyon.app.ui.components.categoryName
import uz.hamyon.app.ui.theme.Hamyon
import javax.inject.Inject

@HiltViewModel
class CategoriesViewModel @Inject constructor(private val repo: HamyonRepository) : ViewModel() {
    val categories: StateFlow<List<CategoryEntity>> =
        repo.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun save(c: CategoryEntity) = viewModelScope.launch { repo.saveCategory(c) }
    suspend fun delete(c: CategoryEntity): Boolean = repo.deleteCategory(c)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoriesScreen(onBack: () -> Unit, vm: CategoriesViewModel = hiltViewModel()) {
    val cats by vm.categories.collectAsStateWithLifecycle()
    val c = Hamyon.colors
    var editing by remember { mutableStateOf<CategoryEntity?>(null) }
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbar.current
    val inUseMsg = stringResource(R.string.category_in_use)

    Column(Modifier.fillMaxSize().background(c.bg).navigationBarsPadding()) {
        TopAppBar(
            title = { Text(stringResource(R.string.categories_title)) },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
            },
            actions = {
                IconButton(onClick = {
                    editing = CategoryEntity(name = "", icon = "other", color = CategoryIcons.palette.first(), isIncome = false, sortOrder = 100)
                }) { Icon(Icons.Rounded.Add, stringResource(R.string.category_add)) }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = c.bg),
        )
        LazyColumn {
            listOf(false, true).forEach { income ->
                item(key = "h$income") {
                    SectionTitle(stringResource(if (income) R.string.income else R.string.expense))
                }
                items(cats.filter { it.isIncome == income }, key = { it.id }) { cat ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { editing = cat }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CategoryBadge(cat, size = 38.dp)
                        Text(categoryName(cat), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    editing?.let { original ->
        val builtInName = categoryName(original)
        var name by remember(original) { mutableStateOf(if (original.id != 0L) builtInName else "") }
        var icon by remember(original) { mutableStateOf(original.icon) }
        var color by remember(original) { mutableStateOf(original.color) }
        var income by remember(original) { mutableStateOf(original.isIncome) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(stringResource(if (original.id == 0L) R.string.category_add else R.string.category_edit)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (original.id == 0L) {
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            SegmentedButton(!income, { income = false }, SegmentedButtonDefaults.itemShape(0, 2)) {
                                Text(stringResource(R.string.expense))
                            }
                            SegmentedButton(income, { income = true }, SegmentedButtonDefaults.itemShape(1, 2)) {
                                Text(stringResource(R.string.income))
                            }
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.category_name)) },
                        singleLine = true,
                    )
                    Text(stringResource(R.string.category_color), color = c.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CategoryIcons.palette.forEach { col ->
                            Box(
                                Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(col))
                                    .border(if (col == color) 3.dp else 0.dp, c.fg, CircleShape)
                                    .clickable { color = col },
                            )
                        }
                    }
                    Text(stringResource(R.string.category_icon), color = c.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CategoryIcons.all.forEach { (key, vector) ->
                            Box(
                                Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (key == icon) Color(color).copy(alpha = .2f) else c.chip)
                                    .clickable { icon = key },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(vector, null, tint = if (key == icon) Color(color) else c.muted, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        // Keep built-in categories translatable unless the user renamed them.
                        val newName = if (original.key != null && name == builtInName) "" else name.trim()
                        vm.save(original.copy(name = newName, icon = icon, color = color, isIncome = income))
                        editing = null
                    },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                Row {
                    if (original.id != 0L) {
                        TextButton(onClick = {
                            editing = null
                            scope.launch { if (!vm.delete(original)) snackbar.showSnackbar(inUseMsg) }
                        }) { Text(stringResource(R.string.delete), color = c.bad) }
                    }
                    TextButton(onClick = { editing = null }) { Text(stringResource(R.string.cancel)) }
                }
            },
        )
    }
}

