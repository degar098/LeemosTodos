package dev.edgardeleonortega.leemostodos.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import dev.edgardeleonortega.leemostodos.MainActivity
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.data.settings.WidgetContent
import dev.edgardeleonortega.leemostodos.domain.model.DocumentFormat
import dev.edgardeleonortega.leemostodos.i18n.tr

/**
 * "Continue reading" on the home screen: the unfinished recent documents, like the row at the top
 * of the library. The layout follows the widget's size:
 * - small (2x2): the latest one, big;
 * - wide (4x1, 4x2): a row of covers;
 * - tall (4x3 and up): a list with title, format and progress.
 * What it shows about the files depends on Settings > Widget (see [WidgetContent]).
 */
class ReadingWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(setOf(SMALL, WIDE, WIDER, TALL))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val source = WidgetData.source(context)
        // Read once before drawing so the first frame isn't empty, then follow the live data
        // while the widget session is open.
        val initial = source.current()
        provideContent {
            val data by remember { source.flow() }.collectAsState(initial)
            WidgetContentView(data)
        }
    }

    companion object {
        val SMALL = DpSize(100.dp, 100.dp)
        val WIDE = DpSize(220.dp, 100.dp)
        val WIDER = DpSize(300.dp, 100.dp)
        val TALL = DpSize(220.dp, 220.dp)
    }
}

// --- colors: the app's palette, day and night ---------------------------------------------------

private object WidgetColors {
    val background = ColorProvider(day = Color(0xFFFBF6EA), night = Color(0xFF1A1D2E))
    val card = ColorProvider(day = Color(0xFFF1E8D4), night = Color(0xFF232842))
    val text = ColorProvider(day = Color(0xFF1B1B1F), night = Color(0xFFF1EFE6))
    val textSoft = ColorProvider(day = Color(0xFF5A5446), night = Color(0xFFA9AFC7))
    val accent = ColorProvider(day = Color(0xFF2D3557), night = Color(0xFFF6C445))
    val track = ColorProvider(day = Color(0xFFE1D4B6), night = Color(0xFF333A5E))
}

@Composable
private fun WidgetContentView(data: WidgetData) {
    val size = LocalSize.current
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(20.dp)
            .background(WidgetColors.background)
            .padding(10.dp),
    ) {
        when {
            data.mode == WidgetContent.HIDDEN -> HiddenView(data)
            data.items.isEmpty() -> EmptyView()
            size.width < ReadingWidget.WIDE.width -> SingleView(data.items.first(), showTitle = data.showTitles)
            size.height < ReadingWidget.TALL.height -> RowView(data, count = if (size.width >= ReadingWidget.WIDER.width) 4 else 3)
            else -> ListView(data)
        }
    }
}

