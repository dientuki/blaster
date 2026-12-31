package com.dientuki.blaster

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class GridView(val gridAtFirst: Boolean) {
    Library(true),
    Artist(true),
    Genre(true),
    // Spec 047, REQ-6
    Decade(true),
    History(false),
    // Spec 043, REQ-6
    Statistics(false),
}

private fun keyOf(view: GridView) = booleanPreferencesKey("grid_${view.name.lowercase()}")

// Spec 002, REQ-49
class GridChoice(private val context: Context, private val scope: CoroutineScope) {
    val current: StateFlow<Map<GridView, Boolean>> = context.settings.data
        .map { saved -> GridView.entries.associateWith { saved[keyOf(it)] ?: it.gridAtFirst } }
        .stateIn(scope, SharingStarted.Eagerly, GridView.entries.associateWith { it.gridAtFirst })

    fun toggle(view: GridView) {
        scope.launch {
            context.settings.edit { it[keyOf(view)] = !(it[keyOf(view)] ?: view.gridAtFirst) }
        }
    }
}

@Composable
fun rememberGrid(view: GridView): Pair<Boolean, () -> Unit> {
    val choice = (LocalContext.current.applicationContext as BlasterApplication).gridChoice
    val grids by choice.current.collectAsStateWithLifecycle()
    return grids.getValue(view) to { choice.toggle(view) }
}
