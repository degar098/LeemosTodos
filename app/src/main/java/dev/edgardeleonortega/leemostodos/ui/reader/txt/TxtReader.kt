package dev.edgardeleonortega.leemostodos.ui.reader.txt

import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.graphics.Color
import dev.edgardeleonortega.leemostodos.data.storage.TextMatch
import dev.edgardeleonortega.leemostodos.ui.reader.VolumeKeyPaging
import androidx.compose.foundation.gestures.animateScrollBy
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import dev.edgardeleonortega.leemostodos.ui.theme.ReadingFontFamily
import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.edgardeleonortega.leemostodos.data.storage.TextContent
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged

/** Plain text reader. The saved position is the index of the first visible block. */
@OptIn(FlowPreview::class)
@Composable
fun TxtReader(
    content: TextContent,
    fontSizeSp: Float,
    initialPosition: String?,
    onPositionChanged: (progress: Float, position: String) -> Unit,
    modifier: Modifier = Modifier,
    /** Search match to highlight. */
    highlight: TextMatch? = null,
    /** Block to jump to (a search result); [onJumpHandled] acknowledges it. */
    jumpTo: Int? = null,
    onJumpHandled: () -> Unit = {},
    /** Reports the top visible block right away (for bookmarks). */
    onFirstVisible: (Int) -> Unit = {},
) {
    val blocks = content.blocks
    val initialIndex = (initialPosition?.toIntOrNull() ?: 0).coerceIn(0, maxOf(0, blocks.lastIndex))
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val scope = rememberCoroutineScope()
    // Volume: move almost a full screen.
    VolumeKeyPaging { forward ->
        val step = listState.layoutInfo.viewportSize.height * 0.9f
        scope.launch { listState.animateScrollBy(if (forward) step else -step) }
    }

    LaunchedEffect(jumpTo) {
        val target = jumpTo ?: return@LaunchedEffect
        listState.scrollToItem(target.coerceIn(0, maxOf(0, blocks.lastIndex)))
        onJumpHandled()
    }
    val firstVisible by rememberUpdatedState(onFirstVisible)
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }.collect { firstVisible(it) }
    }
    val markColor = Color(0x80EA8C2E)

    LaunchedEffect(listState, blocks.size) {
        snapshotFlow {
            val first = listState.firstVisibleItemIndex
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: first
            first to last
        }
            .distinctUntilChanged()
            .debounce(400)
            .collect { (first, last) ->
                val progress = if (blocks.isEmpty()) 0f else (last + 1).toFloat() / blocks.size
                onPositionChanged(progress, first.toString())
            }
    }

    // Flush the position on exit even if the debounce hasn't fired.
    val onPosition by rememberUpdatedState(onPositionChanged)
    DisposableEffect(listState, blocks.size) {
        onDispose {
            val first = listState.firstVisibleItemIndex
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: first
            val progress = if (blocks.isEmpty()) 0f else (last + 1).toFloat() / blocks.size
            onPosition(progress, first.toString())
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    ) {
        itemsIndexed(blocks) { index, block ->
            if (block.isBlank()) {
                Spacer(Modifier.height((fontSizeSp * 0.8f).dp))
            } else {
                val match = highlight?.takeIf { it.block == index && it.end <= block.length }
                Text(
                    text = if (match == null) AnnotatedString(block) else buildAnnotatedString {
                        append(block)
                        addStyle(SpanStyle(background = markColor), match.start, match.end)
                    },
                    fontSize = fontSizeSp.sp,
                    fontFamily = ReadingFontFamily,
                    lineHeight = (fontSizeSp * 1.5f).sp,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
        }
        if (content.truncated) {
            item {
                Text(
                    text = tr(R.string.txt_truncated),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
        }
    }
}
