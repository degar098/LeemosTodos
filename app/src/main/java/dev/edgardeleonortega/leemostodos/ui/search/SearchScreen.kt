package dev.edgardeleonortega.leemostodos.ui.search

import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcons
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import dev.edgardeleonortega.leemostodos.i18n.trPlural
import android.net.Uri
import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.edgardeleonortega.leemostodos.data.index.IndexStatus
import dev.edgardeleonortega.leemostodos.data.index.IndexedFile
import dev.edgardeleonortega.leemostodos.data.index.LibraryIndex
import dev.edgardeleonortega.leemostodos.ui.common.DocumentCover

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onOpenDocument: (Uri) -> Unit,
    viewModel: SearchViewModel = viewModel(factory = SearchViewModel.Factory),
) {
    val results by viewModel.results.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val indexedCount by viewModel.indexedCount.collectAsStateWithLifecycle()
    val progressByUri by viewModel.progressByUri.collectAsStateWithLifecycle()

    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(PixelIcons.Back, contentDescription = tr(R.string.back))
                    }
                },
                title = {
                    TextField(
                        value = viewModel.query,
                        onValueChange = viewModel::onQueryChange,
                        placeholder = { Text(tr(R.string.search_placeholder)) },
                        singleLine = true,
                        leadingIcon = { Icon(PixelIcons.Search, contentDescription = null) },
                        trailingIcon = {
                            if (viewModel.query.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onQueryChange("") }) {
                                    Icon(PixelIcons.Close, contentDescription = tr(R.string.clear_search))
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                    )
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            FilterRow(selected = filter, onSelect = viewModel::onFilterChange)
            IndexStatusLine(status = status, indexedCount = indexedCount)
            HorizontalDivider()

            val list = results
            when {
                !viewModel.hasFolder -> Message(tr(R.string.search_choose_folder_first))
                list == null -> Message(
                    tr(R.string.search_hint),
                )
                list.isEmpty() -> Message(
                    if (viewModel.query.isBlank()) tr(R.string.search_no_type)
                    else tr(R.string.search_no_results, viewModel.query.trim()),
                )
                else -> LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                    items(list, key = { it.uri.toString() }) { file ->
                        ResultRow(
                            file = file,
                            progress = progressByUri[file.uri.toString()],
                            onClick = {
                                keyboard?.hide()
                                onOpenDocument(file.uri)
                            },
                        )
                        HorizontalDivider()
                    }
                    if (list.size >= LibraryIndex.MAX_RESULTS) {
                        item {
                            Text(
                                text = tr(R.string.search_first_results, LibraryIndex.MAX_RESULTS),
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterRow(selected: FormatFilter, onSelect: (FormatFilter) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FormatFilter.entries.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(option.label) },
            )
        }
    }
}

@Composable
private fun IndexStatusLine(status: IndexStatus, indexedCount: Int) {
    Column(Modifier.fillMaxWidth()) {
        if (status is IndexStatus.Scanning) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        val text = when (status) {
            is IndexStatus.Scanning -> trPlural(R.plurals.search_indexing, status.found)
            is IndexStatus.Failed -> status.message
            IndexStatus.Idle -> trPlural(R.plurals.search_indexed, indexedCount)
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (status is IndexStatus.Failed) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun ResultRow(file: IndexedFile, progress: Float?, onClick: () -> Unit) {
    val context = LocalContext.current
    val size = if (file.sizeBytes >= 0) " · " + Formatter.formatShortFileSize(context, file.sizeBytes) else ""
    val percent = progress?.let { " · ${(it * 100).toInt()}%" }.orEmpty()

    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            DocumentCover(
                uri = file.uri,
                format = file.format,
                sizeBytes = file.sizeBytes,
                modifier = Modifier
                    .width(44.dp)
                    .aspectRatio(2f / 3f),
            )
        },
        headlineContent = { Text(file.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Column {
                Text("${file.format.label}$size$percent")
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        PixelIcons.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = file.folderPath,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
    )
}

@Composable
private fun Message(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
    )
}
