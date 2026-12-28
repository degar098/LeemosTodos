package dev.edgardeleonortega.leemostodos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AnnotationDao {

    @Query("SELECT * FROM annotations WHERE documentUri = :uri ORDER BY progress, createdAt")
    fun observe(uri: String): Flow<List<AnnotationEntity>>

    @Insert
    suspend fun insert(entity: AnnotationEntity): Long

    @Update
    suspend fun update(entity: AnnotationEntity)

    @Query("DELETE FROM annotations WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT DISTINCT documentUri FROM annotations")
    suspend fun documentUris(): List<String>

    /** The document is now reached through another URI (see LegacyMigration). */
    @Query("UPDATE annotations SET documentUri = :newUri WHERE documentUri = :oldUri")
    suspend fun moveDocument(oldUri: String, newUri: String)
}
