package dev.edgardeleonortega.leemostodos.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import dev.edgardeleonortega.leemostodos.AppContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Redraws the widget when what it shows changes (opened doc, percent, removed file, privacy
 * setting). Debounced so paging through a comic doesn't redraw on every page. updateAll does
 * nothing if there's no widget.
 */
object ReadingWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(FlowPreview::class)
    fun start(context: Context, container: AppContainer) {
        val appContext = context.applicationContext
        scope.launch {
            combine(container.documentRepository.observeRecent(), container.settings.widgetContent) { docs, mode ->
                // Only what's on screen: whole percents, not every page.
                WidgetData.displayKey(WidgetData.unfinished(docs)) to mode
            }
                .distinctUntilChanged()
                .debounce(DEBOUNCE_MS)
                .collect {
                    try {
                        ReadingWidget().updateAll(appContext)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        // A widget that can't refresh right now isn't worth crashing the app.
                    }
                }
        }
    }

    private const val DEBOUNCE_MS = 1_500L
}
