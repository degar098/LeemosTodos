package dev.edgardeleonortega.leemostodos.ui.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import dev.edgardeleonortega.leemostodos.i18n.trPlural
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcons
import kotlinx.coroutines.delay
import dev.edgardeleonortega.leemostodos.ui.icons.PixelIcon as Icon

/** Where it is (chapter, if any) and the surrounding text. */
data class SearchHit(val title: String?, val before: String, val match: String, val after: String)

data class DocumentSearchState(
    val query: String = "",
    val hits: List<SearchHit> = emptyList(),
    val searching: Boolean = false,
    val done: Boolean = false,
    /** Hit [MAX_SEARCH_RESULTS]. */
    val truncated: Boolean = false,
    /** -1 = none. */
    val active: Int = -1,
)

/** More isn't useful in a list and costs memory. */
const val MAX_SEARCH_RESULTS = 500

/** One letter would match thousands of times. */
const val MIN_SEARCH_CHARS = 2

/** Search field plus results with context. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentSearchSheet(
    state: DocumentSearchState,
    onSearch: (String) -> Unit,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val focus = remember { FocusRequester() }
    // Local state so typing stays smooth; the search runs once typing pauses.
    var query by rememberSaveable { mutableStateOf(state.query) }
    val search by rememberUpdatedState(onSearch)
    LaunchedEffect(query) {
        if (query != state.query) {
            delay(SEARCH_TYPING_DELAY_MS)
            search(query)
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.85f).imePadding()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(tr(R.string.search_doc_placeholder)) },
                leadingIcon = { Icon(PixelIcons.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(PixelIcons.Close, contentDescription = tr(R.string.clear_search), modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .focusRequester(focus),
            )
            // Open with the keyboard up, unless there's already a search to show.
            LaunchedEffect(Unit) {
                if (state.query.isEmpty()) {
                    delay(250)
                    runCatching { focus.requestFocus() }
                }
            }
            if (state.searching) {
                LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp))
            } else {
                Spacer(Modifier.height(8.dp))
            }
            val status = when {
                state.query.trim().length < MIN_SEARCH_CHARS -> null
                state.searching && state.hits.isEmpty() -> tr(R.string.search_searching)
                state.done && state.hits.isEmpty() -> tr(R.string.search_no_results, state.query.trim())
                state.truncated -> tr(R.string.search_first_results, MAX_SEARCH_RESULTS)
                else -> trPlural(R.plurals.search_doc_results, state.hits.size, state.hits.size)
            }
            status?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
            val highlight = SpanStyle(fontWeight = FontWeight.Bold, background = Color(0x66F6C445))
            LazyColumn(Modifier.weight(1f)) {
                itemsIndexed(state.hits) { index, hit ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(index) }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        hit.title?.takeIf { it.isNotBlank() }?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(snippet(hit, highlight), style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                    HorizontalDivider()
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

/** "...before **match** after..." on one line. */
private fun snippet(hit: SearchHit, highlight: SpanStyle): AnnotatedString = buildAnnotatedString {
    val before = hit.before.replace(WHITESPACE, " ").takeLast(SNIPPET_BEFORE).trimStart()
    val after = hit.after.replace(WHITESPACE, " ").take(SNIPPET_AFTER).trimEnd()
    if (before.length >= SNIPPET_BEFORE - 1) append("…")
    append(before)
    withStyle(highlight) { append(hit.match.replace(WHITESPACE, " ")) }
    append(after)
    if (after.length >= SNIPPET_AFTER - 1) append("…")
}

/**
 * Move between results without going back to the list: "3 of 27", previous, next, and close
 * (clears the search highlight).
 */
@Composable
fun SearchResultsPill(
    index: Int,
    count: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenList: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
            IconButton(onClick = onPrevious, enabled = index > 0) {
                Icon(PixelIcons.ChevronLeft, contentDescription = tr(R.string.previous_result), modifier = Modifier.size(20.dp))
            }
            Text(
                tr(R.string.result_x_of_y, index + 1, count),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clickable(onClick = onOpenList).padding(horizontal = 6.dp, vertical = 8.dp),
            )
            IconButton(onClick = onNext, enabled = index < count - 1) {
                Icon(PixelIcons.ChevronRight, contentDescription = tr(R.string.next_result), modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(2.dp))
            IconButton(onClick = onClose) {
                Icon(PixelIcons.Close, contentDescription = tr(R.string.clear_search), modifier = Modifier.size(18.dp))
            }
        }
    }
}

private val WHITESPACE = Regex("\\s+")
private const val SNIPPET_BEFORE = 60
private const val SNIPPET_AFTER = 90
private const val SEARCH_TYPING_DELAY_MS = 400L
