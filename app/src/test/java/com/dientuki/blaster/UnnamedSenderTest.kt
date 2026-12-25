// Defends against the guard of the main thread swallowing an error it was not written for, which
// would leave the app running broken with no crash to show it.
package com.dientuki.blaster

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnnamedSenderTest {
    @Test
    fun `takes only the error of a sender with no name`() {
        assertTrue(isFromUnnamedSender(IllegalArgumentException("packageName should be nonempty")))
        assertFalse(isFromUnnamedSender(IllegalArgumentException("Receiver not registered")))
        assertFalse(isFromUnnamedSender(IllegalArgumentException()))
        assertFalse(isFromUnnamedSender(IllegalStateException("packageName should be nonempty")))
    }
}
