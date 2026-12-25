package com.dientuki.blaster

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Spec 019, REQ-4 NFR-4
class History(
    private val dao: HistoryDao,
    private val scope: CoroutineScope,
    private val now: () -> Long = System::currentTimeMillis,
    private val onFailed: () -> Unit,
) {
    val paths: StateFlow<List<String>?> =
        dao.paths().catch { onFailed() }.stateIn(scope, SharingStarted.Eagerly, null)

    private var last: String? = null

    fun add(path: String) {
        if (path == last) return
        last = path
        val heard = HeardEntity(path, now())
        scope.launch { saving(onFailed) { dao.insert(heard) } }
    }
}
