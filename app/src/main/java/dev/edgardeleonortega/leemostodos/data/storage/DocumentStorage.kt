package dev.edgardeleonortega.leemostodos.data.storage

import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import dev.edgardeleonortega.leemostodos.data.comic.ComicArchive
import dev.edgardeleonortega.leemostodos.data.comic.ComicDocument
import dev.edgardeleonortega.leemostodos.data.comic.NextVolume
import dev.edgardeleonortega.leemostodos.data.epub.EpubFiles
import dev.edgardeleonortega.leemostodos.data.fb2.Fb2Book
import dev.edgardeleonortega.leemostodos.data.office.OfficeFiles
import dev.edgardeleonortega.leemostodos.data.office.pptx.PptxDocument
import dev.edgardeleonortega.leemostodos.data.office.xlsx.XlsxWorkbook
import dev.edgardeleonortega.leemostodos.data.pdf.PdfDocument
import dev.edgardeleonortega.leemostodos.domain.model.DocumentFormat
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DocumentInfo(
    val uri: Uri,
    val displayName: String?,
    val sizeBytes: Long,
    val format: DocumentFormat?,
)

/**
 * Documents come through Android (content:// URIs): from the library folder the user chose, the
 * "Open file" picker or "Open with" in another app. The app never reads storage by path.
 */
class DocumentStorage(context: Context) {

    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver

    /** Keeps access across app and device restarts. */
    fun takePersistablePermission(uri: Uri): Boolean = try {
        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        true
    } catch (e: Exception) {
        // "Open with" URIs only come with a temporary grant.
        false
    }

    fun hasPersistedReadPermission(uri: Uri): Boolean =
        resolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission }

    fun releasePersistablePermission(uri: Uri) {
        try {
            resolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {
        }
    }

    /** Null if the file can't be read anymore (deleted or no permission). */
    suspend fun inspect(uri: Uri): DocumentInfo? = withContext(Dispatchers.IO) {
        if (!canRead(uri)) return@withContext null

        var name: String? = null
        var size = -1L
        try {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null, null, null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIndex >= 0 && !cursor.isNull(nameIndex)) name = cursor.getString(nameIndex)
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
                }
            }
        } catch (_: Exception) {
        }
        if (name == null) name = uri.lastPathSegment?.substringAfterLast('/')
        if (size < 0 && uri.scheme == "file") size = uri.path?.let { File(it).length() } ?: -1L

        val mime = runCatching { resolver.getType(uri) }.getOrNull()
        DocumentInfo(
            uri = uri,
            displayName = name,
            sizeBytes = size,
            format = FormatDetector.detect(resolver, uri, name, mime),
        )
    }

    suspend fun readText(uri: Uri): TextContent = withContext(Dispatchers.IO) {
        val stream = resolver.openInputStream(uri) ?: error(tr(R.string.err_open_file))
        stream.use { TextDecoder.load(it) }
    }

    /**
     * PdfRenderer needs a seekable descriptor. Some providers (cloud, attachments) hand out a pipe,
     * so the file gets copied to the cache first.
     */
    suspend fun openPdf(uri: Uri): PdfDocument = withContext(Dispatchers.IO) {
        val direct = resolver.openFileDescriptor(uri, "r") ?: throw IOException(tr(R.string.err_open_pdf))
        try {
            PdfDocument.open(direct)
        } catch (e: SecurityException) {
            throw e // password-protected: copying won't help
        } catch (e: Exception) {
            PdfDocument.open(copyToCache(uri, "pdf"))
        }
    }

    suspend fun openComic(uri: Uri, sizeBytes: Long): ComicDocument =
        ComicArchive.open(appContext, uri, sizeBytes)

    fun evictComic(uri: Uri, sizeBytes: Long) = ComicArchive.evict(appContext, uri, sizeBytes)

    fun nextVolume(uri: Uri): NextVolume.Next? = NextVolume.after(appContext, uri)

    suspend fun openPptx(uri: Uri, sizeBytes: Long): PptxDocument = PptxDocument.open(appContext, uri, sizeBytes)

    suspend fun openXlsx(uri: Uri, sizeBytes: Long): XlsxWorkbook = withContext(Dispatchers.IO) {
        val pkg = OfficeFiles.openPackage(appContext, uri, sizeBytes, "xlsx")
        try {
            XlsxWorkbook.open(pkg).also { if (it.sheets.isEmpty()) throw IOException(tr(R.string.err_xlsx_no_visible_sheets)) }
        } catch (e: Exception) {
            pkg.close()
            throw e
        }
    }

    /** Local EPUB for Readium: the cached copy, or the FB2/DOCX conversion. */
    suspend fun bookFile(uri: Uri, format: DocumentFormat, sizeBytes: Long, title: String): File = when (format) {
        DocumentFormat.EPUB -> EpubFiles.cachedCopy(appContext, uri, sizeBytes)
        DocumentFormat.FB2 -> Fb2Book.cachedEpub(appContext, uri, sizeBytes, title)
        DocumentFormat.DOCX -> OfficeFiles.docxAsEpub(appContext, uri, sizeBytes, title)
        else -> throw IllegalArgumentException("${format.name} no se abre con el lector de libros")
    }

    private fun copyToCache(uri: Uri, extension: String): ParcelFileDescriptor {
        val dir = File(appContext.cacheDir, "documents").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() } // keep only the latest copy
        val file = File(dir, "doc_${uri.toString().hashCode()}.$extension")
        val input = resolver.openInputStream(uri) ?: throw IOException(tr(R.string.err_read_file))
        input.use { source -> file.outputStream().use { source.copyTo(it) } }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    private fun canRead(uri: Uri): Boolean = try {
        resolver.openInputStream(uri)?.use { true } ?: false
    } catch (_: Exception) {
        false
    }
}
