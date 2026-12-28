package dev.edgardeleonortega.leemostodos.data.storage

import android.content.Context
import dev.edgardeleonortega.leemostodos.data.comic.ComicArchive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Keeps the app's cache small: extracted comics, copies of books that aren't on the device and
 * converted DOCX/FB2. Everything here is rebuilt when the document is opened again.
 */
object CacheJanitor {

    /** Thumbnails: rebuilding them for a whole library is slow, so "clear" leaves them. */
    private const val COVERS_DIR = "covers"

    /** The WebView (Readium) manages its own cache; deleting it under a live WebView is unsafe. */
    private val SYSTEM_PREFIXES = listOf("WebView", "org.chromium")

    /** A temp file older than this isn't being written any more: the app was closed mid-copy. */
    private const val STALE_TEMP_MS = 10 * 60 * 1000L

    /**
     * Covers are ~15 KB, so this is a few thousand books. Past it, the ones not seen for longest
     * go (folders removed from the library, books deleted); they're made again if shown.
     */
    private const val COVERS_LIMIT_BYTES = 48L * 1024 * 1024

    /** On app start: leftovers from interrupted copies, and comics and covers over their limits. */
    suspend fun tidy(context: Context) = withContext(Dispatchers.IO) {
        val cache = context.cacheDir
        val now = System.currentTimeMillis()
        cache.walkTopDown()
            .onEnter { !isSystem(it, cache) }
            .filter { it.isFile && it.name.endsWith(".tmp") && now - it.lastModified() > STALE_TEMP_MS }
            .forEach { it.delete() }
        ComicArchive.pruneCache(ComicArchive.cacheRoot(context))
        pruneCovers(File(cache, COVERS_DIR))
    }

    /** Newest first (the cover loader refreshes the date of the ones it shows). */
    private fun pruneCovers(dir: File) {
        val covers = dir.listFiles { f -> f.isFile && f.name.endsWith(".jpg") } ?: return
        var total = 0L
        covers.sortedByDescending { it.lastModified() }.forEach { cover ->
            total += cover.length()
            if (total > COVERS_LIMIT_BYTES) cover.delete()
        }
    }

    /** Bytes that [clear] would free. */
    suspend fun clearableBytes(context: Context): Long = withContext(Dispatchers.IO) {
        clearable(context).sumOf { file -> file.walkBottomUp().filter { it.isFile }.sumOf { it.length() } }
    }

    /** Empties the cache except the covers and the WebView's own files. */
    suspend fun clear(context: Context) = withContext(Dispatchers.IO) {
        clearable(context).forEach { it.deleteRecursively() }
    }

    private fun clearable(context: Context): List<File> =
        context.cacheDir.listFiles()?.filter { it.name != COVERS_DIR && !isSystem(it, context.cacheDir) }.orEmpty()

    private fun isSystem(file: File, cache: File): Boolean =
        file.parentFile == cache && SYSTEM_PREFIXES.any { file.name.startsWith(it) }
}
