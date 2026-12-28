package dev.edgardeleonortega.leemostodos

import android.content.Context
import dev.edgardeleonortega.leemostodos.data.AnnotationRepository
import dev.edgardeleonortega.leemostodos.data.DocumentRepository
import dev.edgardeleonortega.leemostodos.data.LegacyMigration
import dev.edgardeleonortega.leemostodos.data.LibraryFolderRepository
import dev.edgardeleonortega.leemostodos.data.SavedWordRepository
import dev.edgardeleonortega.leemostodos.data.cover.CoverLoader
import dev.edgardeleonortega.leemostodos.data.index.LibraryIndex
import dev.edgardeleonortega.leemostodos.data.index.LibraryIndexDatabase
import dev.edgardeleonortega.leemostodos.data.local.AppDatabase
import dev.edgardeleonortega.leemostodos.data.readium.ReadiumEngine
import dev.edgardeleonortega.leemostodos.data.settings.SettingsStore
import dev.edgardeleonortega.leemostodos.data.storage.DocumentStorage
import dev.edgardeleonortega.leemostodos.data.storage.FolderBrowser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual DI: the shared objects are created here. */
class AppContainer(context: Context) {
    /** Outlives screens, for work like indexing the library folder. */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val database = AppDatabase.build(context)
    private val indexDatabase = LibraryIndexDatabase.build(context)
    private val storage = DocumentStorage(context)
    val settings = SettingsStore(context)
    private val folderBrowser = FolderBrowser(context)

    val documentRepository = DocumentRepository(database.documentDao(), storage, applicationScope)
    val annotationRepository = AnnotationRepository(database.annotationDao(), applicationScope)
    val savedWordRepository = SavedWordRepository(database.savedWordDao(), applicationScope)
    val libraryFolderRepository = LibraryFolderRepository(
        context = context,
        settings = settings,
        browser = folderBrowser,
        migration = LegacyMigration(database.documentDao(), database.annotationDao(), database.savedWordDao()),
    )
    val libraryIndex = LibraryIndex(indexDatabase.indexedFileDao(), folderBrowser, applicationScope)
    val coverLoader = CoverLoader(context)

    val readium by lazy { ReadiumEngine(context) }
}
