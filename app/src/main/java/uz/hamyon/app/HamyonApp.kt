package uz.hamyon.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import uz.hamyon.app.data.HamyonRepository
import uz.hamyon.app.di.AppScope
import javax.inject.Inject

@HiltAndroidApp
class HamyonApp : Application() {
    @Inject lateinit var repository: HamyonRepository
    @Inject @AppScope lateinit var scope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        scope.launch { repository.ensureDefaults() }
    }
}
