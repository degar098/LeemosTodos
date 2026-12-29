package dev.edgardeleonortega.leemostodos.data.index

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Separate DB for the index. It's just a cache that can be rebuilt, so it stays out of
 * leemostodos.db and schema changes simply drop it.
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
