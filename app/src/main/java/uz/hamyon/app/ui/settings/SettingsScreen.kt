package uz.hamyon.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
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
import uz.hamyon.app.data.AppSettings
import uz.hamyon.app.data.BackupManager
import uz.hamyon.app.data.SettingsStore
import uz.hamyon.app.data.ThemeMode
import uz.hamyon.app.ui.components.Card
import uz.hamyon.app.ui.components.LocalSnackbar
import uz.hamyon.app.ui.components.SectionTitle
import uz.hamyon.app.ui.theme.Hamyon
import uz.hamyon.app.update.UpdateState
import uz.hamyon.app.update.UpdateViewModel
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val store: SettingsStore,
    val backup: BackupManager,
) : ViewModel() {
    val settings: StateFlow<AppSettings> =
        store.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    fun setTheme(m: ThemeMode) = viewModelScope.launch { store.setTheme(m) }
    fun setAutoUpdate(on: Boolean) = viewModelScope.launch { store.setAutoUpdateCheck(on) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenCategories: () -> Unit,
    updates: UpdateViewModel,
    vm: SettingsViewModel = hiltViewModel(),
) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val updateState by updates.state.collectAsStateWithLifecycle()
    val c = Hamyon.colors
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbar.current
    val context = LocalContext.current
    var pendingRestore by remember { mutableStateOf<android.net.Uri?>(null) }

    fun perform(done: Int, block: suspend () -> Unit) {
        scope.launch {
            val msg = try {
                block()
                context.getString(done)
            } catch (e: Exception) {
                context.getString(R.string.error_generic, e.message ?: e.javaClass.simpleName)
            }
            snackbar.showSnackbar(msg)
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) perform(R.string.export_done) { vm.backup.exportCsv(uri) }
    }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) perform(R.string.backup_done) { vm.backup.backup(uri) }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingRestore = uri
    }

    Column(Modifier.fillMaxSize().background(c.bg).navigationBarsPadding()) {
        TopAppBar(
            title = { Text(stringResource(R.string.settings_title)) },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = c.bg),
        )
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
            SectionTitle(stringResource(R.string.settings_language))
            val currentLang = AppCompatDelegate.getApplicationLocales().toLanguageTags().ifBlank { "uz" }
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                listOf("uz" to R.string.lang_uz, "en" to R.string.lang_en).forEachIndexed { i, (tag, label) ->
                    SegmentedButton(
                        selected = currentLang.startsWith(tag),
                        onClick = { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag)) },
                        shape = SegmentedButtonDefaults.itemShape(i, 2),
                    ) { Text(stringResource(label)) }
                }
            }

            SectionTitle(stringResource(R.string.settings_theme))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                val modes = listOf(
                    ThemeMode.SYSTEM to R.string.theme_system,
                    ThemeMode.LIGHT to R.string.theme_light,
                    ThemeMode.DARK to R.string.theme_dark,
                )
                modes.forEachIndexed { i, (mode, label) ->
                    SegmentedButton(
                        selected = s.theme == mode,
                        onClick = { vm.setTheme(mode) },
                        shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                    ) { Text(stringResource(label)) }
                }
            }

            SectionTitle(stringResource(R.string.settings_data))
            Card(Modifier.padding(horizontal = 16.dp), padding = 0.dp) {
                SettingsRow(Icons.Rounded.Category, stringResource(R.string.categories_manage), onOpenCategories)
                HorizontalDivider(color = c.line)
                SettingsRow(Icons.Rounded.FileDownload, stringResource(R.string.export_csv)) {
                    csvLauncher.launch("hamyon-${LocalDate.now()}.csv")
                }
                HorizontalDivider(color = c.line)
                SettingsRow(Icons.Rounded.Backup, stringResource(R.string.backup_create)) {
                    backupLauncher.launch("hamyon-backup-${LocalDate.now()}.zip")
                }
                HorizontalDivider(color = c.line)
                SettingsRow(Icons.Rounded.Restore, stringResource(R.string.backup_restore)) {
                    restoreLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                }
            }

            SectionTitle(stringResource(R.string.settings_updates))
            Card(Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.auto_update), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Switch(checked = s.autoUpdateCheck, onCheckedChange = { vm.setAutoUpdate(it) })
                }
                Text(stringResource(R.string.auto_update_hint), fontSize = 12.sp, color = c.muted, modifier = Modifier.padding(top = 4.dp))
                HorizontalDivider(color = c.line, modifier = Modifier.padding(vertical = 12.dp))
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = updateState !is UpdateState.Checking) { updates.manualCheck() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.SystemUpdate, null, tint = c.accent)
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(if (updateState is UpdateState.Checking) R.string.checking else R.string.check_updates),
                            fontWeight = FontWeight.SemiBold,
                            color = c.accent,
                        )
                        Text(stringResource(R.string.version, updates.currentVersion), fontSize = 12.sp, color = c.muted)
                    }
                }
            }

            Row(
                Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Lock, null, tint = c.muted)
                Text(stringResource(R.string.about_privacy), fontSize = 13.sp, color = c.muted)
            }
        }
    }

    pendingRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text(stringResource(R.string.restore_confirm_title)) },
            text = { Text(stringResource(R.string.restore_confirm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingRestore = null
                    perform(R.string.restore_done) { vm.backup.restore(uri) }
                }) { Text(stringResource(R.string.restore_btn), color = c.bad) }
            },
            dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun SettingsRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, null, tint = Hamyon.colors.muted)
        Text(label, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Hamyon.colors.muted)
    }
}