/** "Continue reading" with the app's pixel library icon; opens the app. */
@Composable
private fun Header() {
    val context = LocalContext.current
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(start = 2.dp, bottom = 6.dp).clickable(openApp(context)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(ImageProvider(R.drawable.widget_ic_library), contentDescription = null, modifier = GlanceModifier.size(18.dp))
        Spacer(GlanceModifier.width(6.dp))
        Text(
            tr(R.string.continue_reading),
            style = TextStyle(color = WidgetColors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
    }
}

/** 2x2: the latest document, cover filling the widget, progress underneath. */
@Composable
private fun SingleView(item: WidgetItem, showTitle: Boolean) {
    val context = LocalContext.current
    Column(
        modifier = GlanceModifier.fillMaxSize().clickable(openDocument(context, item.uri)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Cover(item, GlanceModifier.fillMaxWidth().defaultWeight())
        Spacer(GlanceModifier.height(6.dp))
        if (showTitle) {
            Text(item.title, style = TextStyle(color = WidgetColors.text, fontSize = 11.sp, fontWeight = FontWeight.Medium), maxLines = 1)
            Spacer(GlanceModifier.height(3.dp))
        }
        Progress(item.progress)
    }
}

/** Wide and short: header and a row of covers. */
@Composable
private fun RowView(data: WidgetData, count: Int) {
    val context = LocalContext.current
    Column(GlanceModifier.fillMaxSize()) {
        Header()
        Row(GlanceModifier.fillMaxWidth().defaultWeight()) {
            val shown = data.items.take(count)
            for (index in 0 until count) {
                val item = shown.getOrNull(index)
                // Empty slots keep the covers the same width whatever the count.
                Column(
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight().padding(horizontal = 3.dp)
                        .let { if (item != null) it.clickable(openDocument(context, item.uri)) else it },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (item != null) {
                        Cover(item, GlanceModifier.fillMaxWidth().defaultWeight())
                        Spacer(GlanceModifier.height(4.dp))
                        if (data.showTitles) {
                            Text(item.title, style = TextStyle(color = WidgetColors.text, fontSize = 10.sp), maxLines = 1)
                            Spacer(GlanceModifier.height(2.dp))
                        }
                        Progress(item.progress)
                    }
                }
            }
        }
    }
}

/** 4x3 and up: header and a scrollable list, like the cards in the library. */
@Composable
private fun ListView(data: WidgetData) {
    val context = LocalContext.current
    Column(GlanceModifier.fillMaxSize()) {
        Header()
        LazyColumn(GlanceModifier.fillMaxWidth().defaultWeight()) {
            items(data.items, itemId = { it.uri.hashCode().toLong() }) { item ->
                Column(GlanceModifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().cornerRadius(12.dp).background(WidgetColors.card).padding(8.dp)
                            .clickable(openDocument(context, item.uri)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Cover(item, GlanceModifier.width(40.dp).height(58.dp))
                        Spacer(GlanceModifier.width(10.dp))
                        Column(GlanceModifier.defaultWeight()) {
                            if (data.showTitles) {
                                Text(item.title, style = TextStyle(color = WidgetColors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold), maxLines = 2)
                                Spacer(GlanceModifier.height(2.dp))
                            }
                            Text(
                                if (data.showTitles) "${item.percent}% · ${item.format.label}" else "${item.percent}%",
                                style = TextStyle(color = WidgetColors.textSoft, fontSize = 11.sp),
                                maxLines = 1,
                            )
                            Spacer(GlanceModifier.height(5.dp))
                            Progress(item.progress)
                        }
                    }
                }
            }
        }
    }
}

/** Privacy mode: nothing about the files, just a way back to the latest one. */
@Composable
private fun HiddenView(data: WidgetData) {
    val context = LocalContext.current
    val latest = data.items.firstOrNull()
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .clickable(if (latest != null) openDocument(context, latest.uri) else openApp(context)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(ImageProvider(R.drawable.widget_ic_library), contentDescription = null, modifier = GlanceModifier.size(36.dp))
        Spacer(GlanceModifier.height(6.dp))
        Text(
            tr(R.string.continue_reading),
            style = TextStyle(color = WidgetColors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptyView() {
    val context = LocalContext.current
    Column(
        modifier = GlanceModifier.fillMaxSize().clickable(openApp(context)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(ImageProvider(R.drawable.widget_ic_library), contentDescription = null, modifier = GlanceModifier.size(32.dp))
        Spacer(GlanceModifier.height(6.dp))
        Text(
            tr(R.string.widget_empty_title),
            style = TextStyle(color = WidgetColors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
        Text(tr(R.string.widget_empty_body), style = TextStyle(color = WidgetColors.textSoft, fontSize = 11.sp), maxLines = 2)
    }
}

/** The cover, or the format's pixel icon on a card when there's none (TXT, no cover found). */
@Composable
private fun Cover(item: WidgetItem, modifier: GlanceModifier) {
    val cover = item.cover
    if (cover != null) {
        Image(
            provider = ImageProvider(cover),
            contentDescription = null,
            modifier = modifier.cornerRadius(6.dp),
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(modifier.cornerRadius(6.dp).background(WidgetColors.card), contentAlignment = Alignment.Center) {
            Image(ImageProvider(item.format.widgetIcon()), contentDescription = null, modifier = GlanceModifier.size(28.dp))
        }
    }
}

@Composable
private fun Progress(progress: Float) {
    LinearProgressIndicator(
        progress = progress,
        modifier = GlanceModifier.fillMaxWidth().height(4.dp).cornerRadius(2.dp),
        color = WidgetColors.accent,
        backgroundColor = WidgetColors.track,
    )
}

// --- actions --------------------------------------------------------------------------------------

private fun openApp(context: Context): Action =
    actionStartActivity(Intent(context, MainActivity::class.java))

/** Opens [uri] in the reader. MainActivity checks it's a recent document before opening it. */
private fun openDocument(context: Context, uri: String): Action =
    actionStartActivity(
        Intent(context, MainActivity::class.java)
            .setAction(MainActivity.ACTION_OPEN_RECENT)
            .putExtra(MainActivity.EXTRA_RECENT_URI, uri)
            // One PendingIntent per document (extras alone don't make them different).
            .setData(Uri.parse("leemostodos-widget://open/${Uri.encode(uri)}"))
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
    )

private fun DocumentFormat.widgetIcon(): Int = when (this) {
    DocumentFormat.PDF -> R.drawable.widget_ic_fmt_pdf
    DocumentFormat.EPUB -> R.drawable.widget_ic_fmt_epub
    DocumentFormat.FB2 -> R.drawable.widget_ic_fmt_fb2
    DocumentFormat.TXT -> R.drawable.widget_ic_fmt_txt
    DocumentFormat.DOCX -> R.drawable.widget_ic_fmt_doc
    DocumentFormat.XLSX -> R.drawable.widget_ic_fmt_xls
    DocumentFormat.PPTX -> R.drawable.widget_ic_fmt_ppt
    DocumentFormat.CBR -> R.drawable.widget_ic_fmt_cbr
    DocumentFormat.CBZ -> R.drawable.widget_ic_fmt_cbz
}

/** One document on the widget. [cover] is already scaled down for the widget's memory limit. */
data class WidgetItem(
    val uri: String,
    val title: String,
    val format: DocumentFormat,
    val progress: Float,
    val cover: Bitmap?,
) {
    val percent: Int get() = (progress * 100).toInt()
}
