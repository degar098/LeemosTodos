package dev.edgardeleonortega.leemostodos.data.page

import android.graphics.Bitmap
import androidx.compose.ui.unit.IntSize
import java.io.Closeable

/**
 * A document read as a sequence of page images: PDF, CBR/CBZ comics and PPTX slides.
 * PagedReader only knows this interface.
 */
interface PageSource : Closeable {

    /** Original size, used for the aspect ratio. */
    val pageSizes: List<IntSize>

    val pageCount: Int get() = pageSizes.size

    /**
     * Page [index] at roughly [widthPx] wide, or null on failure.
     * [cache] = false skips the document cache (thumbnails and zoomed renders, which the viewer
     * caches itself or are too big).
     */
    suspend fun renderPage(index: Int, widthPx: Int, cache: Boolean = true): Bitmap?
}
