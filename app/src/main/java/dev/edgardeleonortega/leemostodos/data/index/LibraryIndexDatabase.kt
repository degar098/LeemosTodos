package dev.edgardeleonortega.leemostodos.data.index

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Separate database for the folder index.
 *
 * It's only a cache that can be rebuilt by rescanning, so it lives apart from leemostodos.db
 * (recents and reading progress) and schema changes just drop and recreate it.
 */
// v2: normalizedName -> searchText (includes folders). Destructive migration is fine, it's a cache.
@Database(entities = [IndexedFileEntity::class], version = 2, exportSchema = false)
abstract class LibraryIndexDatabase : RoomDatabase() {

    abstract fun indexedFileDao(): IndexedFileDao

    companion object {
        fun build(context: Context): LibraryIndexDatabase =
            Room.databaseBuilder(context, LibraryIndexDatabase::class.java, "library_index.db")
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
