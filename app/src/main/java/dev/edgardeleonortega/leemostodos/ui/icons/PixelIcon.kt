package dev.edgardeleonortega.leemostodos.ui.icons

import androidx.compose.foundation.Image
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Drop-in for Material's Icon. Pixel icons keep their own colors: [tint] is accepted so call
 * sites don't change, but only its alpha is used, so disabled buttons still look dimmed.
 */
@Composable
fun PixelIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") tint: Color = Color.Unspecified,
) {
    Image(
        imageVector = imageVector,
        contentDescription = contentDescription,
        modifier = modifier,
        alpha = LocalContentColor.current.alpha,
    )
}
