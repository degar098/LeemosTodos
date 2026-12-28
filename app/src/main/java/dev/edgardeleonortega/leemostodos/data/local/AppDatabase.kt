package dev.edgardeleonortega.leemostodos.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [DocumentEntity::class, AnnotationEntity::class, SavedWordEntity::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun documentDao(): DocumentDao

    abstract fun annotationDao(): AnnotationDao

    abstract fun savedWordDao(): SavedWordDao

    companion object {
        /** Adds the annotations table; recents and progress are kept. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `annotations` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`documentUri` TEXT NOT NULL, `kind` TEXT NOT NULL, `position` TEXT NOT NULL, " +
                        "`progress` REAL NOT NULL, `label` TEXT NOT NULL, `color` INTEGER NOT NULL, " +
                        "`note` TEXT, `createdAt` INTEGER NOT NULL)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_annotations_documentUri` ON `annotations` (`documentUri`)")
            }
        }

        /** Adds "My words"; everything else is kept. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `saved_words` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`word` TEXT NOT NULL, `context` TEXT NOT NULL, `documentUri` TEXT NOT NULL, " +
                        "`documentName` TEXT NOT NULL, `position` TEXT NOT NULL, `progress` REAL NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_saved_words_documentUri` ON `saved_words` (`documentUri`)")
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "leemostodos.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}
