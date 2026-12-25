package com.dientuki.blaster

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

private const val SCROLL_SHARE = 0.25f

// Spec 008, REQ-11 NFR-5
class Reorder(
    private val list: LazyListState,
    private val indexOf: (String) -> Int,
    private val onMove: (key: String, to: Int) -> Unit,
    private val onDrop: (key: String) -> Unit,
) {
    var dragged by mutableStateOf<String?>(null)
        private set
    private var top by mutableFloatStateOf(0f)

    private fun itemOf(key: String): LazyListItemInfo? = list.layoutInfo.visibleItemsInfo.find { it.key == key }

    fun start(key: String) {
        top = itemOf(key)?.offset?.toFloat() ?: return
        dragged = key
    }

    fun drag(by: Float) {
        if (dragged == null) return
        top += by
        settle()
    }

    fun end() {
        val key = dragged ?: return
        dragged = null
        onDrop(key)
    }

    fun translationOf(key: String): Float = top - (itemOf(key)?.offset ?: return 0f)

    private fun settle() {
        val key = dragged ?: return
        val own = itemOf(key) ?: return
        val centre = top + own.size / 2f
        val over = list.layoutInfo.visibleItemsInfo.find {
            it.key != key && centre >= it.offset && centre < it.offset + it.size
        } ?: return
        val from = indexOf(key)
        if (from < 0 || (over.index > from) != (centre > own.offset + own.size / 2f)) return
        val first = list.firstVisibleItemIndex
        if (from == first || over.index == first) {
            list.requestScrollToItem(first, list.firstVisibleItemScrollOffset)
        }
        onMove(key, over.index)
    }

    suspend fun scrollAtEdges(edge: Float) {
        while (dragged != null) {
            val size = itemOf(dragged ?: return)?.size ?: 0
            val start = list.layoutInfo.viewportStartOffset + edge
            val end = list.layoutInfo.viewportEndOffset - edge
            val past = when {
                top < start -> top - start
                top + size > end -> top + size - end
                else -> 0f
            }
            if (past != 0f && list.scrollBy(past.coerceIn(-edge, edge) * SCROLL_SHARE) != 0f) settle()
            withFrameNanos {}
        }
    }
}

@Composable
fun rememberReorder(
    list: LazyListState,
    indexOf: (String) -> Int,
    onMove: (key: String, to: Int) -> Unit,
    onDrop: (key: String) -> Unit,
): Reorder {
    val currentIndexOf by rememberUpdatedState(indexOf)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnDrop by rememberUpdatedState(onDrop)
    val reorder = remember(list) {
        Reorder(list, { currentIndexOf(it) }, { key, to -> currentOnMove(key, to) }, { currentOnDrop(it) })
    }
    val edge = with(LocalDensity.current) { 48.dp.toPx() }
    LaunchedEffect(reorder.dragged) { reorder.scrollAtEdges(edge) }
    return reorder
}

fun Modifier.reorderHandle(reorder: Reorder, key: String): Modifier = pointerInput(reorder, key) {
    detectDragGestures(
        onDragStart = { reorder.start(key) },
        onDragEnd = reorder::end,
        onDragCancel = reorder::end,
    ) { change, amount ->
        change.consume()
        reorder.drag(amount.y)
    }
}

fun LazyItemScope.reorderable(reorder: Reorder, key: String): Modifier =
    if (reorder.dragged == key) {
        Modifier.zIndex(1f).graphicsLayer { translationY = reorder.translationOf(key) }
    } else {
        Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)
    }
