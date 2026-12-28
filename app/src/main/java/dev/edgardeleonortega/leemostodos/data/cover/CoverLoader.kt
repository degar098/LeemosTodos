package dev.edgardeleonortega.leemostodos.data.cover

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import android.util.LruCache
import dev.edgardeleonortega.leemostodos.domain.model.DocumentFormat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/**
 * Three levels:
 * 1. Memory.
 * 2. Disk: cache/covers/<key>.jpg (~15 KB each).
 * 3. Extract from the document with [CoverExtractor] (slow, only once).
 *
 * Documents without a cover get a <key>.none marker so they aren't retried on every scroll.
 */
class CoverLoader(context: Context) {

    private val appContext = context.applicationContext
    private val dir = File(appContext.cacheDir, "covers")

    private val memory = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 16).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }

    /** Two at a time so fast scrolling doesn't bog the phone down. */
    private val extractions = Semaphore(permits = 2)

    init {
        // "No cover" markers are cleared on every app start, so an extractor fix (or a changed
        // file)
        // gets picked up.
        Thread {
            dir.listFiles { f -> f.name.endsWith(".none") }?.forEach { it.delete() }
        }.start()
    }

    /** Memory only, to draw already loaded covers without flicker. */
    fun cached(uri: Uri, sizeBytes: Long): Bitmap? = memory.get(key(uri, sizeBytes))

    suspend fun load(uri: Uri, format: DocumentFormat, sizeBytes: Long): Bitmap? {
        if (format == DocumentFormat.TXT) return null
        val key = key(uri, sizeBytes)
        memory.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            val file = File(dir, "$key.jpg")
            val noCover = File(dir, "$key.none")

            readFromDisk(key, file)?.let { return@withContext it }
            if (noCover.exists()) return@withContext null

            extractions.withPermit {
                // Another coroutine may have made it while we waited.
                readFromDisk(key, file)?.let { return@withPermit it }
                if (noCover.exists()) return@withPermit null

                var failed = false
                val bitmap = try {
                    CoverExtractor.extract(appContext, uri, format)
                } catch (e: CancellationException) {
                    throw e // item scrolled away; retried when it comes back
                } catch (e: Exception) {
                    Log.w(TAG, "Couldn't extract the cover of $uri ($format)", e)
                    failed = true
                    null
                } catch (e: OutOfMemoryError) {
                    Log.w(TAG, "Out of memory extracting the cover of $uri ($format)", e)
                    failed = true
                    null
                }

                dir.mkdirs()
                if (bitmap != null) {
                    // Write to a temp file and rename so a half-written cover never gets read.
                    val temp = File(dir, "$key.tmp")
                    temp.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                    temp.renameTo(file)
                    memory.put(key, bitmap)
                } else if (!failed) {
                    // Only mark "no cover" when the file really has none; on errors, retry next
                    // time.
                    noCover.createNewFile()
                }
                bitmap
            }
        }
    }

    fun clear() {
        memory.evictAll()
        dir.deleteRecursively()
    }

    private fun readFromDisk(key: String, file: File): Bitmap? {
        if (!file.exists()) return null
        // Marks it as in use for the cache limit (CacheJanitor); at most once a day per cover.
        val now = System.currentTimeMillis()
        if (now - file.lastModified() > DAY_MS) file.setLastModified(now)
        // Covers are JPEGs (no alpha), so RGB_565 halves the memory.
        val bitmap = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
        }) ?: return null
        memory.put(key, bitmap)
        return bitmap
    }

    private companion object {
        const val TAG = "CoverLoader"
        const val DAY_MS = 24 * 60 * 60 * 1000L
    }

    private fun key(uri: Uri, sizeBytes: Long): String {
        // Size is part of the key so a changed file gets a new cover.
        val digest = MessageDigest.getInstance("SHA-1").digest("$uri|$sizeBytes".toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
