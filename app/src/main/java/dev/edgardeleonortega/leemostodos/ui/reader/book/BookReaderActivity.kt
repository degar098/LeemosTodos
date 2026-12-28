@file:OptIn(ExperimentalReadiumApi::class)

package dev.edgardeleonortega.leemostodos.ui.reader.book

import dev.edgardeleonortega.leemostodos.ui.common.defineWord
import dev.edgardeleonortega.leemostodos.data.book.WordText
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentContainerView
import androidx.fragment.app.FragmentFactory
import androidx.fragment.app.commitNow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.withStarted
import dev.edgardeleonortega.leemostodos.LeemosTodosApp
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import dev.edgardeleonortega.leemostodos.ui.theme.LeemosTodosTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.readium.r2.navigator.DecorableNavigator
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.navigator.input.InputListener
import org.readium.r2.navigator.input.TapEvent
import org.readium.r2.shared.ExperimentalReadiumApi

/**
 * EPUB/FB2/DOCX reader on Readium.
 *
 * - The book always takes the full screen at a fixed size; the top and bottom bars draw OVER
 *   the text, so toggling the UI never repaginates.
 * - Swiping turns pages (Readium handles it); a tap toggles the UI.
 */
class BookReaderActivity : FragmentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(dev.edgardeleonortega.leemostodos.i18n.AppLocale.wrap(newBase))
    }

    private lateinit var viewModel: BookReaderViewModel
    private var navigator: EpubNavigatorFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        val uri = intent.data
        if (uri == null) {
            super.onCreate(savedInstanceState)
            finish()
            return
        }
        val container = (application as LeemosTodosApp).container
        viewModel = ViewModelProvider(
            this,
            BookReaderViewModel.factory(uri, container, this, intent.getStringExtra(EXTRA_POSITION)),
        )[BookReaderViewModel::class.java]

        // Must run BEFORE super.onCreate, which is where Android recreates the Readium fragment on
        // rotation.
        supportFragmentManager.fragmentFactory = NavigatorFragmentFactory(viewModel)
        val restoredWithoutBook = savedInstanceState != null && viewModel.navigatorFragmentFactory == null
        super.onCreate(savedInstanceState)
        if (restoredWithoutBook) {
            // Process death while in the background restored an empty fragment. Drop it and open
            // the
            // book normally.
            supportFragmentManager.findFragmentByTag(NAVIGATOR_TAG)?.let { stale ->
                supportFragmentManager.commitNow { remove(stale) }
            }
        }
        enableEdgeToEdge()

        val root = FrameLayout(this)
        val navigatorContainer = FragmentContainerView(this).apply { id = R.id.readium_container }
        root.addView(navigatorContainer, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        root.addView(
            ComposeView(this).apply {
                setContent {
                    LeemosTodosTheme {
                        BookReaderOverlay(
                            viewModel = viewModel,
                            onBack = { finish() },
                            onGoTo = { link -> navigator?.go(link) },
                            onPrevious = { navigator?.goBackward() },
                            onNext = { navigator?.goForward() },
                            onGoToLocator = { locator -> navigator?.go(locator) },
                        )
                    }
                }
            },
            FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT),
        )
        setContentView(root)

        // Fixed insets for the system bars and cutout, visible or not, so the book area doesn't
        // resize when entering or leaving fullscreen.
        ViewCompat.setOnApplyWindowInsetsListener(navigatorContainer) { view, insets ->
            val safe = insets.getInsetsIgnoringVisibility(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom)
            insets
        }

        val barsController = WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiVisible.collect { visible ->
                    if (visible) barsController.show(WindowInsetsCompat.Type.systemBars())
                    else barsController.hide(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.prefs.collect { prefs -> root.setBackgroundColor(prefs.theme.background.toInt()) }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                container.settings.keepScreenOn.collect { keep ->
                    if (keep) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
        }

        // Attach the Readium navigator once the book is ready.
        lifecycleScope.launch {
            val state = viewModel.state.first { it !is BookReaderState.Loading }
            if (state is BookReaderState.Ready) lifecycle.withStarted { attachNavigator() }
        }
    }

    /** Explains how to change or remove a highlight the first time one is made. */
    private fun showHighlightHintOnce() {
        val prefs = getSharedPreferences(HINTS_PREFS, MODE_PRIVATE)
        if (prefs.getBoolean(KEY_HIGHLIGHT_HINT, false)) return
        prefs.edit().putBoolean(KEY_HIGHLIGHT_HINT, true).apply()
        Toast.makeText(this, tr(R.string.highlight_hint), Toast.LENGTH_LONG).show()
    }

    // Volume keys (if enabled): down = next page, up = previous.
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val settings = (application as LeemosTodosApp).container.settings
        val nav = navigator
        if (nav != null && settings.volumeKeysPaging.value &&
            (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || event.keyCode == KeyEvent.KEYCODE_VOLUME_UP)
        ) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) nav.goForward() else nav.goBackward()
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun attachNavigator() {
        val fragments = supportFragmentManager
        if (fragments.findFragmentByTag(NAVIGATOR_TAG) == null) {
            fragments.commitNow {
                add(R.id.readium_container, EpubNavigatorFragment::class.java, Bundle(), NAVIGATOR_TAG)
            }
        }
        val nav = fragments.findFragmentByTag(NAVIGATOR_TAG) as? EpubNavigatorFragment ?: return
        navigator = nav

        // A tap without a swipe toggles the UI; pages only turn by swiping.
        nav.addInputListener(
            object : InputListener {
                override fun onTap(event: TapEvent): Boolean {
                    viewModel.toggleUi()
                    return true
                }
            },
        )
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                nav.currentLocator.collect { viewModel.onLocatorChanged(it) }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.prefs.collect { nav.submitPreferences(it.toEpubPreferences()) }
            }
        }

        // Readium draws the highlights; tapping one opens it for editing.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.decorations.collect { nav.applyDecorations(it, HIGHLIGHTS_GROUP) }
            }
        }
        // Selected search result, in orange.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.searchDecorations.collect { nav.applyDecorations(it, SEARCH_GROUP) }
            }
        }
        nav.addDecorationListener(
            HIGHLIGHTS_GROUP,
            object : DecorableNavigator.Listener {
                override fun onDecorationActivated(event: DecorableNavigator.OnActivatedEvent): Boolean =
                    viewModel.onDecorationTapped(event.decoration.id)
            },
        )
        // Selection menu opened: is the selection already highlighted? (for "Remove highlight")
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.selectionStarted.collect { viewModel.onSelectionChecked(nav.currentSelection()?.locator) }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.messages.collect { Toast.makeText(this@BookReaderActivity, it, Toast.LENGTH_SHORT).show() }
            }
        }
        // "Highlight" or "Note" in the selection menu: save the selected text.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.highlightRequests.collect { request ->
                    val selection = nav.currentSelection()
                    val text = selection?.locator?.text?.highlight?.trim().orEmpty()
                    when (request.action) {
                        SelectionAction.HIGHLIGHT -> selection?.let {
                            viewModel.addHighlight(it.locator, openNote = false)
                            showHighlightHintOnce()
                        }
                        SelectionAction.REMOVE -> selection?.let { viewModel.removeHighlightsAt(it.locator) }
                        SelectionAction.NOTE -> selection?.let { viewModel.addHighlight(it.locator, openNote = true) }
                        SelectionAction.DEFINE -> defineWord(this@BookReaderActivity, WordText.cleanWord(text) ?: text)
                        SelectionAction.SAVE_WORD -> selection?.let { viewModel.saveWord(it.locator) }
                        SelectionAction.COPY -> if (text.isNotEmpty()) {
                            getSystemService(ClipboardManager::class.java)
                                ?.setPrimaryClip(ClipData.newPlainText(null, text))
                        }
                        SelectionAction.SHARE -> if (text.isNotEmpty()) {
                            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                            startActivity(Intent.createChooser(send, null))
                        }
                    }
                    nav.clearSelection()
                }
            }
        }
    }

    /** Creates the Readium fragment with the open book (or an empty one while it loads). */
    private class NavigatorFragmentFactory(private val viewModel: BookReaderViewModel) : FragmentFactory() {
        override fun instantiate(classLoader: ClassLoader, className: String): Fragment {
            if (className == EpubNavigatorFragment::class.java.name) {
                val factory = viewModel.navigatorFragmentFactory ?: EpubNavigatorFragment.createDummyFactory()
                return factory.instantiate(classLoader, className)
            }
            return super.instantiate(classLoader, className)
        }
    }

    companion object {
        private const val NAVIGATOR_TAG = "readium-navigator"
        private const val HIGHLIGHTS_GROUP = "highlights"
        private const val SEARCH_GROUP = "search"
        private const val HINTS_PREFS = "hints"
        private const val KEY_HIGHLIGHT_HINT = "highlight_hint_shown"

        private const val EXTRA_POSITION = "position"

        /** [position]: a saved locator to open at instead of the reading progress. */
        fun intent(context: Context, uri: Uri, position: String? = null): Intent =
            Intent(context, BookReaderActivity::class.java)
                .setData(uri)
                .apply { if (position != null) putExtra(EXTRA_POSITION, position) }
                // Pass the temporary grant along if the file came through "Open with".
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
