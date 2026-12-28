package dev.edgardeleonortega.leemostodos.ui.common

import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcons
import androidx.compose.foundation.layout.size
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcon as Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.edgardeleonortega.leemostodos.domain.model.DocumentFormat

@Composable
fun FormatIcon(format: DocumentFormat, modifier: Modifier = Modifier) {
    Icon(
        imageVector = format.icon(),
        contentDescription = format.label,
        tint = MaterialTheme.colorScheme.primary,
        modifier = modifier.size(36.dp),
    )
}

/** Colored tag with the extension; EPUB gets a book. */
fun DocumentFormat.icon(): ImageVector = when (this) {
    DocumentFormat.PDF -> PixelIcons.FormatPdf
    DocumentFormat.EPUB -> PixelIcons.FormatEpub
    DocumentFormat.FB2 -> PixelIcons.FormatFb2
    DocumentFormat.TXT -> PixelIcons.FormatTxt
    DocumentFormat.DOCX -> PixelIcons.FormatDoc
    DocumentFormat.XLSX -> PixelIcons.FormatXls
    DocumentFormat.PPTX -> PixelIcons.FormatPpt
    DocumentFormat.CBR -> PixelIcons.FormatCbr
    DocumentFormat.CBZ -> PixelIcons.FormatCbz
}
