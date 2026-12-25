// Defends against songs heard that are lost, repeated or out of order.
package com.dientuki.blaster

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HistoryTest {
    // Spec 019, AC-1
    @Test
    fun `holds each song once, the last heard first`() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        var time = 0L
        val history = History(FakeDao(), scope, { ++time }) {}

        listOf("one", "two", "three").forEach(history::add)
        assertEquals(listOf("three", "two", "one"), history.paths.first { it?.size == 3 })

        history.add("one")
        assertEquals(listOf("one", "three", "two"), history.paths.first { it?.first() == "one" })
        scope.cancel()
    }

    // Spec 019, AC-1
    @Test
    fun `writes a song reported many times once`() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        val dao = FakeDao()
        val history = History(dao, scope) {}

        repeat(5) { history.add("one") }
        history.paths.first { it?.isNotEmpty() == true }

        assertEquals(1, dao.writes)
        scope.cancel()
    }

    // Spec 019, NFR-4
    @Test
    fun `reports a failure to save or read and throws nothing`() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        var failures = 0
        val history = History(BrokenDao(), scope) { failures++ }

        history.add("one")
        repeat(10) { yield() }

        assertEquals(2, failures)
        assertNull(history.paths.value)
        scope.cancel()
    }

    private class FakeDao : HistoryDao {
        private val rows = MutableStateFlow(emptyMap<String, Long>())
        var writes = 0

        override fun paths() = rows.map { heard -> heard.entries.sortedByDescending { it.value }.map { it.key } }

        override suspend fun insert(heard: HeardEntity) {
            writes++
            rows.value += heard.path to heard.at
        }
    }

    private class BrokenDao : HistoryDao {
        override fun paths() = flow<List<String>> { error("Unreadable") }

        override suspend fun insert(heard: HeardEntity) = error("No space left")
    }
}
