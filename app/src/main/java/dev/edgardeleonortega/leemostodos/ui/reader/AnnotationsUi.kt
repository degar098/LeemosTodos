package dev.edgardeleonortega.leemostodos.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.domain.model.Annotation
import dev.edgardeleonortega.leemostodos.domain.model.HighlightColors
import dev.edgardeleonortega.leemostodos.i18n.tr
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcons
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcon as Icon

/** "45 %" */
fun percentLabel(progress: Float): String = tr(R.string.percent_n, (progress * 100).toInt().coerceIn(0, 100))

/** Ribbon, name, progress and a remove button. */
@Composable
fun BookmarkRow(title: String, subtitle: String, onClick: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(PixelIcons.Bookmark, contentDescription = null, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onDelete) {
            Icon(PixelIcons.Close, contentDescription = tr(R.string.remove_bookmark), modifier = Modifier.size(20.dp))
        }
    }
}

/** Color bar, text, note, and edit/remove buttons. */
@Composable
fun HighlightRow(annotation: Annotation, onClick: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clickable(onClick = onClick)
            .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(5.dp).fillMaxHeight().background(Color(annotation.color)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "“${annotation.label}”",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            annotation.note?.takeIf { it.isNotBlank() }?.let { note ->
                Spacer(Modifier.height(4.dp))
                Text(
                    note,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                percentLabel(annotation.progress),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onEdit) {
            Icon(PixelIcons.Rename, contentDescription = tr(R.string.edit_highlight), modifier = Modifier.size(20.dp))
        }
        IconButton(onClick = onDelete) {
            Icon(PixelIcons.Close, contentDescription = tr(R.string.remove_highlight), modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun EmptyListHint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 32.dp),
    )
}

/** Change a highlight's color or note, or delete it. */
@Composable
fun HighlightEditDialog(
    annotation: Annotation,
    onSave: (Annotation) -> Unit,
    onDelete: (Annotation) -> Unit,
    onDismiss: () -> Unit,
) {
    var color by remember(annotation.id) { mutableIntStateOf(annotation.color) }
    var note by remember(annotation.id) { mutableStateOf(annotation.note.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(R.string.highlight_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "“${annotation.label}”",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    HighlightColors.all.forEachIndexed { i, c ->
                        val chosen = c == color
                        Box(
                            Modifier
                                .size(34.dp)
                                .background(Color(c), CircleShape)
                                .border(if (chosen) 3.dp else 1.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                .clickable { color = c }
                                .semantics {
                                    role = Role.RadioButton
                                    selected = chosen
                                    contentDescription = tr(COLOR_NAMES[i])
                                },
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(MAX_NOTE_CHARS) },
                    label = { Text(tr(R.string.note_hint)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(annotation.copy(color = color, note = note.trim().ifEmpty { null })) }) {
                Text(tr(R.string.save))
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onDelete(annotation) }) {
                    Text(tr(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) { Text(tr(R.string.cancel)) }
            }
        },
    )
}

private val COLOR_NAMES = listOf(R.string.color_yellow, R.string.color_green, R.string.color_blue, R.string.color_pink)
private const val MAX_NOTE_CHARS = 2000
