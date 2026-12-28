package dev.edgardeleonortega.leemostodos

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import dev.edgardeleonortega.leemostodos.i18n.AppLocale
import dev.edgardeleonortega.leemostodos.ui.main.StartupAnimation
import dev.edgardeleonortega.leemostodos.ui.navigation.AppNavHost
import dev.edgardeleonortega.leemostodos.ui.reader.ReaderKeys
import dev.edgardeleonortega.leemostodos.ui.theme.LeemosTodosTheme

class MainActivity : ComponentActivity() {

    /** File received through "Open with" that hasn't been shown yet. */
    private var incomingUri by mutableStateOf<Uri?>(null)

    /** Launch animation still playing. */
    private var showIntro by mutableStateOf(false)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // The system launch screen is only the app's background color (no white flash), and the
        // animated icon takes over from the first frame.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)
        // Only on a fresh start from the launcher icon: a file opened from another app or from the
        // widget goes straight in.
        showIntro = savedInstanceState == null && intent?.action == Intent.ACTION_MAIN

        setContent {
            LeemosTodosTheme {
                // The library loads underneath while the animation plays.
                Box {
                    AppNavHost(
                        incomingUri = incomingUri,
                        onIncomingUriHandled = { incomingUri = null },
                    )
                    if (showIntro) StartupAnimation(onFinished = { showIntro = false })
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val enabled = (application as LeemosTodosApp).container.settings.volumeKeysPaging.value
        return ReaderKeys.handle(event, enabled) || super.dispatchKeyEvent(event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent.viewUri()?.let {
            incomingUri = it
            return
        }
        // From the home screen widget. The activity is exported, so any app could send this:
        // only documents already in the recents open, never an arbitrary path.
        val recent = intent?.takeIf { it.action == ACTION_OPEN_RECENT }?.getStringExtra(EXTRA_RECENT_URI) ?: return
        lifecycleScope.launch {
            if ((application as LeemosTodosApp).container.documentRepository.isRecent(recent)) {
                incomingUri = Uri.parse(recent)
            }
        }
    }

    companion object {
        const val ACTION_OPEN_RECENT = "dev.edgardeleonortega.leemostodos.action.OPEN_RECENT"
        const val EXTRA_RECENT_URI = "recent_uri"
    }
}

// Content URIs only: an explicit intent skips the manifest's filter, and a file:// URI could point
// into this app's private folder.
private fun Intent?.viewUri(): Uri? =
    this?.takeIf { it.action == Intent.ACTION_VIEW }?.data?.takeIf { it.scheme == ContentResolver.SCHEME_CONTENT }
