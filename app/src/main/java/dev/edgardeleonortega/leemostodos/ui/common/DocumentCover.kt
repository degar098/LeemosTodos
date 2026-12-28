package dev.edgardeleonortega.leemostodos.ui.common

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcon as Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.edgardeleonortega.leemostodos.LeemosTodosApp
import dev.edgardeleonortega.leemostodos.domain.model.DocumentFormat

/** Shows the format icon on a neutral background while loading, or when there's no cover (TXT). */
@Composable
fun DocumentCover(
    uri: Uri,
    format: DocumentFormat,
    sizeBytes: Long,
    modifier: Modifier = Modifier,
    iconSize: Dp = 28.dp,
) {
    val context = LocalContext.current
    val loader = remember { (context.applicationContext as LeemosTodosApp).container.coverLoader }

    // Already in memory: draw it on the first frame, no flicker.
    val cover by produceState<ImageBitmap?>(
        initialValue = remember(uri, sizeBytes) { loader.cached(uri, sizeBytes)?.asImageBitmap() },
        uri, format, sizeBytes,
    ) {
        if (value == null) value = loader.load(uri, format, sizeBytes)?.asImageBitmap()
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val image = cover
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            Icon(
                imageVector = format.icon(),
                contentDescription = format.label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
