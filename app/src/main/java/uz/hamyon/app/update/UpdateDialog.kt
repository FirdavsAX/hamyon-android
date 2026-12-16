package uz.hamyon.app.update

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.hamyon.app.R

@Composable
fun UpdateDialogs(vm: UpdateViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val manual by vm.manual.collectAsStateWithLifecycle()

    when (val s = state) {
        is UpdateState.Available -> AlertDialog(
            onDismissRequest = vm::dismiss,
            title = { Text(stringResource(R.string.update_available_title, s.info.version)) },
            text = {
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.update_available_text, vm.currentVersion))
                    if (s.info.notes.isNotBlank()) {
                        Text(s.info.notes, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().heightIn(min = 0.dp))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { vm.startUpdate(s.info) }) { Text(stringResource(R.string.update_now)) } },
            dismissButton = { TextButton(onClick = vm::dismiss) { Text(stringResource(R.string.later)) } },
        )
        is UpdateState.Downloading -> AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.update_available_title, s.info.version)) },
            text = {
                Column {
                    Text(stringResource(R.string.downloading, s.percent))
                    LinearProgressIndicator(progress = { s.percent / 100f }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {},
        )
        is UpdateState.NeedsPermission -> {
            // When the user comes back from the settings screen, try to install again.
            val owner = LocalLifecycleOwner.current
            DisposableEffect(owner, s) {
                val obs = LifecycleEventObserver { _, e ->
                    if (e == Lifecycle.Event.ON_RESUME) vm.retryInstallIfAllowed(s)
                }
                owner.lifecycle.addObserver(obs)
                onDispose { owner.lifecycle.removeObserver(obs) }
            }
            AlertDialog(
                onDismissRequest = vm::dismiss,
                title = { Text(stringResource(R.string.update_now)) },
                text = { Text(stringResource(R.string.install_permission)) },
                confirmButton = { TextButton(onClick = vm::openInstallPermissionSettings) { Text(stringResource(R.string.ok)) } },
                dismissButton = { TextButton(onClick = vm::dismiss) { Text(stringResource(R.string.cancel)) } },
            )
        }
        is UpdateState.UpToDate -> if (manual) AlertDialog(
            onDismissRequest = vm::dismiss,
            text = { Text(stringResource(R.string.up_to_date)) },
            confirmButton = { TextButton(onClick = vm::dismiss) { Text(stringResource(R.string.ok)) } },
        )
        is UpdateState.Failed -> AlertDialog(
            onDismissRequest = vm::dismiss,
            text = { Text(stringResource(R.string.update_failed, s.message)) },
            confirmButton = { TextButton(onClick = vm::dismiss) { Text(stringResource(R.string.ok)) } },
        )
        else -> Unit
    }
}
