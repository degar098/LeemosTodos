package dev.edgardeleonortega.leemostodos.ui.settings

import dev.edgardeleonortega.leemostodos.data.settings.WidgetContent

import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcons
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcon as Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import android.text.format.Formatter
import dev.edgardeleonortega.leemostodos.data.storage.CacheJanitor
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.edgardeleonortega.leemostodos.ui.theme.UiFont
import dev.edgardeleonortega.leemostodos.ui.theme.UiFontPrefs
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.edgardeleonortega.leemostodos.LeemosTodosApp
import dev.edgardeleonortega.leemostodos.ui.library.categoryLabel
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.AppLanguage
import dev.edgardeleonortega.leemostodos.i18n.AppLocale
import dev.edgardeleonortega.leemostodos.i18n.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as LeemosTodosApp).container }
    val settings = container.settings
    val folders = container.libraryFolderRepository
    val rightToLeft by settings.pagesRightToLeft.collectAsStateWithLifecycle()
    val volumeKeys by settings.volumeKeysPaging.collectAsStateWithLifecycle()
    val keepScreenOn by settings.keepScreenOn.collectAsStateWithLifecycle()
    val libraryFolders by folders.folders.collectAsStateWithLifecycle()
    val widgetContent by settings.widgetContent.collectAsStateWithLifecycle()
    // Temporary cache: extracted comics and copies, measured when the screen opens.
    val cacheContext = LocalContext.current.applicationContext
    var cacheBytes by remember { mutableStateOf<Long?>(null) }
    var clearingCache by remember { mutableStateOf(false) }
    val cacheScope = rememberCoroutineScope()
    LaunchedEffect(Unit) { cacheBytes = CacheJanitor.clearableBytes(cacheContext) }
    var showWidgetContent by remember { mutableStateOf(false) }
    val language = remember { AppLocale.current(context) }
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    var showLanguages by remember { mutableStateOf(false) }
    var showFonts by remember { mutableStateOf(false) }
    val uiFont = UiFontPrefs.current

    Scaffold(topBar = { TopAppBar(title = { Text(tr(R.string.tab_settings)) }) }) { padding ->
        LazyColumn(Modifier.padding(padding)) {
            item { SectionTitle(tr(R.string.settings_general)) }
            item {
                ListItem(
                    modifier = Modifier.clickable { showLanguages = true },
                    leadingContent = { Icon(PixelIcons.Language, contentDescription = null) },
                    headlineContent = { Text(tr(R.string.settings_language)) },
                    supportingContent = { Text(language.displayName()) },
                )
            }
            item {
                ListItem(
                    modifier = Modifier.clickable { showFonts = true },
                    leadingContent = { Icon(PixelIcons.FormatSize, contentDescription = null) },
                    headlineContent = { Text(tr(R.string.settings_ui_font)) },
                    supportingContent = { Text(uiFont.label()) },
                )
            }
            item { SectionTitle(tr(R.string.settings_reading)) }
            item {
                ListItem(
                    modifier = Modifier.clickable { settings.setPagesRightToLeft(!rightToLeft) },
                    leadingContent = { Icon(PixelIcons.Swap, contentDescription = null) },
                    headlineContent = { Text(tr(R.string.settings_manga_mode)) },
                    supportingContent = { Text(tr(R.string.settings_manga_mode_body)) },
                    trailingContent = { Switch(checked = rightToLeft, onCheckedChange = settings::setPagesRightToLeft) },
                )
            }
            item {
                ListItem(
                    modifier = Modifier.clickable { settings.setVolumeKeysPaging(!volumeKeys) },
                    leadingContent = { Icon(PixelIcons.Music, contentDescription = null) },
                    headlineContent = { Text(tr(R.string.settings_volume_keys)) },
                    supportingContent = { Text(tr(R.string.settings_volume_keys_body)) },
                    trailingContent = { Switch(checked = volumeKeys, onCheckedChange = settings::setVolumeKeysPaging) },
                )
            }
            item {
                ListItem(
                    modifier = Modifier.clickable { settings.setKeepScreenOn(!keepScreenOn) },
                    leadingContent = { Icon(PixelIcons.Phone, contentDescription = null) },
                    headlineContent = { Text(tr(R.string.settings_keep_screen_on)) },
                    supportingContent = { Text(tr(R.string.settings_keep_screen_on_body)) },
                    trailingContent = { Switch(checked = keepScreenOn, onCheckedChange = settings::setKeepScreenOn) },
                )
            }
            item {
                ListItem(
                    leadingContent = { Icon(PixelIcons.FolderOpen, contentDescription = null) },
                    headlineContent = { Text(tr(R.string.settings_library_folder)) },
                    supportingContent = {
                        Column {
                            if (libraryFolders.isEmpty()) Text(tr(R.string.library_not_set))
                            libraryFolders.forEach { folder ->
                                Text("${folder.categoryLabel()}: ${folders.readablePath(folder)}")
                            }
                            Text(
                                tr(R.string.settings_library_folder_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                )
            }
            item { SectionTitle(tr(R.string.settings_storage)) }
            item {
                val bytes = cacheBytes
                ListItem(
                    leadingContent = { Icon(PixelIcons.PieChart, contentDescription = null) },
                    headlineContent = { Text(tr(R.string.settings_cache)) },
                    supportingContent = {
                        Column {
                            Text(
                                when {
                                    bytes == null -> "…"
                                    bytes == 0L -> tr(R.string.trash_empty_short)
                                    else -> Formatter.formatShortFileSize(cacheContext, bytes)
                                },
                            )
                            Text(
                                tr(R.string.settings_cache_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    trailingContent = {
                        TextButton(
                            enabled = !clearingCache && (bytes ?: 0L) > 0L,
                            onClick = {
                                clearingCache = true
                                cacheScope.launch {
                                    CacheJanitor.clear(cacheContext)
                                    cacheBytes = CacheJanitor.clearableBytes(cacheContext)
                                    clearingCache = false
                                }
                            },
                        ) { Text(tr(R.string.clear_cache)) }
                    },
                )
            }
            item { SectionTitle(tr(R.string.settings_widget)) }
            item {
                ListItem(
                    modifier = Modifier.clickable { showWidgetContent = true },
                    leadingContent = { Icon(PixelIcons.GridView, contentDescription = null) },
                    headlineContent = { Text(tr(R.string.settings_widget_content)) },
                    supportingContent = { Text(widgetContent.label()) },
                )
            }
            item { SectionTitle(tr(R.string.settings_about)) }
            item {
                ListItem(
                    leadingContent = { Icon(PixelIcons.Info, contentDescription = null) },
                    headlineContent = { Text("${tr(R.string.app_name)} $version") },
                    supportingContent = { Text(tr(R.string.settings_about_body)) },
                )
            }
        }
    }

    if (showWidgetContent) {
        WidgetContentDialog(
            current = widgetContent,
            onDismiss = { showWidgetContent = false },
            onSelect = { selected ->
                showWidgetContent = false
                settings.setWidgetContent(selected)
            },
        )
    }

    if (showFonts) {
        FontDialog(
            current = uiFont,
            onDismiss = { showFonts = false },
            onSelect = { selected ->
                showFonts = false
                UiFontPrefs.set(context, selected)
            },
        )
    }

    if (showLanguages) {
        LanguageDialog(
            current = language,
            onDismiss = { showLanguages = false },
            onSelect = { selected ->
                showLanguages = false
                if (selected != language) context.findActivity()?.let { AppLocale.change(it, selected) }
            },
        )
    }
}

@Composable
private fun FontDialog(current: UiFont, onDismiss: () -> Unit, onSelect: (UiFont) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(R.string.settings_ui_font)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                UiFont.entries.forEach { font ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(selected = font == current, role = Role.RadioButton) { onSelect(font) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = font == current, onClick = null)
                        // Each option is rendered in its own font as a preview.
                        Text(
                            font.label(),
                            modifier = Modifier.padding(start = 12.dp),
                            fontFamily = font.family,
                            fontSize = 18.sp * font.scale,
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr(R.string.cancel)) } },
    )
}

/**
 * The widget is on the home screen where anyone can see it, so the user picks how much it shows.
 */
@Composable
private fun WidgetContentDialog(current: WidgetContent, onDismiss: () -> Unit, onSelect: (WidgetContent) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(R.string.settings_widget_content)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    tr(R.string.settings_widget_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                WidgetContent.entries.forEach { option ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(selected = option == current, role = Role.RadioButton) { onSelect(option) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == current, onClick = null)
                        Text(option.label(), modifier = Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr(R.string.cancel)) } },
    )
}

private fun WidgetContent.label(): String = when (this) {
    WidgetContent.FULL -> tr(R.string.widget_content_full)
    WidgetContent.COVERS_ONLY -> tr(R.string.widget_content_covers)
    WidgetContent.HIDDEN -> tr(R.string.widget_content_hidden)
}

private fun UiFont.label(): String = displayName ?: tr(R.string.ui_font_system)

@Composable
private fun LanguageDialog(current: AppLanguage, onDismiss: () -> Unit, onSelect: (AppLanguage) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(R.string.settings_language)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                AppLanguage.entries.forEach { language ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(selected = language == current, role = Role.RadioButton) { onSelect(language) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = language == current, onClick = null)
                        Text(language.displayName(), modifier = Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr(R.string.cancel)) } },
    )
}

/** Each language in its own name; the system option says which one it is. */
private fun AppLanguage.displayName(): String =
    if (this == AppLanguage.SYSTEM) {
        val system = AppLocale.systemLocale()
        tr(R.string.language_system, system.getDisplayLanguage(system).replaceFirstChar { it.uppercase(system) })
    } else {
        nativeName
    }

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp),
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
