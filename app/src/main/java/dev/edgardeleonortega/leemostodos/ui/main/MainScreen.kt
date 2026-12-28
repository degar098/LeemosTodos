package dev.edgardeleonortega.leemostodos.ui.main

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcons
import dev.edgardeleonortega.leemostodos.ui.library.LibraryScreen
import dev.edgardeleonortega.leemostodos.ui.library.LibrarySection
import dev.edgardeleonortega.leemostodos.ui.settings.SettingsScreen
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcon as Icon

enum class MainTab(private val labelRes: Int, val icon: ImageVector) {
    LIBRARY(R.string.tab_library, PixelIcons.Library),
    RECENT(R.string.tab_recent, PixelIcons.History),
    SETTINGS(R.string.tab_settings, PixelIcons.Settings),
    ;

    val label: String get() = tr(labelRes)
}

/** Bottom bar with Library, Recents and Settings. */
@Composable
fun MainScreen(
    tab: MainTab,
    onTabChange: (MainTab) -> Unit,
    onOpenDocument: (Uri) -> Unit,
    onSearch: () -> Unit,
    onOpenWords: () -> Unit,
) {
    Scaffold(
        // Each tab has its own top bar and handles the status bar insets.
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { onTabChange(item) },
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize()) {
            when (tab) {
                MainTab.LIBRARY -> LibraryScreen(
                    section = LibrarySection.FOLDER,
                    onOpenDocument = onOpenDocument,
                    onSearch = onSearch,
                    onOpenWords = onOpenWords,
                )
                MainTab.RECENT -> LibraryScreen(
                    section = LibrarySection.RECENT,
                    onOpenDocument = onOpenDocument,
                    onSearch = onSearch,
                    onOpenWords = onOpenWords,
                )
                MainTab.SETTINGS -> SettingsScreen()
            }
        }
    }
}
