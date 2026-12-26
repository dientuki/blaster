package com.dientuki.blaster

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val SORT_LOG = "BlasterSort"

private fun keyOf(place: SortPlace) = stringPreferencesKey("sort_${place.name.lowercase()}")

// Spec 021, REQ-12
class SortChoice(private val context: Context, private val scope: CoroutineScope) {
    private val chosen = MutableStateFlow(emptyMap<SortPlace, Order>())

    private val saved = context.settings.data
        .map { saved -> SortPlace.entries.associateWith { it.orderFrom(saved[keyOf(it)]) } }
        .catch {
            Log.w(SORT_LOG, "Sort order: not read", it)
            emit(SortPlace.entries.associateWith { place -> place.first })
        }

    val current: StateFlow<Map<SortPlace, Order>> = combine(saved, chosen) { saved, chosen -> saved + chosen }
        .stateIn(scope, SharingStarted.Eagerly, SortPlace.entries.associateWith { it.first })

    fun choose(place: SortPlace, by: SortBy) {
        chosen.update { it + (place to (it[place] ?: current.value.getValue(place)).choose(by)) }
        val order = chosen.value.getValue(place)
        scope.launch {
            try {
                context.settings.edit { it[keyOf(place)] = order.saved() }
            } catch (error: IOException) {
                Log.w(SORT_LOG, "Sort order: not saved", error)
            }
        }
    }
}

@Composable
fun rememberSort(place: SortPlace): Pair<Order, (SortBy) -> Unit> {
    val choice = (LocalContext.current.applicationContext as BlasterApplication).sortChoice
    val orders by choice.current.collectAsStateWithLifecycle()
    return orders.getValue(place) to { by -> choice.choose(place, by) }
}
