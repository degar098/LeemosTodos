package dev.edgardeleonortega.leemostodos.data

import dev.edgardeleonortega.leemostodos.data.local.AnnotationDao
import dev.edgardeleonortega.leemostodos.data.local.toDomain
import dev.edgardeleonortega.leemostodos.data.local.toEntity
import dev.edgardeleonortega.leemostodos.domain.model.Annotation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** App scope so a highlight made right before closing the reader still gets saved. */
class AnnotationRepository(private val dao: AnnotationDao, private val scope: CoroutineScope) {

    fun observe(documentUri: String): Flow<List<Annotation>> =
        dao.observe(documentUri).map { list -> list.map { it.toDomain() } }

    /** [onSaved] gets the new id (to open its note). */
    fun add(annotation: Annotation, onSaved: (Long) -> Unit = {}) {
        scope.launch { onSaved(dao.insert(annotation.copy(id = 0).toEntity())) }
    }

    fun update(annotation: Annotation) {
        scope.launch { dao.update(annotation.toEntity()) }
    }

    fun delete(id: Long) {
        scope.launch { dao.delete(id) }
    }
}
