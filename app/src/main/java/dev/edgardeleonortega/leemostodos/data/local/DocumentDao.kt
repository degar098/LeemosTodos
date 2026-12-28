package dev.edgardeleonortega.leemostodos.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {

    @Query("SELECT * FROM documents ORDER BY lastOpenedAt DESC")
    fun observeAll(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents")
    suspend fun getAll(): List<DocumentEntity>

    @Query("SELECT * FROM documents WHERE uri = :uri LIMIT 1")
    suspend fun get(uri: String): DocumentEntity?

    @Upsert
    suspend fun upsert(entity: DocumentEntity)

    @Query("UPDATE documents SET progress = :progress, position = :position WHERE uri = :uri")
    suspend fun updateProgress(uri: String, progress: Float, position: String?)

    @Query("DELETE FROM documents WHERE uri = :uri")
    suspend fun delete(uri: String)
}
