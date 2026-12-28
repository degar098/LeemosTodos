package dev.edgardeleonortega.leemostodos.ui.reader

import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/**
 * Volume keys turn pages. The open reader registers a handler, and the activity forwards keys
 * only when the setting is on; elsewhere (or with it off) they change the volume as usual.
 */
object ReaderKeys {
    @Volatile
    var pageTurner: ((forward: Boolean) -> Unit)? = null

    /** true if the key turned a page and shouldn't change the volume. */
    fun handle(event: KeyEvent, enabled: Boolean): Boolean {
        val turner = pageTurner ?: return false
        if (!enabled) return false
        val forward = when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_DOWN -> true // volume down = next page
            KeyEvent.KEYCODE_VOLUME_UP -> false
            else -> return false
        }
        if (event.action == KeyEvent.ACTION_DOWN) turner(forward)
        return true // consume ACTION_UP too so there's no beep or volume change
    }
}

/** While in composition, volume keys call [onTurn] (true = forward). */
@Composable
fun VolumeKeyPaging(onTurn: (forward: Boolean) -> Unit) {
    val current by rememberUpdatedState(onTurn)
    DisposableEffect(Unit) {
        val turner: (Boolean) -> Unit = { current(it) }
        ReaderKeys.pageTurner = turner
        onDispose { if (ReaderKeys.pageTurner === turner) ReaderKeys.pageTurner = null }
    }
}
