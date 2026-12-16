package uz.hamyon.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import uz.hamyon.app.data.AppSettings
import uz.hamyon.app.data.SettingsStore
import uz.hamyon.app.ui.HamyonApp
import uz.hamyon.app.ui.theme.HamyonTheme
import uz.hamyon.app.ui.theme.isDark
import uz.hamyon.app.update.UpdateDialogs
import uz.hamyon.app.update.UpdateViewModel
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject lateinit var settingsStore: SettingsStore

    private val updates: UpdateViewModel by viewModels()
    private var startAdd by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        startAdd = intent?.action == ACTION_ADD
        setContent {
            val settings by settingsStore.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            HamyonTheme(dark = isDark(settings.theme)) {
                HamyonApp(updates = updates, startAdd = startAdd, onStartAddConsumed = { startAdd = false })
                UpdateDialogs(updates)
            }
            LaunchedEffect(Unit) { updates.autoCheck() }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == ACTION_ADD) startAdd = true
    }

    companion object {
        const val ACTION_ADD = "uz.hamyon.app.ADD"
    }
}
