package dev.edgardeleonortega.leemostodos.ui.navigation

import dev.edgardeleonortega.leemostodos.ui.words.WordsScreen
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.edgardeleonortega.leemostodos.ui.main.MainScreen
import dev.edgardeleonortega.leemostodos.ui.main.MainTab
import dev.edgardeleonortega.leemostodos.ui.reader.ReaderScreen
import dev.edgardeleonortega.leemostodos.ui.search.SearchScreen

object Routes {
    const val MAIN = "main"
    const val SEARCH = "search"
    const val WORDS = "words"
    const val ARG_URI = "uri"
    const val READER = "reader?$ARG_URI={$ARG_URI}"

    fun reader(uri: Uri): String = "reader?$ARG_URI=${Uri.encode(uri.toString())}"
}

@Composable
fun AppNavHost(
    incomingUri: Uri?,
    onIncomingUriHandled: () -> Unit,
    navController: NavHostController = rememberNavController(),
) {
    // Hoisted here so it survives opening a document and coming back.
    var mainTab by rememberSaveable { mutableStateOf(MainTab.LIBRARY) }

    NavHost(navController = navController, startDestination = Routes.MAIN) {
        composable(Routes.MAIN) {
            MainScreen(
                tab = mainTab,
                onTabChange = { mainTab = it },
                onOpenDocument = { uri -> navController.navigate(Routes.reader(uri)) },
                onSearch = { navController.navigate(Routes.SEARCH) },
                onOpenWords = { navController.navigate(Routes.WORDS) },
            )
        }
        composable(Routes.WORDS) {
            WordsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SEARCH) {
            SearchScreen(
                onBack = { navController.popBackStack() },
                onOpenDocument = { uri -> navController.navigate(Routes.reader(uri)) },
            )
        }
        composable(
            route = Routes.READER,
            arguments = listOf(navArgument(Routes.ARG_URI) { type = NavType.StringType }),
        ) {
            ReaderScreen(
                onBack = { navController.popBackStack() },
                // Replaces this reader, so Back goes where the first volume was opened from.
                onOpenNext = { uri ->
                    val current = navController.currentBackStackEntry?.destination?.id
                    navController.navigate(Routes.reader(uri)) {
                        if (current != null) popUpTo(current) { inclusive = true }
                    }
                },
            )
        }
    }

    // After the NavHost so the graph exists before navigating.
    LaunchedEffect(incomingUri) {
        val uri = incomingUri ?: return@LaunchedEffect
        // On top of the main screen, replacing a reader that was already open (widget taps).
        navController.navigate(Routes.reader(uri)) { popUpTo(Routes.MAIN) }
        onIncomingUriHandled()
    }
}
