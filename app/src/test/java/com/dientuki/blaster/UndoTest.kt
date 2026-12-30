// Defends against an undo that leaves a list in another order, or that undoes something else.
package com.dientuki.blaster

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private val before = listOf("a", "b", "c", "d", "e")

class UndoTest {
    @Test
    fun `puts back the first, the last and several songs in their places`() {
        assertEquals(before, putBack(before - "a", before, listOf("a")))
        assertEquals(before, putBack(before - "e", before, listOf("e")))
        assertEquals(before, putBack(listOf("b", "d"), before, listOf("e", "a", "c")))
        assertEquals(before, putBack(emptyList(), before, before))
    }

    @Test
    fun `keeps what was changed in between`() {
        assertEquals(listOf("new", "a", "b", "c", "e"), putBack(listOf("new", "a", "c", "e"), before - "d", listOf("b")))
        assertEquals(listOf("e", "c", "d", "a"), putBack(listOf("e", "c", "a"), before - "b", listOf("d")))
        assertEquals(listOf("a", "b", "c", "d", "e"), putBack(before, before, listOf("c")))
    }

    // Spec 046, REQ-4
    @Test
    fun `offers only the last change, for a few seconds`() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        var withdrawn = 0
        val undone = mutableListOf<String>()
        val undo = Undo(scope) { withdrawn++ }

        undo.offer(1) { undone += "first" }
        undo.offer(2) { undone += "second" }
        assertEquals(2, undo.offer.value?.text)
        undo.take()
        delay(50)
        undo.take()
        delay(50)

        assertEquals(listOf("second"), undone)
        assertEquals(2, withdrawn)
        undo.offer(3) {}
        delay(UNDO_MS + 200)
        assertNull(undo.offer.value)
        scope.cancel()
    }
}
