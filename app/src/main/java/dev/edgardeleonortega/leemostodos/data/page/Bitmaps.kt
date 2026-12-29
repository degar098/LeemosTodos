package dev.edgardeleonortega.leemostodos.data.page

import android.graphics.Bitmap
import android.os.Build

/**
 * Hardware bitmaps live in GPU memory, so they don't count toward the heap limit (which is what
 * causes the OOMs). Left as is if the device can't.
 */
fun Bitmap.toDisplayBitmap(): Bitmap {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || config == Bitmap.Config.HARDWARE) return this
    val hardware = runCatching { copy(Bitmap.Config.HARDWARE, false) }.getOrNull() ?: return this
    recycle()
    return hardware
}

/** Hardware bitmaps don't always report their size. */
val Bitmap.cacheBytes: Int get() = width * height * 4
