package com.dientuki.blaster

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val HIDE_AFTER_MS = 2_000L
private val thumbHeight = 56.dp
private val touchWidth = 48.dp
private val touchHeight = 72.dp

// Spec 002, REQ-50
@Composable
fun BoxScope.FastScroll(state: LazyGridState, below: Dp = 0.dp, label: (Int) -> String) {
    var shown by remember(state) { mutableStateOf(false) }
    var dragging by remember(state) { mutableStateOf(false) }
    var dragTop by remember(state) { mutableFloatStateOf(0f) }
    var height by remember { mutableIntStateOf(0) }
    val scrolling = state.isScrollInProgress
    LaunchedEffect(state, scrolling, dragging) {
        if (scrolling || dragging) {
            shown = true
        } else {
            delay(HIDE_AFTER_MS)
            shown = false
        }
    }
    val scrollable by remember(state) { derivedStateOf { state.canScrollForward || state.canScrollBackward } }
    val position by remember(state) {
        derivedStateOf {
            val info = state.layoutInfo
            val steps = (info.totalItemsCount - info.visibleItemsInfo.size).coerceAtLeast(1)
            if (!state.canScrollForward) 1f else (state.firstVisibleItemIndex.toFloat() / steps).coerceAtMost(1f)
        }
    }
    val thumb = with(LocalDensity.current) { touchHeight.toPx() }

    Box(Modifier.matchParentSize().padding(bottom = below).onSizeChanged { height = it.height }) {
        val travel = height - thumb
        if (!shown || !scrollable || travel <= 0f) return@Box
        val top = { if (dragging) dragTop else position * travel }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(0, top().roundToInt()) }
                .size(width = touchWidth, height = touchHeight)
                .systemGestureExclusion()
                .pointerInput(state, travel) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            dragTop = position * travel
                            dragging = true
                        },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    ) { change, amount ->
                        change.consume()
                        dragTop = (dragTop + amount).coerceIn(0f, travel)
                        val info = state.layoutInfo
                        val last = info.totalItemsCount - 1
                        val steps = (info.totalItemsCount - info.visibleItemsInfo.size).coerceAtLeast(0)
                        state.requestScrollToItem(
                            if (dragTop >= travel) last else (dragTop / travel * steps).roundToInt(),
                        )
                    }
                },
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp)
                    .width(8.dp)
                    .height(thumbHeight)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp)),
            )
        }

        if (dragging) {
            val current by remember(state, label) { derivedStateOf { label(state.firstVisibleItemIndex) } }
            val shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 32.dp, bottomEnd = 6.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(-touchWidth.roundToPx(), (top() + 4.dp.toPx()).roundToInt()) }
                    .shadow(8.dp, shape)
                    .background(MaterialTheme.colorScheme.primary, shape)
                    .widthIn(min = 64.dp)
                    .height(64.dp)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = current,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}
