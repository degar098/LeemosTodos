package dev.edgardeleonortega.leemostodos.widget

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import dev.edgardeleonortega.leemostodos.AppContainer
import dev.edgardeleonortega.leemostodos.LeemosTodosApp
import dev.edgardeleonortega.leemostodos.data.settings.WidgetContent
import dev.edgardeleonortega.leemostodos.domain.model.Document
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import kotlin.math.roundToInt

/** What the widget draws: the documents (with their covers) and the privacy level. */
data class WidgetData(val items: List<WidgetItem>, val mode: WidgetContent) {
    val showTitles: Boolean get() = mode == WidgetContent.FULL

    /** Reads the recents and covers from the app. */
    class Source(private val container: AppContainer) {

        suspend fun current(): WidgetData =
            build(unfinished(container.documentRepository.observeRecent().first()), container.settings.widgetContent.value)

        @OptIn(ExperimentalCoroutinesApi::class)
        fun flow(): Flow<WidgetData> =
            combine(container.documentRepository.observeRecent(), container.settings.widgetContent) { docs, mode ->
                unfinished(docs) to mode
            }
                // Paging changes the progress all the time; rebuild only when the drawing changes.
                .distinctUntilChanged { a, b -> a.second == b.second && displayKey(a.first) == displayKey(b.first) }
                .mapLatest { (docs, mode) -> build(docs, mode) }

        private suspend fun build(docs: List<Document>, mode: WidgetContent): WidgetData {
            // In hidden mode only the latest URI is needed, and no cover is read.
            val items = docs.map { doc ->
                WidgetItem(
                    uri = doc.uri,
                    title = doc.displayName.substringBeforeLast('.'),
                    format = doc.format,
                    progress = doc.progress.coerceIn(0f, 1f),
                    cover = if (mode == WidgetContent.HIDDEN) null else cover(doc),
                )
            }
            return WidgetData(items, mode)
        }

        /**
         * Widgets are drawn by the launcher, which caps how much bitmap memory they can send, so
         * covers go small (the list shows them at 40 dp, the big tile at about 100 dp).
         */
        private suspend fun cover(doc: Document): Bitmap? = try {
            container.coverLoader.load(Uri.parse(doc.uri), doc.format, doc.sizeBytes)?.let(::shrink)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

        private fun shrink(bitmap: Bitmap): Bitmap {
            val scale = COVER_HEIGHT_PX.toFloat() / bitmap.height
            if (scale >= 1f) return bitmap
            return Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).roundToInt().coerceAtLeast(1), COVER_HEIGHT_PX, true)
        }
    }

    companion object {
        /** Same rule as "Continue reading" in the library. */
        fun unfinished(docs: List<Document>): List<Document> =
            docs.filter { it.progress < FINISHED }.take(MAX_ITEMS)

        /** What the widget shows of each document: same key, same drawing. */
        fun displayKey(docs: List<Document>): List<Any> =
            docs.map { listOf(it.uri, it.displayName, it.sizeBytes, (it.progress * 100).roundToInt()) }

        fun source(context: Context) = Source((context.applicationContext as LeemosTodosApp).container)

        private const val FINISHED = 0.995f
        private const val MAX_ITEMS = 6
        private const val COVER_HEIGHT_PX = 300
    }
}
