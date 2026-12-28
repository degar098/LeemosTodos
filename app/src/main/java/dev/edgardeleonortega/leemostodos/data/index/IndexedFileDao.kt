package dev.edgardeleonortega.leemostodos.data.index

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface IndexedFileDao {

    /**
     * [pattern] is already normalized with LIKE wildcards escaped. Empty matches every file of
     * those formats.
     */
    @Query(
        """
        SELECT * FROM indexed_files
        WHERE treeUri IN (:treeUris)
          AND format IN (:formats)
          AND searchText LIKE '%' || :pattern || '%' ESCAPE '\'
        ORDER BY name COLLATE NOCASE
        LIMIT :limit
        """,
    )
    fun search(treeUris: List<String>, pattern: String, formats: List<String>, limit: Int): Flow<List<IndexedFileEntity>>

    @Query("SELECT treeUri, COUNT(*) AS count FROM indexed_files GROUP BY treeUri")
    fun observeCounts(): Flow<List<FolderCount>>

    @Upsert
    suspend fun upsertAll(files: List<IndexedFileEntity>)

    /** Removes rows the last scan didn't see (deleted or moved files). */
    @Query("DELETE FROM indexed_files WHERE treeUri = :treeUri AND scanId < :scanId")
    suspend fun deleteStale(treeUri: String, scanId: Long)

    /** Drops index rows of folders no longer in the library. */
    @Query("DELETE FROM indexed_files WHERE treeUri NOT IN (:treeUris)")
    suspend fun deleteOtherFolders(treeUris: List<String>)
}

/** Documents found in one library folder. */
data class FolderCount(val treeUri: String, val count: Int)
