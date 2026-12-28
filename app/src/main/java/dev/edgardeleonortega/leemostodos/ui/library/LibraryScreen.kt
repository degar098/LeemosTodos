package dev.edgardeleonortega.leemostodos.ui.library

import androidx.compose.ui.unit.Dp
import androidx.compose.material3.Surface
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.BorderStroke
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcons
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.edgardeleonortega.leemostodos.data.storage.FolderEntry
import dev.edgardeleonortega.leemostodos.domain.model.Document
import dev.edgardeleonortega.leemostodos.domain.model.DocumentFormat
import dev.edgardeleonortega.leemostodos.domain.model.LibraryFolder
import dev.edgardeleonortega.leemostodos.ui.common.DocumentCover

/** Each one is a bottom bar tab. */
enum class LibrarySection { FOLDER, RECENT }

/** 2:3, like a book or a manga volume. */
internal const val COVER_ASPECT = 2f / 3f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    section: LibrarySection,
    onOpenDocument: (Uri) -> Unit,
    onSearch: () -> Unit,
    onOpenWords: () -> Unit,
    viewModel: LibraryViewModel = viewModel(factory = LibraryViewModel.Factory),
) {
    val documents by viewModel.documents.collectAsStateWithLifecycle()
    val folder by viewModel.folder.collectAsStateWithLifecycle()
    val cards by viewModel.cards.collectAsStateWithLifecycle()
    val progressByUri by viewModel.progressByUri.collectAsStateWithLifecycle()
    val gridView by viewModel.gridView.collectAsStateWithLifecycle()
    val continueReading by viewModel.continueReading.collectAsStateWithLifecycle()
    val pendingFolder by viewModel.pendingFolder.collectAsStateWithLifecycle()
    val addFailed by viewModel.addFailed.collectAsStateWithLifecycle()
    val openFolder = folder.folder

    // Picks up files added from other apps.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh(force = false) }

    // Back goes up a folder, then to the library home, before leaving the app.
    BackHandler(enabled = section == LibrarySection.FOLDER && openFolder != null) { viewModel.goUp() }

    // Open a file outside the library. "*/*" because many devices have no MIME type for CBR or FB2.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.onDocumentPicked(uri)
            onOpenDocument(uri)
        }
    }

    // Adding a folder: Android's folder picker, then the category.
    val addPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree != null) viewModel.onFolderPicked(tree)
    }
    val onAddFolder = { addPicker.launch(viewModel.pickerStart()) }

    // Picking again a folder that lost access or moved.
    var replacing by rememberSaveable { mutableStateOf<String?>(null) }
    val replacePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        val target = cards?.firstOrNull { it.folder.treeUri == replacing }?.folder
        if (tree != null && target != null) viewModel.replaceFolder(target, tree)
        replacing = null
    }
    val onPickAgain = { target: LibraryFolder ->
        replacing = target.treeUri
        replacePicker.launch(viewModel.pickerStart(target))
    }

    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    val legacyFolder = remember(cards) { viewModel.legacyFolderName() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            section == LibrarySection.RECENT -> tr(R.string.tab_recent)
                            openFolder != null -> openFolder.name.ifEmpty { openFolder.categoryLabel() }
                            else -> tr(R.string.tab_library)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (section == LibrarySection.FOLDER && openFolder != null) {
                        IconButton(onClick = viewModel::closeFolder) {
                            Icon(PixelIcons.Back, contentDescription = tr(R.string.library_home))
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onSearch) {
                        Icon(PixelIcons.Search, contentDescription = tr(R.string.search))
                    }
                    IconButton(onClick = onOpenWords) {
                        Icon(PixelIcons.Words, contentDescription = tr(R.string.my_words))
                    }
                    if (section == LibrarySection.FOLDER && openFolder != null) {
                        IconButton(onClick = { editing = openFolder.treeUri }) {
                            Icon(PixelIcons.Rename, contentDescription = tr(R.string.folder_edit))
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { picker.launch(arrayOf("*/*")) },
                icon = { Icon(PixelIcons.Add, contentDescription = null) },
                text = { Text(tr(R.string.open_file)) },
            )
        },
    ) { padding ->
        Column(Modifier.padding(top = padding.calculateTopPadding())) {
            val listPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 88.dp) // room for the FAB
            when (section) {
                LibrarySection.FOLDER -> when {
                    openFolder != null -> FolderTab(
                        state = folder,
                        continueReading = continueReading,
                        progressByUri = progressByUri,
                        gridView = gridView,
                        onToggleGridView = viewModel::toggleGridView,
                        contentPadding = listPadding,
                        onOpenFolder = viewModel::openFolder,
                        onOpenDocument = onOpenDocument,
                        onGoUp = { viewModel.goUp() },
                        onGoTo = viewModel::goTo,
                        onRefresh = { viewModel.refresh(force = true) },
                        onPickAgain = { onPickAgain(openFolder) },
                        onRemove = { removing = openFolder.treeUri },
                    )
                    cards == null -> Box(Modifier.fillMaxSize()) {
                        CircularProgressIndicator(Modifier.align(Alignment.Center))
                    }
                    cards.isNullOrEmpty() && legacyFolder != null -> CenteredMessage(
                        title = tr(R.string.library_pick_again_title),
                        body = tr(R.string.library_pick_again_body, legacyFolder),
                        actionLabel = tr(R.string.choose_folder),
                        onAction = onAddFolder,
                    )
                    cards.isNullOrEmpty() -> CenteredMessage(
                        title = tr(R.string.library_no_folder_title),
                        body = tr(R.string.library_no_folder_body),
                        actionLabel = tr(R.string.library_add_folder),
                        onAction = onAddFolder,
                    )
                    else -> LibraryHome(
                        cards = cards.orEmpty(),
                        continueReading = continueReading,
                        contentPadding = listPadding,
                        onOpenDocument = onOpenDocument,
                        onOpenFolder = viewModel::openLibraryFolder,
                        onEditFolder = { editing = it.treeUri },
                        onAddFolder = onAddFolder,
                    )
                }
                LibrarySection.RECENT -> RecentTab(
                    documents = documents,
                    contentPadding = listPadding,
                    onOpenDocument = onOpenDocument,
                    onRemove = viewModel::remove,
                )
            }
        }
    }

    if (addFailed) FolderAddFailedDialog(onDismiss = viewModel::dismissAddFailed)
    if (pendingFolder != null) {
        CategoryDialog(
            title = tr(R.string.category_dialog_title),
            confirmLabel = tr(R.string.add_action),
            initialCategory = null,
            initialLabel = null,
            onConfirm = viewModel::addPendingFolder,
            onDismiss = viewModel::cancelPendingFolder,
        )
    }
    cards?.firstOrNull { it.folder.treeUri == editing }?.folder?.let { target ->
        CategoryDialog(
            title = target.name.ifEmpty { target.categoryLabel() },
            confirmLabel = tr(R.string.save),
            initialCategory = target.category,
            initialLabel = target.customLabel,
            onConfirm = { category, label ->
                viewModel.updateCategory(target, category, label)
                editing = null
            },
            onDismiss = { editing = null },
            onRemove = {
                editing = null
                removing = target.treeUri
            },
        )
    }
    cards?.firstOrNull { it.folder.treeUri == removing }?.folder?.let { target ->
        RemoveFolderDialog(
            folder = target,
            onConfirm = {
                viewModel.removeFolder(target)
                removing = null
            },
            onDismiss = { removing = null },
        )
    }
}

