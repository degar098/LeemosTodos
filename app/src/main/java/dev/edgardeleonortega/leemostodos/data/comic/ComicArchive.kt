package dev.edgardeleonortega.leemostodos.data.comic

import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.data.storage.ChannelZip
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import me.zhanghai.android.libarchive.Archive
import me.zhanghai.android.libarchive.ArchiveEntry
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.zip.ZipInputStream

/**
 * Opens comics.
 *
 * A CBZ is read in place: a zip can jump to any page, so pages are read straight from the
 * descriptor Android hands out and nothing is copied.
 * RAR can't seek to a page (solid archives especially), so a CBR (or a zip that only comes as a
 * stream) is extracted once into the app cache and reused next time. That cache keeps the comic
 * being read plus recent ones only while they fit in [CACHE_LIMIT_BYTES]: a manga volume
 * extracts to a few hundred MB.
 */
object ComicArchive {

    private const val CACHE_DIR = "comics"
    private const val MANIFEST = "pages.txt"
    private const val COMPLETE_MARKER = ".complete"
    private const val MAX_CACHED_COMICS = 2
    private const val CACHE_LIMIT_BYTES = 300L * 1024 * 1024

    /** Extractions untouched for this long are leftovers from an interrupted one. */
    private const val STALE_PARTIAL_MS = 10 * 60 * 1000L
    private const val BUFFER_SIZE = 64 * 1024

    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "avif", "heic", "heif")
    private val ZIP_MAGIC = byteArrayOf(0x50, 0x4B, 0x03, 0x04)

    private data class ExtractedPage(val fileName: String, val originalPath: String)

    suspend fun open(context: Context, uri: Uri, sizeBytes: Long): ComicDocument = withContext(Dispatchers.IO) {
        openZipInPlace(context, uri)?.let { return@withContext it }

        val root = File(context.cacheDir, CACHE_DIR)
        val dir = File(root, keyFor(uri, sizeBytes))

        val pages = if (File(dir, COMPLETE_MARKER).exists()) {
            readManifest(dir)
        } else {
            extractAll(context, uri, dir)
        }
        dir.setLastModified(System.currentTimeMillis())
        pruneCache(root, current = dir)

        if (pages.isEmpty()) throw IOException(tr(R.string.err_no_images))
        ComicDocument.create(pages.map { ComicPage.InFile(it) })
    }

    /**
     * Pages read from the zip as they're shown. Null when it isn't a zip, the descriptor can't
     * seek (a cloud or chat app) or the zip can't be listed: the extraction path copes with those.
     */
    private fun openZipInPlace(context: Context, uri: Uri): ComicDocument? {
        val resolver = context.contentResolver
        if (!ChannelZip.looksLikeZip(resolver, uri)) return null
        val zip = runCatching { ChannelZip.open(resolver, uri) }.getOrNull() ?: return null
        return try {
            val pages = zip.entries
                .filter { !it.isDirectory && !it.isEncrypted && isImage(it.name) }
                .sortedWith(compareBy(NaturalOrder) { it.name })
                .map { ComicPage.InZip(zip, it) }
                .toList()
            if (pages.isEmpty()) {
                zip.close()
                throw IOException(tr(R.string.err_no_images))
            }
            ComicDocument.create(pages, source = zip)
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            zip.close()
            null
        }
    }

    private suspend fun extractAll(context: Context, uri: Uri, dir: File): List<File> {
        dir.deleteRecursively()
        dir.mkdirs()

        // Check the content, not the extension: lots of .cbr files are really zips and vice versa.
        val extracted = if (isZip(context, uri)) {
            try {
                extractZip(context, uri, dir)
            } catch (e: Exception) {
                // ZipInputStream chokes on some zips (non-UTF-8 names, STORED entries with a data
                // descriptor). libarchive copes.
                dir.listFiles()?.forEach { it.delete() }
                extractWithLibarchive(context, uri, dir)
            }
        } else {
            extractWithLibarchive(context, uri, dir)
        }

        val sorted = extracted.sortedWith(compareBy(NaturalOrder) { it.originalPath })
        File(dir, MANIFEST).writeText(
            sorted.joinToString("\n") { "${it.fileName}\t${it.originalPath}" },
        )
        File(dir, COMPLETE_MARKER).createNewFile()
        return sorted.map { File(dir, it.fileName) }
    }

    private suspend fun extractZip(context: Context, uri: Uri, dir: File): List<ExtractedPage> {
        val result = mutableListOf<ExtractedPage>()
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException(tr(R.string.err_open_file))
        ZipInputStream(BufferedInputStream(input, BUFFER_SIZE)).use { zip ->
            while (true) {
                currentCoroutineContext().ensureActive()
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory || !isImage(entry.name)) continue
                val fileName = "${result.size}.${extensionOf(entry.name)}"
                FileOutputStream(File(dir, fileName)).use { zip.copyTo(it, BUFFER_SIZE) }
                result += ExtractedPage(fileName, entry.name)
            }
        }
        return result
    }

    /** CBR (RAR4/RAR5), CB7 and anything else libarchive supports. */
    private suspend fun extractWithLibarchive(context: Context, uri: Uri, dir: File): List<ExtractedPage> {
        val result = mutableListOf<ExtractedPage>()
        val pfd = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw IOException(tr(R.string.err_open_file))

        pfd.use {
            val archive = Archive.readNew()
            try {
                Archive.setCharset(archive, "UTF-8".toByteArray())
                Archive.readSupportFilterAll(archive)
                Archive.readSupportFormatAll(archive)
                Archive.readOpenFd(archive, pfd.fd, BUFFER_SIZE.toLong())

                while (true) {
                    currentCoroutineContext().ensureActive()
                    val entry = Archive.readNextHeader(archive)
                    if (entry == 0L) break // end of archive

                    val name = ArchiveEntry.pathnameUtf8(entry)
                        ?: ArchiveEntry.pathname(entry)?.toString(Charsets.UTF_8)
                        ?: continue
                    // Unread entry data is skipped by readNextHeader.
                    if (ArchiveEntry.filetype(entry) != ArchiveEntry.AE_IFREG || !isImage(name)) continue

                    val fileName = "${result.size}.${extensionOf(name)}"
                    ArchiveData.writeTo(archive, File(dir, fileName))
                    result += ExtractedPage(fileName, name)
                }
            } finally {
                Archive.free(archive)
            }
        }
        return result
    }

    private fun readManifest(dir: File): List<File> =
        File(dir, MANIFEST).readLines()
            .filter { it.isNotBlank() }
            .map { File(dir, it.substringBefore('\t')) }

    /**
     * Keeps [current], then the most recent finished extractions while the total stays under
     * [CACHE_LIMIT_BYTES] (at most [MAX_CACHED_COMICS] comics). [current] null: called from the
     * startup cleanup, which keeps the latest comic whatever its size (it's probably the one being
     * read, and extracting it again is slow) and clears extractions that were interrupted.
     */
    fun pruneCache(root: File, current: File? = null) {
        val dirs = root.listFiles()?.filter { it.isDirectory } ?: return
        val keep = current ?: dirs.filter { File(it, COMPLETE_MARKER).exists() }.maxByOrNull { it.lastModified() }
        var total = keep?.let(::sizeOf) ?: 0L
        var kept = if (keep != null) 1 else 0
        val now = System.currentTimeMillis()
        dirs.filter { it != keep }
            .sortedByDescending { it.lastModified() }
            .forEach { dir ->
                val complete = File(dir, COMPLETE_MARKER).exists()
                if (!complete) {
                    // Possibly being extracted right now; only old leftovers go.
                    if (now - dir.lastModified() > STALE_PARTIAL_MS) dir.deleteRecursively()
                    return@forEach
                }
                val size = sizeOf(dir)
                if (kept < MAX_CACHED_COMICS && total + size <= CACHE_LIMIT_BYTES) {
                    total += size
                    kept++
                } else {
                    dir.deleteRecursively()
                }
            }
    }

    /**
     * Deletes the extracted pages of a comic the user just finished: it's unlikely to be opened
     * again soon, and a volume takes a few hundred MB. Call after its document is closed.
     */
    fun evict(context: Context, uri: Uri, sizeBytes: Long) {
        File(cacheRoot(context), keyFor(uri, sizeBytes)).deleteRecursively()
    }

    private fun keyFor(uri: Uri, sizeBytes: Long): String = Integer.toHexString("$uri|$sizeBytes".hashCode())

    /** The comics cache folder, for the cleanup and the size shown in Settings. */
    fun cacheRoot(context: Context): File = File(context.cacheDir, CACHE_DIR)

    private fun sizeOf(dir: File): Long = dir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }

    private fun isZip(context: Context, uri: Uri): Boolean {
        val header = ByteArray(ZIP_MAGIC.size)
        val read = context.contentResolver.openInputStream(uri)?.use { it.read(header) } ?: return false
        return read == header.size && header.contentEquals(ZIP_MAGIC)
    }

    private fun isImage(path: String): Boolean {
        val name = path.substringAfterLast('/').substringAfterLast('\\')
        if (name.startsWith(".") || path.contains("__MACOSX")) return false
        return extensionOf(name) in IMAGE_EXTENSIONS
    }

    private fun extensionOf(path: String): String = path.substringAfterLast('.', "").lowercase()
}

/** "page2" before "page10". */
object NaturalOrder : Comparator<String> {
    override fun compare(a: String, b: String): Int {
        var i = 0
        var j = 0
        while (i < a.length && j < b.length) {
            val ca = a[i]
            val cb = b[j]
            if (ca.isDigit() && cb.isDigit()) {
                var endA = i
                while (endA < a.length && a[endA].isDigit()) endA++
                var endB = j
                while (endB < b.length && b[endB].isDigit()) endB++
                val numA = a.substring(i, endA).trimStart('0')
                val numB = b.substring(j, endB).trimStart('0')
                if (numA.length != numB.length) return numA.length - numB.length
                val cmp = numA.compareTo(numB)
                if (cmp != 0) return cmp
                i = endA
                j = endB
            } else {
                val cmp = ca.lowercaseChar().compareTo(cb.lowercaseChar())
                if (cmp != 0) return cmp
                i++
                j++
            }
        }
        return (a.length - i) - (b.length - j)
    }
}
