package dev.edgardeleonortega.leemostodos.data.page

import android.graphics.Bitmap
import androidx.compose.ui.unit.IntSize
import java.io.Closeable

/** Anything read as page images (PDF, CBR/CBZ, PPTX). PagedReader only knows this. */
interface PageSource : Closeable {

    /** Original size, used for the aspect ratio. */
    val pageSizes: List<IntSize>

    val pageCount: Int get() = pageSizes.size

    /**
     * Page [index] at about [widthPx] wide, null on failure. cache = false skips the document cache
     * (thumbnails and zoomed renders: the viewer caches those itself, or they're too big).
     */
    suspend fun renderPage(index: Int, widthPx: Int, cache: Boolean = true): Bitmap?
}
