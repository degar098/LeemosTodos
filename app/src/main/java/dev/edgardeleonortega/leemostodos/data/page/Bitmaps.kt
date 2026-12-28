package dev.edgardeleonortega.leemostodos.data.page

import android.graphics.Bitmap
import android.os.Build

/**
 * Moves page bitmaps to GPU memory (hardware config) so they don't count toward the app's
 * heap limit, which is what triggers OOM crashes. Left as is if the device can't.
 */
fun Bitmap.toDisplayBitmap(): Bitmap {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || config == Bitmap.Config.HARDWARE) return this
    val hardware = runCatching { copy(Bitmap.Config.HARDWARE, false) }.getOrNull() ?: return this
    recycle()
    return hardware
}

/** Hardware bitmaps don't always report their size. */
val Bitmap.cacheBytes: Int get() = width * height * 4
