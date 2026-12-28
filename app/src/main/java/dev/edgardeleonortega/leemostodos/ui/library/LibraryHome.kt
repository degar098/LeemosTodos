package dev.edgardeleonortega.leemostodos.ui.library

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.data.LibraryFolderRepository
import dev.edgardeleonortega.leemostodos.data.LibraryProblem
import dev.edgardeleonortega.leemostodos.domain.model.Document
import dev.edgardeleonortega.leemostodos.domain.model.LibraryCategory
import dev.edgardeleonortega.leemostodos.domain.model.LibraryFolder
import dev.edgardeleonortega.leemostodos.i18n.tr
import dev.edgardeleonortega.leemostodos.i18n.trPlural
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcons
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcon as Icon

fun LibraryCategory.icon(): ImageVector = when (this) {
    LibraryCategory.MANGA -> PixelIcons.CategoryManga
    LibraryCategory.COMICS -> PixelIcons.CategoryComics
    LibraryCategory.BOOKS -> PixelIcons.CategoryBooks
    LibraryCategory.ARTICLES -> PixelIcons.CategoryArticles
    LibraryCategory.DOCUMENTS -> PixelIcons.Document
    LibraryCategory.OTHER -> PixelIcons.CategoryOther
}

fun LibraryCategory.label(): String = tr(
    when (this) {
        LibraryCategory.MANGA -> R.string.category_manga
        LibraryCategory.COMICS -> R.string.category_comics
        LibraryCategory.BOOKS -> R.string.category_books
        LibraryCategory.ARTICLES -> R.string.category_articles
        LibraryCategory.DOCUMENTS -> R.string.category_documents
        LibraryCategory.OTHER -> R.string.category_other
    },
)

/** The name the user gave to "Other", or the category's own. */
fun LibraryFolder.categoryLabel(): String = customLabel ?: category.label()

/**
 * Library home: "Continue reading" from every folder, then a card per folder and one to add
 * another.
 */
@Composable
internal fun LibraryHome(
    cards: List<FolderCard>,
    continueReading: List<Document>,
    contentPadding: PaddingValues,
    onOpenDocument: (Uri) -> Unit,
    onOpenFolder: (LibraryFolder) -> Unit,
    onEditFolder: (LibraryFolder) -> Unit,
    onAddFolder: () -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 8.dp,
            bottom = contentPadding.calculateBottomPadding(),
        ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (continueReading.isNotEmpty()) {
            item(key = "continue-reading", span = { GridItemSpan(maxLineSpan) }) {
                ContinueReadingRow(continueReading, horizontalPadding = 0.dp, onOpen = onOpenDocument)
            }
        }
        item(key = "folders-title", span = { GridItemSpan(maxLineSpan) }) {
            Text(
                tr(R.string.library_your_folders),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        items(cards, key = { it.folder.treeUri }) { card ->
            FolderCardView(
                card = card,
                onClick = { onOpenFolder(card.folder) },
                onEdit = { onEditFolder(card.folder) },
            )
        }
        item(key = "add-folder") { AddFolderCard(onClick = onAddFolder) }
    }
}

@Composable
private fun FolderCardView(card: FolderCard, onClick: () -> Unit, onEdit: () -> Unit) {
    val folder = card.folder
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 132.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(folder.category.icon(), contentDescription = null, modifier = Modifier.size(48.dp))
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(
                        PixelIcons.Rename,
                        contentDescription = tr(R.string.folder_edit),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                folder.name.ifEmpty { folder.categoryLabel() },
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 8.dp),
            )
            Spacer(Modifier.height(2.dp))
            if (card.problem != null) {
                Text(
                    tr(R.string.folder_status_no_access),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                val count = card.count?.let { " · " + trPlural(R.plurals.library_folder_files, it) }.orEmpty()
                Text(
                    folder.categoryLabel() + count,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun AddFolderCard(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 132.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Box(Modifier.heightIn(min = 132.dp).padding(12.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(PixelIcons.Add, contentDescription = null, modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(8.dp))
                Text(
                    tr(R.string.library_add_folder),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

/**
 * Category of a folder being added, or of one being edited (then [onRemove] is offered too).
 * "Other" asks for a name.
 */
@Composable
internal fun CategoryDialog(
    title: String,
    confirmLabel: String,
    initialCategory: LibraryCategory?,
    initialLabel: String?,
    onConfirm: (LibraryCategory, String?) -> Unit,
    onDismiss: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    var category by rememberSaveable { mutableStateOf(initialCategory) }
    var label by rememberSaveable { mutableStateOf(initialLabel.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(tr(R.string.category_dialog_body), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                LibraryCategory.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = category == option,
                                onClick = { category = option },
                                role = Role.RadioButton,
                            )
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = category == option, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Icon(option.icon(), contentDescription = null, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(option.label(), style = MaterialTheme.typography.bodyLarge)
                    }
                }
                if (category == LibraryCategory.OTHER) {
                    Spacer(Modifier.height(4.dp))
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it.take(LibraryFolderRepository.MAX_LABEL) },
                        label = { Text(tr(R.string.category_custom_label)) },
                        placeholder = { Text(tr(R.string.category_custom_placeholder)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (onRemove != null) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onRemove) {
                        Icon(PixelIcons.Delete, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr(R.string.folder_remove), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { category?.let { onConfirm(it, label) } },
                enabled = category != null,
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr(R.string.cancel)) } },
    )
}

@Composable
internal fun RemoveFolderDialog(folder: LibraryFolder, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(R.string.folder_remove_title, folder.name.ifEmpty { folder.categoryLabel() })) },
        text = { Text(tr(R.string.folder_remove_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(tr(R.string.remove_action), color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr(R.string.cancel)) } },
    )
}

/** The picked folder can't be kept: its app (usually a cloud one) only lends it for a moment. */
@Composable
internal fun FolderAddFailedDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(PixelIcons.Error, contentDescription = null, modifier = Modifier.size(32.dp)) },
        title = { Text(tr(R.string.folder_add_failed_title)) },
        text = { Text(tr(R.string.folder_add_failed_body)) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr(R.string.got_it)) } },
    )
}

/** Library folder Android stopped giving access to, or that isn't there anymore. */
internal fun LibraryProblem.messageRes(): Pair<Int, Int> = when (this) {
    LibraryProblem.NO_FOLDER -> R.string.library_no_folder_title to R.string.library_no_folder_body
    LibraryProblem.NO_ACCESS -> R.string.library_no_access_title to R.string.library_no_access_body
    LibraryProblem.MISSING -> R.string.library_missing_title to R.string.library_missing_body
}
