package com.dientuki.blaster

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private const val SWIPE_SHARE = 1f / 3

class SwipeOut(val spoken: String, val label: Int = R.string.queue_remove, val remove: suspend () -> Boolean)

// Spec 046, REQ-1 REQ-2 REQ-5
@Composable
fun favoriteSwipe(song: Song): (() -> Unit)? {
    val app = LocalContext.current.applicationContext as BlasterApplication
    if (!song.available || isFavorite(listOf(song))) return null
    return { app.changes.addToFavorites(listOf(song)) }
}

// Spec 044, REQ-1
// Spec 046, REQ-1 REQ-2 REQ-3 REQ-5 NFR-4 NFR-6
@Composable
fun SwipeRow(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onFavorite: (() -> Unit)? = null,
    onRemove: SwipeOut? = null,
    surface: Color = MaterialTheme.colorScheme.background,
    content: @Composable (List<CustomAccessibilityAction>) -> Unit,
) {
    val state = remember {
        SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, positionalThreshold = { it * SWIPE_SHARE })
    }
    val scope = rememberCoroutineScope()
    val atRest = state.dismissDirection == SwipeToDismissBoxValue.Settled
    var right by remember { mutableStateOf(onFavorite != null) }
    var left by remember { mutableStateOf(onRemove != null) }
    SideEffect {
        if (atRest) {
            right = onFavorite != null
            left = onRemove != null
        }
    }
    val favorite by rememberUpdatedState(onFavorite)
    val remove by rememberUpdatedState(onRemove)
    val spokenFavorite = stringResource(R.string.option_add_to_favorites)
    val actions = buildList {
        if (enabled && onFavorite != null) {
            add(CustomAccessibilityAction(spokenFavorite) {
                favorite?.invoke()
                true
            })
        }
        if (enabled && onRemove != null) {
            add(CustomAccessibilityAction(onRemove.spoken) {
                scope.launch { remove?.remove?.invoke() }
                true
            })
        }
    }
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        enableDismissFromStartToEnd = right,
        enableDismissFromEndToStart = left,
        gesturesEnabled = enabled && (right || left),
        onDismiss = { side ->
            scope.launch {
                if (side == SwipeToDismissBoxValue.StartToEnd) {
                    favorite?.invoke()
                    state.reset()
                } else if (remove?.remove?.invoke() != true) {
                    state.reset()
                }
            }
        },
        backgroundContent = {
            when (state.dismissDirection) {
                SwipeToDismissBoxValue.StartToEnd ->
                    FavoriteBehind(solid = state.targetValue == SwipeToDismissBoxValue.StartToEnd)
                SwipeToDismissBoxValue.EndToStart -> remove?.let { RemoveBehind(it.label) }
                SwipeToDismissBoxValue.Settled -> {}
            }
        },
    ) {
        Box(Modifier.background(surface)) { content(actions) }
    }
}

@Composable
private fun FavoriteBehind(solid: Boolean) {
    val colors = MaterialTheme.colorScheme
    val content = if (solid) colors.onPrimary else colors.primary
    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (solid) colors.primary else colors.primaryContainer)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_favorite_filled), contentDescription = null, Modifier.size(20.dp), tint = content)
        Text(stringResource(R.string.option_add_to_favorites), color = content, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun RemoveBehind(label: Int) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val error = MaterialTheme.colorScheme.error
        Text(stringResource(label), color = error, style = MaterialTheme.typography.bodyMedium)
        Icon(painterResource(R.drawable.ic_delete), contentDescription = null, Modifier.size(20.dp), tint = error)
    }
}
