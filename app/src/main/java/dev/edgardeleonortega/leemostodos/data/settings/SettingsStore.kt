package dev.edgardeleonortega.leemostodos.data.settings

import android.content.Context
import androidx.core.content.edit
import dev.edgardeleonortega.leemostodos.domain.model.LibraryCategory
import dev.edgardeleonortega.leemostodos.domain.model.LibraryFolder
import dev.edgardeleonortega.leemostodos.domain.model.PageLayout
import dev.edgardeleonortega.leemostodos.domain.model.ReaderFont
import dev.edgardeleonortega.leemostodos.domain.model.ReaderPrefs
import dev.edgardeleonortega.leemostodos.domain.model.ReaderTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** App settings in SharedPreferences, to avoid another dependency. */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _libraryFolders = MutableStateFlow(loadLibraryFolders())

    /** Library folders in the order they were added, each chosen in Android's folder picker. */
    val libraryFolders: StateFlow<List<LibraryFolder>> = _libraryFolders.asStateFlow()

    fun setLibraryFolders(folders: List<LibraryFolder>) {
        val json = JSONArray()
        folders.forEach { folder ->
            json.put(
                JSONObject()
                    .put("uri", folder.treeUri)
                    .put("name", folder.name)
                    .put("category", folder.category.key)
                    .putOpt("label", folder.customLabel),
            )
        }
        prefs.edit {
            putString(KEY_LIBRARY_FOLDERS, json.toString())
            remove(KEY_LIBRARY_TREE)
            if (folders.isNotEmpty()) remove(KEY_LEGACY_LIBRARY_PATH)
        }
        _libraryFolders.value = folders
    }

    /** The previous version had a single folder; it becomes the first one, with no category yet. */
    private fun loadLibraryFolders(): List<LibraryFolder> {
        val saved = prefs.getString(KEY_LIBRARY_FOLDERS, null)
        if (saved == null) {
            val single = prefs.getString(KEY_LIBRARY_TREE, null) ?: return emptyList()
            return listOf(LibraryFolder(treeUri = single, name = "", category = LibraryCategory.OTHER))
        }
        return runCatching {
            val json = JSONArray(saved)
            List(json.length()) { i ->
                val item = json.getJSONObject(i)
                LibraryFolder(
                    treeUri = item.getString("uri"),
                    name = item.optString("name"),
                    category = LibraryCategory.fromKey(item.optString("category")),
                    customLabel = item.optString("label").ifEmpty { null },
                )
            }
        }.getOrDefault(emptyList())
    }

    private val _categoryLayouts = MutableStateFlow(loadCategoryLayouts())

    /**
     * How files of each category open: its default, or what the user last chose in the reader
     * for a file of that category. Categories without a layout follow the general settings.
     */
    val categoryLayouts: StateFlow<Map<LibraryCategory, PageLayout>> = _categoryLayouts.asStateFlow()

    fun setCategoryLayout(category: LibraryCategory, layout: PageLayout) {
        prefs.edit { putString(KEY_CATEGORY_LAYOUT + category.key, "${layout.rightToLeft},${layout.scroll}") }
        _categoryLayouts.value = _categoryLayouts.value + (category to layout)
    }

    private fun loadCategoryLayouts(): Map<LibraryCategory, PageLayout> =
        LibraryCategory.entries.mapNotNull { category ->
            val default = category.defaultLayout ?: return@mapNotNull null
            val saved = prefs.getString(KEY_CATEGORY_LAYOUT + category.key, null)?.split(',')
            val layout = if (saved?.size == 2) {
                PageLayout(rightToLeft = saved[0].toBoolean(), scroll = saved[1].toBoolean())
            } else {
                default
            }
            category to layout
        }.toMap()

    /**
     * Library path from versions that read storage directly. Only used to open the folder
     * picker there, and gone once a folder is picked.
     */
    val legacyLibraryPath: String?
        get() = prefs.getString(KEY_LEGACY_LIBRARY_PATH, null)

    private val _gridView = MutableStateFlow(prefs.getBoolean(KEY_GRID_VIEW, true))

    /** true = cover grid, false = list. */
    val gridView: StateFlow<Boolean> = _gridView.asStateFlow()

    private val _readerPrefs = MutableStateFlow(
        ReaderPrefs(
            // Clamp in case a larger value was saved before the limit changed.
            textZoom = prefs.getInt(KEY_TEXT_ZOOM, 100).coerceIn(ReaderPrefs.MIN_ZOOM, ReaderPrefs.MAX_ZOOM),
            theme = ReaderTheme.entries.firstOrNull { it.name == prefs.getString(KEY_READER_THEME, null) }
                ?: ReaderTheme.LIGHT,
            font = ReaderFont.entries.firstOrNull { it.name == prefs.getString(KEY_READER_FONT, null) }
                ?: ReaderFont.ORIGINAL,
            paged = prefs.getBoolean(KEY_READER_PAGED, true),
        ),
    )

    val readerPrefs: StateFlow<ReaderPrefs> = _readerPrefs.asStateFlow()

    fun updateReaderPrefs(transform: (ReaderPrefs) -> ReaderPrefs) {
        val updated = transform(_readerPrefs.value)
        prefs.edit {
            putInt(KEY_TEXT_ZOOM, updated.textZoom)
            putString(KEY_READER_THEME, updated.theme.name)
            putString(KEY_READER_FONT, updated.font.name)
            putBoolean(KEY_READER_PAGED, updated.paged)
        }
        _readerPrefs.value = updated
    }

    private val _pagesRightToLeft = MutableStateFlow(prefs.getBoolean(KEY_PAGES_RTL, false))

    /** PDFs and comics: right-to-left page turning (manga). */
    val pagesRightToLeft: StateFlow<Boolean> = _pagesRightToLeft.asStateFlow()

    fun setPagesRightToLeft(rtl: Boolean) {
        prefs.edit { putBoolean(KEY_PAGES_RTL, rtl) }
        _pagesRightToLeft.value = rtl
    }

    private val _pagesScrollFormats = MutableStateFlow(prefs.getStringSet(KEY_PAGES_SCROLL, null)?.toSet() ?: emptySet())

    /** Formats (PDF, CBZ...) read in scroll mode instead of page by page. */
    val pagesScrollFormats: StateFlow<Set<String>> = _pagesScrollFormats.asStateFlow()

    fun setPagesScroll(format: String, scroll: Boolean) {
        val updated = if (scroll) _pagesScrollFormats.value + format else _pagesScrollFormats.value - format
        // Copy it: SharedPreferences doesn't allow modifying the set it returned.
        prefs.edit { putStringSet(KEY_PAGES_SCROLL, HashSet(updated)) }
        _pagesScrollFormats.value = updated
    }

    private val _pagesNightFormats = MutableStateFlow(prefs.getStringSet(KEY_PAGES_NIGHT, null)?.toSet() ?: emptySet())

    /** Formats shown with night mode. */
    val pagesNightFormats: StateFlow<Set<String>> = _pagesNightFormats.asStateFlow()

    fun setPagesNight(format: String, night: Boolean) {
        val updated = if (night) _pagesNightFormats.value + format else _pagesNightFormats.value - format
        prefs.edit { putStringSet(KEY_PAGES_NIGHT, HashSet(updated)) }
        _pagesNightFormats.value = updated
    }

    private val _volumeKeysPaging = MutableStateFlow(prefs.getBoolean(KEY_VOLUME_KEYS, false))

    /** Only while a document is open. Off by default (it would clash with music volume). */
    val volumeKeysPaging: StateFlow<Boolean> = _volumeKeysPaging.asStateFlow()

    fun setVolumeKeysPaging(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_VOLUME_KEYS, enabled) }
        _volumeKeysPaging.value = enabled
    }

    private val _keepScreenOn = MutableStateFlow(prefs.getBoolean(KEY_KEEP_SCREEN_ON, true))

    val keepScreenOn: StateFlow<Boolean> = _keepScreenOn.asStateFlow()

    fun setKeepScreenOn(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_KEEP_SCREEN_ON, enabled) }
        _keepScreenOn.value = enabled
    }

    private val _widgetContent = MutableStateFlow(WidgetContent.fromKey(prefs.getString(KEY_WIDGET_CONTENT, null)))

    /** Privacy level of the home screen widget. */
    val widgetContent: StateFlow<WidgetContent> = _widgetContent.asStateFlow()

    fun setWidgetContent(value: WidgetContent) {
        prefs.edit { putString(KEY_WIDGET_CONTENT, value.key) }
        _widgetContent.value = value
    }

    fun setGridView(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_GRID_VIEW, enabled) }
        _gridView.value = enabled
    }

    private companion object {
        const val KEY_LIBRARY_FOLDERS = "library_folders"

        /** Single folder of the previous version, moved into [KEY_LIBRARY_FOLDERS]. */
        const val KEY_LIBRARY_TREE = "library_tree"
        const val KEY_CATEGORY_LAYOUT = "category_layout_"
        const val KEY_LEGACY_LIBRARY_PATH = "library_folder_path"
        const val KEY_GRID_VIEW = "library_grid_view"
        const val KEY_TEXT_ZOOM = "reader_text_zoom"
        const val KEY_READER_THEME = "reader_theme"
        const val KEY_READER_FONT = "reader_font"
        const val KEY_READER_PAGED = "reader_paged"
        const val KEY_PAGES_RTL = "pages_right_to_left"
        const val KEY_PAGES_SCROLL = "pages_scroll_formats"
        const val KEY_PAGES_NIGHT = "pages_night_formats"
        const val KEY_VOLUME_KEYS = "reader_volume_keys"
        const val KEY_KEEP_SCREEN_ON = "reader_keep_screen_on"
        const val KEY_WIDGET_CONTENT = "widget_content"
    }
}
