package dev.edgardeleonortega.leemostodos.data

import dev.edgardeleonortega.leemostodos.data.local.SavedWordDao
import dev.edgardeleonortega.leemostodos.data.local.toDomain
import dev.edgardeleonortega.leemostodos.data.local.toEntity
import dev.edgardeleonortega.leemostodos.domain.model.SavedWord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** "My words". Writes run in the app scope so a word saved right before closing the book is kept. */
class SavedWordRepository(private val dao: SavedWordDao, private val scope: CoroutineScope) {

    fun observeAll(): Flow<List<SavedWord>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun all(): List<SavedWord> = dao.all().map { it.toDomain() }

    /** [onDone] gets false when that word was already saved from the same book. */
    fun add(word: SavedWord, onDone: (added: Boolean) -> Unit = {}) {
        scope.launch {
            val exists = dao.count(word.documentUri, word.word) > 0
            if (!exists) dao.insert(word.copy(id = 0).toEntity())
            onDone(!exists)
        }
    }

    fun delete(id: Long) {
        scope.launch { dao.delete(id) }
    }

    /** Undo for [delete]: puts the same row back, id included. */
    fun restore(word: SavedWord) {
        scope.launch { dao.insert(word.toEntity()) }
    }
}
