package dev.edgardeleonortega.leemostodos.data.office

import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.content.Context
import android.net.Uri
import dev.edgardeleonortega.leemostodos.data.book.EpubWriter
import dev.edgardeleonortega.leemostodos.data.office.docx.DocxConverter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/** Opening Office files (in place when possible) and the DOCX -> EPUB conversion. */
object OfficeFiles {

    private const val COPY_DIR = "office"
    private const val DOCX_EPUB_DIR = "docxepub"
    private const val MAX_COPIES = 4
    private const val MAX_EPUBS = 3
    /** Bump when the conversion changes so stale cached EPUBs aren't used. */
    private const val DOCX_CONVERSION_VERSION = 3 // 3: only safe link targets

    /**
     * Office files are zips and need random access: read in place from Android's descriptor,
     * or from a cached copy when the descriptor can't seek (a cloud or chat app).
     */
    suspend fun openPackage(context: Context, uri: Uri, sizeBytes: Long, extension: String): OoxmlPackage =
        withContext(Dispatchers.IO) {
            OoxmlPackage.open(context.contentResolver, uri)
                ?: OoxmlPackage.open(cachedCopy(context, uri, sizeBytes, extension))
        }

    /** Reused if present. */
    private fun cachedCopy(context: Context, uri: Uri, sizeBytes: Long, extension: String): File {
        val dir = File(context.cacheDir, COPY_DIR).apply { mkdirs() }
        val file = File(dir, "${key("$uri|$sizeBytes")}.$extension")
        if (!file.exists() || file.length() == 0L) {
            val temp = File(dir, file.name + ".tmp")
            val input = context.contentResolver.openInputStream(uri) ?: throw IOException(tr(R.string.err_read_file))
            input.use { source -> temp.outputStream().use { source.copyTo(it) } }
            if (!temp.renameTo(file)) {
                temp.delete()
                throw IOException(tr(R.string.err_prepare_file))
            }
        }
        file.setLastModified(System.currentTimeMillis())
        prune(dir, keep = MAX_COPIES) { !it.name.endsWith(".tmp") }
        return file
    }

    /** Converted once and cached. */
    suspend fun docxAsEpub(context: Context, uri: Uri, sizeBytes: Long, fallbackTitle: String): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, DOCX_EPUB_DIR).apply { mkdirs() }
            val id = key("$uri|$sizeBytes|v$DOCX_CONVERSION_VERSION")
            val epub = File(dir, "$id.epub")
            if (!epub.exists() || epub.length() == 0L) {
                // The DOCX is read in place when Android's descriptor can seek; otherwise a copy
                // is made for the conversion and deleted afterwards.
                val docx = File(dir, "$id.docx")
                val temp = File(dir, "$id.tmp")
                try {
                    val pkg = OoxmlPackage.open(context.contentResolver, uri) ?: run {
                        val input = context.contentResolver.openInputStream(uri) ?: throw IOException(tr(R.string.err_read_file))
                        input.use { source -> docx.outputStream().use { source.copyTo(it) } }
                        OoxmlPackage.open(docx)
                    }
                    // Write the EPUB while the DOCX is still open: images are streamed straight
                    // from it.
                    pkg.use { pkg ->
                        val book = DocxConverter.convert(pkg)
                        EpubWriter.write(temp, book, fallbackTitle, identifier = "urn:leemostodos:docx:$id")
                    }
                    if (!temp.renameTo(epub)) throw IOException(tr(R.string.err_save_document))
                } finally {
                    docx.delete() // only ever our own copy
                    temp.delete()
                }
            }
            epub.setLastModified(System.currentTimeMillis())
            prune(dir, keep = MAX_EPUBS) { it.name.endsWith(".epub") }
            epub
        }

    private fun key(text: String): String =
        MessageDigest.getInstance("SHA-1").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

    private fun prune(dir: File, keep: Int, filter: (File) -> Boolean) {
        dir.listFiles()?.filter(filter)
            ?.sortedByDescending { it.lastModified() }
            ?.drop(keep)
            ?.forEach { it.delete() }
    }
}