@Composable
private fun FolderTab(
    state: FolderUiState,
    continueReading: List<Document>,
    progressByUri: Map<String, Float>,
    gridView: Boolean,
    onToggleGridView: () -> Unit,
    contentPadding: PaddingValues,
    onOpenFolder: (FolderEntry) -> Unit,
    onOpenDocument: (Uri) -> Unit,
    onGoUp: () -> Unit,
    onGoTo: (Int) -> Unit,
    onRefresh: () -> Unit,
    /** The folder lost access or moved: pick it again. */
    onPickAgain: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        PathBar(
            state = state,
            gridView = gridView,
            onGoUp = onGoUp,
            onGoTo = onGoTo,
            onRefresh = onRefresh,
            onToggleGridView = onToggleGridView,
        )
        HorizontalDivider()

        Box(Modifier.fillMaxSize()) {
            when {
                state.problem != null -> {
                    val (title, body) = state.problem.messageRes()
                    CenteredMessage(
                        title = tr(title),
                        body = tr(body),
                        actionLabel = tr(R.string.choose_folder),
                        onAction = onPickAgain,
                        secondaryLabel = tr(R.string.folder_remove),
                        onSecondary = onRemove,
                    )
                }
                state.error != null -> CenteredMessage(
                    title = tr(R.string.folder_cannot_show),
                    body = state.error,
                    actionLabel = tr(R.string.choose_folder),
                    onAction = onPickAgain,
                    secondaryLabel = tr(R.string.folder_remove),
                    onSecondary = onRemove,
                )
                state.isLoading && state.entries.isEmpty() ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.entries.isEmpty() -> CenteredMessage(
                    title = tr(R.string.no_documents_here),
                    body = tr(R.string.no_documents_here_body),
                )
                gridView -> BoxWithConstraints(Modifier.fillMaxSize()) {
                    // Covers use ~104 dp columns; folders are smaller, one extra per row. The grid
                    // is split into
                    // (covers × folders) cells so both line up.
                    val bookColumns = (maxWidth / 104.dp).toInt().coerceAtLeast(3)
                    val folderColumns = bookColumns + 1
                    // Folders already come first; split once per listing.
                    val (folders, files) = remember(state.entries) { state.entries.partition { it.isDirectory } }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(bookColumns * folderColumns),
                        contentPadding = PaddingValues(
                            start = 8.dp,
                            end = 8.dp,
                            top = 8.dp,
                            bottom = contentPadding.calculateBottomPadding(),
                        ),
                    ) {
                        // Library root only.
                        if (!state.canGoUp && continueReading.isNotEmpty()) {
                            item(key = "continue-reading", span = { GridItemSpan(maxLineSpan) }) {
                                ContinueReadingRow(continueReading, horizontalPadding = 4.dp, onOpen = onOpenDocument)
                            }
                        }
                        items(folders, key = { it.uri.toString() }, span = { GridItemSpan(bookColumns) }) { entry ->
                            FolderCell(entry, onClick = { onOpenFolder(entry) })
                        }
                        // Documents start on a fresh row, not next to the last folder.
                        if (folders.isNotEmpty() && files.isNotEmpty()) {
                            item(key = "folders-end", span = { GridItemSpan(maxCurrentLineSpan) }) {}
                        }
                        items(files, key = { it.uri.toString() }, span = { GridItemSpan(folderColumns) }) { entry ->
                            FileCell(
                                entry = entry,
                                progress = progressByUri[entry.uri.toString()],
                                onClick = { onOpenDocument(entry.uri) },
                            )
                        }
                    }
                }
                else -> LazyColumn(contentPadding = contentPadding) {
                    if (!state.canGoUp && continueReading.isNotEmpty()) {
                        item(key = "continue-reading") {
                            ContinueReadingRow(continueReading, horizontalPadding = 16.dp, onOpen = onOpenDocument)
                            HorizontalDivider()
                        }
                    }
                    items(state.entries, key = { it.uri.toString() }) { entry ->
                        if (entry.isDirectory) {
                            FolderRow(entry, onClick = { onOpenFolder(entry) })
                        } else {
                            FileRow(
                                entry = entry,
                                progress = progressByUri[entry.uri.toString()],
                                onClick = { onOpenDocument(entry.uri) },
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

/** Breadcrumb (Reading › Novels › Fantasy) with up and refresh buttons. */
@Composable
private fun PathBar(
    state: FolderUiState,
    gridView: Boolean,
    onGoUp: () -> Unit,
    onGoTo: (Int) -> Unit,
    onRefresh: () -> Unit,
    onToggleGridView: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.canGoUp) {
            IconButton(onClick = onGoUp) {
                Icon(PixelIcons.Back, contentDescription = tr(R.string.folder_up))
            }
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.path.forEachIndexed { index, level ->
                if (index > 0) {
                    Icon(
                        PixelIcons.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val isCurrent = index == state.path.lastIndex
                TextButton(onClick = { onGoTo(index) }, enabled = !isCurrent) {
                    Text(
                        text = level.name,
                        maxLines = 1,
                        color = if (isCurrent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        IconButton(onClick = onToggleGridView) {
            if (gridView) {
                Icon(PixelIcons.ListView, contentDescription = tr(R.string.view_list))
            } else {
                Icon(PixelIcons.GridView, contentDescription = tr(R.string.view_grid))
            }
        }
        IconButton(onClick = onRefresh) {
            Icon(PixelIcons.Refresh, contentDescription = tr(R.string.refresh))
        }
    }
}

/** Horizontal row of unfinished recent documents. */
@Composable
internal fun ContinueReadingRow(documents: List<Document>, horizontalPadding: Dp, onOpen: (Uri) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp)) {
        Text(
            tr(R.string.continue_reading),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 6.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(documents, key = { it.uri }) { document ->
                ContinueCard(document, onClick = { onOpen(Uri.parse(document.uri)) })
            }
        }
    }
}

@Composable
private fun ContinueCard(document: Document, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.width(240.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            DocumentCover(
                uri = Uri.parse(document.uri),
                format = document.format,
                sizeBytes = document.sizeBytes,
                modifier = Modifier.width(44.dp).aspectRatio(COVER_ASPECT),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    document.displayName.substringBeforeLast('.'),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${(document.progress * 100).toInt()}% · ${document.format.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(progress = { document.progress }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** Small square tile with the icon and the name inside. */
@Composable
private fun FolderCell(entry: FolderEntry, onClick: () -> Unit) {
    Box(Modifier.padding(4.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .clickable(onClick = onClick)
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(PixelIcons.Folder, contentDescription = null, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                text = entry.name,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Big cover, progress on top, name without extension. */
@Composable
private fun FileCell(entry: FolderEntry, progress: Float?, onClick: () -> Unit) {
    val format = entry.format ?: return
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(6.dp),
    ) {
        Box {
            DocumentCover(
                uri = entry.uri,
                format = format,
                sizeBytes = entry.sizeBytes,
                iconSize = 40.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(COVER_ASPECT),
            )
            if (progress != null && progress > 0f) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(4.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = entry.name.substringBeforeLast('.'),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FolderRow(entry: FolderEntry, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            Icon(
                PixelIcons.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(36.dp),
            )
        },
        headlineContent = { Text(entry.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        trailingContent = { Icon(PixelIcons.ChevronRight, contentDescription = null) },
    )
}

@Composable
private fun FileRow(entry: FolderEntry, progress: Float?, onClick: () -> Unit) {
    val format = entry.format ?: return
    val context = LocalContext.current
    val size = if (entry.sizeBytes >= 0) " · " + Formatter.formatShortFileSize(context, entry.sizeBytes) else ""
    val percent = progress?.let { " · ${(it * 100).toInt()}%" }.orEmpty()

    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { ListCover(entry.uri, format, entry.sizeBytes) },
        headlineContent = { Text(entry.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Column {
                Text("${format.label}$size$percent")
                if (progress != null && progress > 0f) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                }
            }
        },
    )
}

@Composable
private fun RecentTab(
    documents: List<Document>?,
    contentPadding: PaddingValues,
    onOpenDocument: (Uri) -> Unit,
    onRemove: (Document) -> Unit,
) {
    // Still loading: stay blank for that moment instead of flashing the empty message.
    if (documents == null) return
    if (documents.isEmpty()) {
        CenteredMessage(
            title = tr(R.string.recent_empty_title),
            body = tr(R.string.recent_empty_body),
        )
        return
    }
    LazyColumn(contentPadding = contentPadding) {
        items(documents, key = { it.uri }) { document ->
            RecentRow(
                document = document,
                onClick = { onOpenDocument(Uri.parse(document.uri)) },
                onRemove = { onRemove(document) },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun RecentRow(
    document: Document,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val context = LocalContext.current
    val size = if (document.sizeBytes >= 0) {
        " · " + Formatter.formatShortFileSize(context, document.sizeBytes)
    } else ""
    val percent = (document.progress * 100).toInt()

    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { ListCover(Uri.parse(document.uri), document.format, document.sizeBytes) },
        headlineContent = {
            Text(document.displayName, maxLines = 2, overflow = TextOverflow.Ellipsis)
        },
        supportingContent = {
            Column {
                Text("${document.format.label}$size · $percent%")
                if (document.progress > 0f) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { document.progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        trailingContent = {
            IconButton(onClick = onRemove) {
                Icon(PixelIcons.Close, contentDescription = tr(R.string.remove_from_recent))
            }
        },
    )
}

@Composable
private fun ListCover(uri: Uri, format: DocumentFormat, sizeBytes: Long) {
    DocumentCover(
        uri = uri,
        format = format,
        sizeBytes = sizeBytes,
        modifier = Modifier
            .width(44.dp)
            .aspectRatio(COVER_ASPECT),
    )
}

@Composable
internal fun CenteredMessage(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            PixelIcons.MenuBook,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        if (actionLabel != null) {
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
        if (secondaryLabel != null) {
            TextButton(onClick = onSecondary) { Text(secondaryLabel, color = MaterialTheme.colorScheme.error) }
        }
    }
}
