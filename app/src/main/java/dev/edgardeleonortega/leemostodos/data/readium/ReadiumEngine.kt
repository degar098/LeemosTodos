package dev.edgardeleonortega.leemostodos.data.readium

import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.asset.AssetRetriever
import org.readium.r2.shared.util.getOrElse
import org.readium.r2.shared.util.http.DefaultHttpClient
import org.readium.r2.streamer.PublicationOpener
import org.readium.r2.streamer.parser.DefaultPublicationParser
import java.io.File
import java.io.IOException

/** Opens a local EPUB as a Readium [Publication]. FB2 and DOCX arrive already converted. */
class ReadiumEngine(context: Context) {

    private val appContext = context.applicationContext
    private val httpClient = DefaultHttpClient()
    private val assetRetriever = AssetRetriever(appContext.contentResolver, httpClient)

    private val publicationOpener = PublicationOpener(
        publicationParser = DefaultPublicationParser(
            appContext,
            httpClient = httpClient,
            assetRetriever = assetRetriever,
            pdfFactory = null, // PDFs use our own page viewer
        ),
    )

    suspend fun open(file: File): Publication = withContext(Dispatchers.IO) {
        val asset = assetRetriever.retrieve(file).getOrElse { error ->
            throw IOException(tr(R.string.err_read_book, error.message.orEmpty()))
        }
        publicationOpener.open(asset, allowUserInteraction = false).getOrElse { error ->
            asset.close()
            throw IOException(tr(R.string.err_book_damaged, error.message.orEmpty()))
        }
    }
}
