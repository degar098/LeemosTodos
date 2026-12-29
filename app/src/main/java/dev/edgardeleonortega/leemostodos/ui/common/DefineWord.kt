package dev.edgardeleonortega.leemostodos.ui.common

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr

/**
 * Sends the word to whatever dictionary/translation apps are installed (same "process text" action
 * as the selection menu), so the app itself never needs internet. One app opens directly, several
 * get a chooser, none shows a message. Needs the <queries> entry in the manifest or Android 11+
 * hides them.
 */
fun defineWord(context: Context, word: String) {
    val text = word.trim().takeIf { it.isNotEmpty() } ?: return
    val intent = Intent(Intent.ACTION_PROCESS_TEXT)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_PROCESS_TEXT, text)
        .putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)
    val apps = context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        .filter { it.activityInfo.packageName != context.packageName }
    try {
        when (apps.size) {
            0 -> Toast.makeText(context, tr(R.string.no_dictionary_app), Toast.LENGTH_LONG).show()
            1 -> {
                val app = apps[0].activityInfo
                context.startActivity(intent.setComponent(ComponentName(app.packageName, app.name)).newTaskIfNeeded(context))
            }
            else -> context.startActivity(Intent.createChooser(intent, tr(R.string.define_with)).newTaskIfNeeded(context))
        }
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, tr(R.string.no_dictionary_app), Toast.LENGTH_LONG).show()
    }
}

private fun Intent.newTaskIfNeeded(context: Context): Intent =
    if (context is android.app.Activity) this else addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
