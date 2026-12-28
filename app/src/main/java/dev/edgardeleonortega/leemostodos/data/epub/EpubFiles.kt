package dev.edgardeleonortega.leemostodos.data.epub

import android.content.Context
import android.net.Uri
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.zip.ZipFile

/** Cached EPUB copies for Readium, and the path resolver the cover extractor uses. */
object EpubFiles {
    private const val CACHE_DIR = "epub"
    private const val MAX_CACHED_BOOKS = 3

    /** Readium needs a real file, not a content:// URI: a cached copy, reused if present. Rejects DRM. */
    suspend fun cachedCopy(context: Context, uri: Uri, sizeBytes: Long): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, CACHE_DIR).apply { mkdirs() }
        val key = MessageDigest.getInstance("SHA-1")
            .digest("$uri|$sizeBytes".toByteArray())
            .joinToString("") { "%02x".format(it) }
        val file = File(dir, "$key.epub")

        if (!file.exists() || file.length() == 0L) {
            val temp = File(dir, "$key.tmp")
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException(tr(R.string.err_read_file))
            input.use { source -> temp.outputStream().use { source.copyTo(it) } }
            temp.renameTo(file)
        }
        file.setLastModified(System.currentTimeMillis())

        // Keep only the most recent books.
        dir.listFiles { f -> f.name.endsWith(".epub") }
            ?.sortedByDescending { it.lastModified() }
            ?.drop(MAX_CACHED_BOOKS)
            ?.forEach { it.delete() }

        ZipFile(file).use { checkNotDrm(it) }
        file
    }

    /**
     * DRM'd EPUBs (Adobe, LCP) encrypt chapters with AES. Font obfuscation also uses
     * encryption.xml but doesn't block reading, so it's allowed.
     */
    private fun checkNotDrm(zip: ZipFile) {
        if (zip.getEntry("META-INF/rights.xml") != null) throw IOException(DRM_MESSAGE)
        val encryption = readEntry(zip, "META-INF/encryption.xml")?.toString(Charsets.UTF_8) ?: return
        if (Regex("Algorithm\\s*=\\s*\"[^\"]*xmlenc#aes").containsMatchIn(encryption)) {
            throw IOException(DRM_MESSAGE)
        }
    }

    // A getter, not a const, so it follows the selected language.
    private val DRM_MESSAGE: String
        get() = tr(R.string.err_epub_drm)

    private fun readEntry(zip: ZipFile, name: String): ByteArray? {
        val entry = zip.getEntry(name)
            ?: zip.entries().asSequence().firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?: return null
        return zip.getInputStream(entry).use { it.readBytes() }
    }

    /** "OEBPS" + "../Images/cover%201.jpg" -> "Images/cover 1.jpg" */
    fun resolvePath(baseDir: String, href: String): String {
        val segments = ArrayDeque<String>()
        if (baseDir.isNotEmpty()) baseDir.split('/').forEach { segments.addLast(it) }
        Uri.decode(href.substringBefore('#')).split('/').forEach { part ->
            when (part) {
                "", "." -> Unit
                ".." -> segments.removeLastOrNull()
                else -> segments.addLast(part)
            }
        }
        return segments.joinToString("/")
    }
}
