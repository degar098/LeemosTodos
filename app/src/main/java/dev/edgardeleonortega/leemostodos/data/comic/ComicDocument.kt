package dev.edgardeleonortega.leemostodos.data.comic

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.unit.IntSize
import dev.edgardeleonortega.leemostodos.data.page.PageSource
import dev.edgardeleonortega.leemostodos.data.page.cacheBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.Closeable
import java.io.File
import dev.edgardeleonortega.leemostodos.data.storage.ChannelZip

/** One comic page: an extracted image file, or an image read straight from the CBZ. */
sealed interface ComicPage {
    fun decode(options: BitmapFactory.Options): Bitmap?

    class InFile(private val file: File) : ComicPage {
        override fun decode(options: BitmapFactory.Options): Bitmap? = BitmapFactory.decodeFile(file.path, options)
    }

    class InZip(private val zip: ChannelZip, private val entry: ChannelZip.Entry) : ComicPage {
        override fun decode(options: BitmapFactory.Options): Bitmap? =
            zip.open(entry).use { BitmapFactory.decodeStream(BufferedInputStream(it, BUFFER_SIZE), null, options) }
    }

    private companion object {
        const val BUFFER_SIZE = 64 * 1024
    }
}

/** Pages decoded with BitmapFactory, downsampled to the requested width. */
class ComicDocument private constructor(
    private val pages: List<ComicPage>,
    override val pageSizes: List<IntSize>,
    /** The open CBZ when pages are read from it directly. */
    private val source: Closeable?,
) : PageSource {

    private val bitmaps = object : LruCache<String, Bitmap>(cacheSizeBytes()) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.cacheBytes
    }

    override suspend fun renderPage(index: Int, widthPx: Int, cache: Boolean): Bitmap? = withContext(Dispatchers.IO) {
        val size = pageSizes[index]
        val sample = sampleSizeFor(size, widthPx)
        // Keyed by sample size so similar widths share a bitmap.
        val key = "$index:$sample"
        bitmaps.get(key)?.let { return@withContext it }

        val page = pages[index]
        // Hardware bitmap (GPU memory, not counted against the heap); fall back to a normal one.
        val bitmap = runCatching {
            page.decode(BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.HARDWARE
            })
        }.getOrNull() ?: runCatching {
            page.decode(BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull() ?: return@withContext null
        if (cache) bitmaps.put(key, bitmap)
        bitmap
    }

    override fun close() {
        bitmaps.evictAll()
        runCatching { source?.close() }
    }

    companion object {
        private const val MAX_BITMAP_PIXELS = 12_000_000
        private val FALLBACK_SIZE = IntSize(1000, 1500) // typical comic ratio

        /** Reads only the bounds, no pixels. [source] is closed with the document. */
        fun create(pages: List<ComicPage>, source: Closeable? = null): ComicDocument {
            val sizes = pages.map { page ->
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                runCatching { page.decode(options) }
                if (options.outWidth > 0 && options.outHeight > 0) {
                    IntSize(options.outWidth, options.outHeight)
                } else {
                    FALLBACK_SIZE
                }
            }
            return ComicDocument(pages, sizes, source)
        }

        /** Largest power of 2 that keeps the image at least [targetWidth] wide. */
        private fun sampleSizeFor(size: IntSize, targetWidth: Int): Int {
            var sample = 1
            while (size.width / (sample * 2) >= targetWidth) sample *= 2
            // Very tall pages (webtoons) may need more downsampling to fit in memory.
            while (size.width.toLong() / sample * (size.height.toLong() / sample) > MAX_BITMAP_PIXELS) sample *= 2
            return sample
        }

        private fun cacheSizeBytes(): Int =
            (Runtime.getRuntime().maxMemory() / 8).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }
}
