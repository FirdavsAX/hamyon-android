package uz.hamyon.app.update

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import uz.hamyon.app.data.SettingsStore
import java.io.File
import javax.inject.Inject

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(val info: UpdateInfo, val percent: Int) : UpdateState
    data class NeedsPermission(val info: UpdateInfo, val apk: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

@HiltViewModel
class UpdateViewModel @Inject constructor(
    private val checker: UpdateChecker,
    private val settings: SettingsStore,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    /** Set when the result of a manual check should be shown even if it's "up to date". */
    private val _manual = MutableStateFlow(false)
    val manual: StateFlow<Boolean> = _manual.asStateFlow()

    val currentVersion: String get() = checker.currentVersion

    private var autoChecked = false

    fun autoCheck() {
        if (autoChecked) return
        autoChecked = true
        viewModelScope.launch {
            val s = settings.current()
            if (!s.autoUpdateCheck) return@launch
            if (System.currentTimeMillis() - s.lastUpdateCheck < 6 * 60 * 60 * 1000L) return@launch
            runCheck(manual = false)
        }
    }

    fun manualCheck() {
        viewModelScope.launch { runCheck(manual = true) }
    }

    private suspend fun runCheck(manual: Boolean) {
        _manual.value = manual
        _state.value = UpdateState.Checking
        _state.value = try {
            val info = checker.findUpdate()
            settings.setLastUpdateCheck(System.currentTimeMillis())
            if (info != null) UpdateState.Available(info) else if (manual) UpdateState.UpToDate else UpdateState.Idle
        } catch (e: Exception) {
            if (manual) UpdateState.Failed(e.message ?: e.javaClass.simpleName) else UpdateState.Idle
        }
    }

    fun startUpdate(info: UpdateInfo) {
        viewModelScope.launch {
            _state.value = UpdateState.Downloading(info, 0)
            try {
                val apk = checker.download(info) { p -> _state.value = UpdateState.Downloading(info, p) }
                install(info, apk)
            } catch (e: Exception) {
                _state.value = UpdateState.Failed(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    /** Called again after the user returns from the "install unknown apps" settings screen. */
    fun install(info: UpdateInfo, apk: File) {
        if (!checker.canInstallPackages()) {
            _state.value = UpdateState.NeedsPermission(info, apk)
            return
        }
        context.startActivity(checker.installIntent(apk))
        _state.value = UpdateState.Idle
    }

    fun retryInstallIfAllowed(s: UpdateState.NeedsPermission) {
        if (checker.canInstallPackages()) install(s.info, s.apk)
    }

    fun openInstallPermissionSettings() {
        context.startActivity(checker.unknownSourcesSettingsIntent())
    }

    fun dismiss() {
        _state.value = UpdateState.Idle
        _manual.value = false
    }
}
