// Defends against songs counted as heard that were skipped, and songs heard that are not counted.
package com.dientuki.blaster

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val LENGTH = 200_000L

class ListeningTest {
    private var time = 0L
    private val heard = mutableListOf<String>()
    private val left = mutableListOf<String>()
    private val listening = Listening({ time }, heard::add, left::add)

    private fun play(path: String, length: Long? = LENGTH) {
        listening.start(path)
        listening.update(sounding = true, length = length)
    }

    private fun sound(ms: Long, length: Long? = LENGTH) {
        time += ms
        listening.update(sounding = true, length = length)
    }

    // Spec 016, AC-13
    @Test
    fun `counts a song once when half of it has sounded, not before`() {
        play("one")

        sound(99_999)
        assertEquals(emptyList<String>(), heard)

        sound(1)
        sound(5_000)
        assertEquals(listOf("one"), heard)
    }

    // Spec 016, AC-13
    @Test
    fun `does not count the time paused`() {
        play("one")
        sound(60_000)
        listening.update(sounding = false, length = LENGTH)

        time += 600_000
        listening.update(sounding = false, length = LENGTH)
        assertEquals(emptyList<String>(), heard)

        listening.update(sounding = true, length = LENGTH)
        sound(40_000)
        assertEquals(listOf("one"), heard)
    }

    // Spec 016, AC-13
    @Test
    fun `does not count a song taken to its end with the bar`() {
        play("one")
        sound(20_000)
        sound(5_000)
        listening.start("two", leftAtItsEnd = true)

        assertEquals(emptyList<String>(), heard)
    }

    // Spec 016, AC-13
    @Test
    fun `counts again a song that sounds twice without a change`() {
        play("one")

        sound(LENGTH + 99_999)
        assertEquals(listOf("one"), heard)

        sound(1)
        assertEquals(listOf("one", "one"), heard)
    }

    // Spec 016, AC-13
    @Test
    fun `counts again the same song put again`() {
        play("one")
        sound(100_000)
        play("one")
        sound(100_000)

        assertEquals(listOf("one", "one"), heard)
    }

    // Spec 016, REQ-9
    @Test
    fun `credits the time to the song that leaves`() {
        play("one")
        time += 100_000
        listening.start("two", leftAtItsEnd = false)
        listening.update(sounding = true, length = LENGTH)
        sound(99_000)

        assertEquals(listOf("one"), heard)
    }

    // Spec 016, AC-13
    @Test
    fun `counts a song of unknown length only when it ends`() {
        play("skipped", length = null)
        sound(3_600_000, length = null)
        listening.start("finished", leftAtItsEnd = false)
        listening.update(sounding = true, length = null)
        sound(1_000, length = null)
        assertEquals(emptyList<String>(), heard)

        listening.start("last", leftAtItsEnd = true)
        listening.update(sounding = true, length = null)
        sound(1_000, length = null)
        listening.end()
        listening.start(null)

        assertEquals(listOf("finished", "last"), heard)
    }

    // Spec 019, AC-1
    @Test
    fun `hands a song to History when it is left, if half of it sounded`() {
        play("skipped")
        sound(99_000)
        play("heard")
        sound(150_000)
        assertEquals(emptyList<String>(), left)

        listening.start(null)
        listening.end()

        assertEquals(listOf("heard"), left)
    }

    // Spec 019, AC-1
    @Test
    fun `hands the last song of a queue to History once, when it ends`() {
        play("last")
        sound(LENGTH)

        listening.end()
        listening.start(null)

        assertEquals(listOf("last"), left)
    }

    // Spec 016, NFR-6
    @Test
    fun `reports a failure to save or read what was heard and throws nothing`() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        var failures = 0
        val listens = Listens(BrokenDao(), scope) { failures++ }

        listens.add("one")
        repeat(10) { yield() }

        assertNull(listens.read().first())
        assertEquals(2, failures)
        scope.cancel()
    }

    // Spec 043, AC-9
    @Test
    fun `tells a read for statistics that fails apart from nothing heard`() = runBlocking {
        var failures = 0
        val scope = CoroutineScope(coroutineContext + Job())
        val listens = Listens(BrokenDao(), scope, { time }) { failures++ }

        assertNull(listens.between(0, 1).first())
        assertNull(listens.count(0, 1).first())
        assertNull(listens.moments().first())
        assertEquals(3, failures)
        scope.cancel()
    }

    private class BrokenDao : ListenDao {
        override suspend fun insert(listen: ListenEntity) = error("No space left")

        override fun songs() = flow<List<SongListens>> { error("Unreadable") }

        override fun since(since: Long) = flow<List<ListenEntity>> { error("Unreadable") }

        override fun between(from: Long, until: Long) = flow<List<SongListens>> { error("Unreadable") }

        override fun count(from: Long, until: Long) = flow<Int> { error("Unreadable") }

        override fun moments() = flow<List<Long>> { error("Unreadable") }

        override suspend fun paths(): List<String> = error("Unreadable")

        override suspend fun move(from: String, to: String) = error("No space left")
    }
}
