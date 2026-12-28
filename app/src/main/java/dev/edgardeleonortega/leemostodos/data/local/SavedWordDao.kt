package dev.edgardeleonortega.leemostodos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedWordDao {

    @Query("SELECT * FROM saved_words ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SavedWordEntity>>

    @Query("SELECT * FROM saved_words ORDER BY createdAt DESC")
    suspend fun all(): List<SavedWordEntity>

    /** Same word saved from the same book, in any letter case. */
    @Query("SELECT COUNT(*) FROM saved_words WHERE documentUri = :uri AND word = :word COLLATE NOCASE")
    suspend fun count(uri: String, word: String): Int

    @Insert
    suspend fun insert(entity: SavedWordEntity): Long

    @Query("DELETE FROM saved_words WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT DISTINCT documentUri FROM saved_words")
    suspend fun documentUris(): List<String>

    /** The document is now reached through another URI (see LegacyMigration). */
    @Query("UPDATE saved_words SET documentUri = :newUri WHERE documentUri = :oldUri")
    suspend fun moveDocument(oldUri: String, newUri: String)
}
