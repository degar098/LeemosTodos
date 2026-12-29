package dev.edgardeleonortega.leemostodos.data.storage

import android.content.Context
import dev.edgardeleonortega.leemostodos.data.comic.ComicArchive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Keeps the cache small: extracted comics, book copies and converted DOCX/FB2. All of it gets
 * rebuilt when the document opens again.
 */
object CacheJanitor {

    /** Rebuilding thumbnails for a whole library is slow, so "clear" leaves them. */
    private const val COVERS_DIR = "covers"

    /** Readium's WebView manages its own cache, and deleting it under a live WebView isn't safe. */
    private val SYSTEM_PREFIXES = listOf("WebView", "org.chromium")

    /** A temp file this old isn't being written anymore (app closed mid-copy). */
    private const val STALE_TEMP_MS = 10 * 60 * 1000L

    /**
     * ~15 KB per cover, so a few thousand books. Past that the ones not shown for longest go
     * (removed folders, deleted books). They get rebuilt if shown again.
     */
    private const val COVERS_LIMIT_BYTES = 48L * 1024 * 1024

    /** On app start. */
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

    /** Newest first. CoverLoader bumps the date of the ones it shows. */
    private fun pruneCovers(dir: File) {
        val covers = dir.listFiles { f -> f.isFile && f.name.endsWith(".jpg") } ?: return
        var total = 0L
        covers.sortedByDescending { it.lastModified() }.forEach { cover ->
            total += cover.length()
            if (total > COVERS_LIMIT_BYTES) cover.delete()
        }
    }

    suspend fun clearableBytes(context: Context): Long = withContext(Dispatchers.IO) {
        clearable(context).sumOf { file -> file.walkBottomUp().filter { it.isFile }.sumOf { it.length() } }
    }

    /** Everything except covers and the WebView's files. */
    suspend fun clear(context: Context) = withContext(Dispatchers.IO) {
        clearable(context).forEach { it.deleteRecursively() }
    }

    private fun clearable(context: Context): List<File> =
        context.cacheDir.listFiles()?.filter { it.name != COVERS_DIR && !isSystem(it, context.cacheDir) }.orEmpty()

    private fun isSystem(file: File, cache: File): Boolean =
        file.parentFile == cache && SYSTEM_PREFIXES.any { file.name.startsWith(it) }
}
