package dev.edgardeleonortega.leemostodos

import dev.edgardeleonortega.leemostodos.ui.theme.UiFontPrefs
import android.app.Application
import android.content.res.Configuration
import dev.edgardeleonortega.leemostodos.i18n.L10n
import dev.edgardeleonortega.leemostodos.widget.ReadingWidgetUpdater
import dev.edgardeleonortega.leemostodos.data.storage.CacheJanitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LeemosTodosApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        L10n.init(this)
        UiFontPrefs.init(this)
        container = AppContainer(this)
        ReadingWidgetUpdater.start(this, container)
        // Leftovers from interrupted copies and comics over the cache limit.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { CacheJanitor.tidy(this@LeemosTodosApp) }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Follow the phone language if the user changes it while the app is in "system" mode.
        L10n.init(this)
    }
}
