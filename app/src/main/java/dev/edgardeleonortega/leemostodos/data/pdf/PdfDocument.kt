package dev.edgardeleonortega.leemostodos.data.pdf

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.ui.unit.IntSize
import dev.edgardeleonortega.leemostodos.data.page.PageSource
import dev.edgardeleonortega.leemostodos.data.page.cacheBytes
import dev.edgardeleonortega.leemostodos.data.page.toDisplayBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

/**
 * Coroutine-safe wrapper around [PdfRenderer], which allows one open page at a time and isn't
 * thread-safe, so every render goes through a [Mutex].
 */
class PdfDocument private constructor(
    private val fileDescriptor: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
    /** In points (1/72 inch). */
    override val pageSizes: List<IntSize>,
) : PageSource {

    private val mutex = Mutex()

    @Volatile
    private var closed = false

    private val cache = object : LruCache<String, Bitmap>(cacheSizeBytes()) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.cacheBytes
    }

    /** Null if the document is already closed. */
    override suspend fun renderPage(index: Int, widthPx: Int, cache: Boolean): Bitmap? = withContext(Dispatchers.IO) {
        val key = "$index:$widthPx"
        this@PdfDocument.cache.get(key)?.let { return@withContext it }

        mutex.withLock {
            if (closed) return@withLock null
            this@PdfDocument.cache.get(key)?.let { return@withLock it }

            val (width, height) = bitmapSizeFor(pageSizes[index], widthPx)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE) // lots of PDFs assume a white background
            val page = renderer.openPage(index)
            try {
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            } finally {
                page.close()
            }
            val display = bitmap.toDisplayBitmap()
            if (cache) this@PdfDocument.cache.put(key, display)
            display
        }
    }

    override fun close() {
        closed = true
        cache.evictAll()
        // Wait for any in-flight render before releasing.
        CoroutineScope(Dispatchers.IO).launch {
            mutex.withLock {
                runCatching { renderer.close() }
                runCatching { fileDescriptor.close() }
            }
        }
    }

    companion object {
        private const val MAX_BITMAP_PIXELS = 12_000_000 // ~48 MB in ARGB_8888

        /** On failure, closes [fd] and rethrows. */
        fun open(fd: ParcelFileDescriptor): PdfDocument {
            try {
                val renderer = PdfRenderer(fd)
                val sizes = List(renderer.pageCount) { i ->
                    val page = renderer.openPage(i)
                    try {
                        IntSize(page.width, page.height)
                    } finally {
                        page.close()
                    }
                }
                return PdfDocument(fd, renderer, sizes)
            } catch (e: Exception) {
                runCatching { fd.close() }
                throw e
            }
        }

        private fun bitmapSizeFor(page: IntSize, requestedWidth: Int): Pair<Int, Int> {
            var width = requestedWidth.coerceAtLeast(1)
            var height = (width.toLong() * page.height / page.width.coerceAtLeast(1)).toInt().coerceAtLeast(1)
            val pixels = width.toLong() * height
            if (pixels > MAX_BITMAP_PIXELS) {
                val factor = sqrt(MAX_BITMAP_PIXELS.toDouble() / pixels)
                width = (width * factor).toInt().coerceAtLeast(1)
                height = (height * factor).toInt().coerceAtLeast(1)
            }
            return width to height
        }

        private fun cacheSizeBytes(): Int =
            (Runtime.getRuntime().maxMemory() / 8).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }
}
