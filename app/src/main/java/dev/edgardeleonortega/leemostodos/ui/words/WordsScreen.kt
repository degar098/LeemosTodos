package dev.edgardeleonortega.leemostodos.ui.words

import android.app.Application
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.edgardeleonortega.leemostodos.LeemosTodosApp
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.data.index.TextNormalizer
import dev.edgardeleonortega.leemostodos.domain.model.SavedWord
import dev.edgardeleonortega.leemostodos.i18n.tr
import dev.edgardeleonortega.leemostodos.ui.common.defineWord
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcons
import dev.edgardeleonortega.leemostodos.ui.reader.book.BookReaderActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcon as Icon

class WordsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as LeemosTodosApp).container.savedWordRepository

    val query = MutableStateFlow("")

    /** null while the list loads. */
    val words: StateFlow<List<SavedWord>?> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Matches word, sentence and book, ignoring case and accents. */
    val filtered: StateFlow<List<SavedWord>> = combine(words, query) { list, q ->
        val terms = TextNormalizer.words(q)
        list.orEmpty().filter { w ->
            val haystack = TextNormalizer.normalize("${w.word} ${w.context} ${w.documentName}")
            terms.all { it in haystack }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun delete(word: SavedWord) = repository.delete(word.id)

    fun undoDelete(word: SavedWord) = repository.restore(word)

    /** Every saved word to [uri] as CSV (UTF-8 with BOM, so spreadsheet apps read the accents). */
    suspend fun export(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)
            val csv = buildString {
                append('\uFEFF')
                append(tr(R.string.words_csv_header)).append("\r\n")
                for (w in repository.all()) {
                    append(listOf(w.word, w.context, w.documentName, date.format(Date(w.createdAt))).joinToString(",") { csvField(it) })
                    append("\r\n")
                }
            }
            val out = getApplication<Application>().contentResolver.openOutputStream(uri, "wt") ?: error("no stream")
            out.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
        }.isSuccess
    }

    private fun csvField(value: String) = "\"" + value.replace("\"", "\"\"") + "\""

    companion object {
        val Factory = viewModelFactory { initializer { WordsViewModel(this[APPLICATION_KEY] as Application) } }
    }
}

/** "My words": what the user saved while reading, with the sentence and the book it came from. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordsScreen(onBack: () -> Unit, viewModel: WordsViewModel = viewModel(factory = WordsViewModel.Factory)) {
    val context = LocalContext.current
    val words by viewModel.words.collectAsStateWithLifecycle()
    val filtered by viewModel.filtered.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = viewModel.export(uri)
                snackbar.showSnackbar(tr(if (ok) R.string.words_exported else R.string.export_failed))
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(R.string.my_words)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(PixelIcons.Back, tr(R.string.back)) } },
                actions = {
                    if (!words.isNullOrEmpty()) {
                        IconButton(onClick = { exporter.launch(tr(R.string.words_file_name)) }) {
                            Icon(PixelIcons.Download, tr(R.string.export_words))
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            val all = words
            when {
                all == null -> Unit
                all.isEmpty() -> EmptyWords(Modifier.align(Alignment.Center))
                else -> Column(Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { viewModel.query.value = it },
                        placeholder = { Text(tr(R.string.words_search)) },
                        leadingIcon = { Icon(PixelIcons.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    if (filtered.isEmpty()) {
                        Text(
                            tr(R.string.words_no_results),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                        )
                    }
                    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(filtered, key = { it.id }) { word ->
                            WordRow(
                                word = word,
                                onOpen = {
                                    context.startActivity(BookReaderActivity.intent(context, Uri.parse(word.documentUri), word.position))
                                },
                                onDefine = { defineWord(context, word.word) },
                                onDelete = {
                                    viewModel.delete(word)
                                    scope.launch {
                                        val result = snackbar.showSnackbar(tr(R.string.word_deleted, word.word), actionLabel = tr(R.string.undo))
                                        if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete(word)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordRow(word: SavedWord, onOpen: () -> Unit, onDefine: () -> Unit, onDelete: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val date = remember(word.createdAt) { DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(word.createdAt)) }
    ListItem(
        modifier = Modifier.clickable(onClick = onOpen),
        headlineContent = { Text(word.word, style = MaterialTheme.typography.titleMedium) },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    remember(word) { emphasize(word.context, word.word) },
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOf(word.documentName, date).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        trailingContent = {
            Row {
                IconButton(onClick = onDefine) { Icon(PixelIcons.Search, tr(R.string.define)) }
                IconButton(onClick = onDelete) { Icon(PixelIcons.Delete, tr(R.string.delete)) }
            }
        },
    )
}

@Composable
private fun EmptyWords(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(PixelIcons.Words, contentDescription = null, modifier = Modifier.size(64.dp))
        Text(tr(R.string.words_empty_title), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(
            tr(R.string.words_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** The sentence with the saved word in bold (first match, ignoring case). */
private fun emphasize(sentence: String, word: String): AnnotatedString {
    val at = sentence.indexOf(word, ignoreCase = true)
    if (at < 0) return AnnotatedString(sentence)
    return buildAnnotatedString {
        append(sentence, 0, at)
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(sentence, at, at + word.length) }
        append(sentence, at + word.length, sentence.length)
    }
}
