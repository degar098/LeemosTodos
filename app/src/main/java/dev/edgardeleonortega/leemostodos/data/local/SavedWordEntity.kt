package dev.edgardeleonortega.leemostodos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import dev.edgardeleonortega.leemostodos.domain.model.SavedWord

@Entity(tableName = "saved_words", indices = [Index("documentUri")])
data class SavedWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val context: String,
    val documentUri: String,
    val documentName: String,
    val position: String,
    val progress: Float,
    val createdAt: Long,
)

fun SavedWordEntity.toDomain() = SavedWord(
    id = id,
    word = word,
    context = context,
    documentUri = documentUri,
    documentName = documentName,
    position = position,
    progress = progress,
    createdAt = createdAt,
)

fun SavedWord.toEntity() = SavedWordEntity(
    id = id,
    word = word,
    context = context,
    documentUri = documentUri,
    documentName = documentName,
    position = position,
    progress = progress,
    createdAt = createdAt,
)
