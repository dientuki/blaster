// Defends against a key that freezes the app some seconds later, with nothing wrong before.
package com.dientuki.blaster

import android.app.Notification
import android.app.NotificationManager
import android.os.Looper
import android.view.KeyEvent
import androidx.media3.session.DefaultMediaNotificationProvider
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf

private val one = Made("one")
private val two = Made("two")

class PlaybackKeysTest : PlaybackBench() {
    @Test
    fun `pause ends without music or a notification`() = keyThatPlaysNothing(KeyEvent.KEYCODE_MEDIA_PAUSE)

    @Test
    fun `next ends without music or a notification`() = keyThatPlaysNothing(KeyEvent.KEYCODE_MEDIA_NEXT)

    @Test
    fun `previous ends without music or a notification`() = keyThatPlaysNothing(KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    @Test
    fun `stop ends without music or a notification`() = keyThatPlaysNothing(KeyEvent.KEYCODE_MEDIA_STOP)

    @Test
    fun `play sounds and its key going up does not stop it`() {
        remember()
        val service = startService()

        service.press(KeyEvent.KEYCODE_MEDIA_PLAY)
        await("a notification") { shadowOf(service).lastForegroundNotification != null }
        advanceUntil("the song to sound") { soundingSongs() == listOf("one") }
        service.press(KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.ACTION_UP, 2)
        advance(2_000)

        assertEquals(listOf("one"), soundingSongs())
        assertTrue(!shadowOf(service).isStoppedBySelf)
        assertNotEquals("the waiting notification is replaced", waitingTitle(), shownTitle())
    }

    @Test
    fun `play with no queue ends like pause`() {
        library(one)
        val service = startService()

        service.press(KeyEvent.KEYCODE_MEDIA_PLAY)
        await("the service to stop") { shadowOf(service).isStoppedBySelf }

        assertDropped(service)
    }

    @Test
    fun `play with a queue not ready in 8 seconds ends like pause`() {
        library(one)
        save(SavedQueue(listOf(one.path, "$BENCH_PHONE:Music/lost.opus"), listOf(0, 1), 0, 0, false, QueueKind.Ordinary))
        val listing = CountDownLatch(1)
        FakeDocuments.listing = listing
        app.scanner.request()
        await("the scan") { app.scanner.status.value !is ScanStatus.Idle }
        val service = startService()

        service.press(KeyEvent.KEYCODE_MEDIA_PLAY)
        val waiting = shadowOf(service).lastForegroundNotification!!
        assertEquals(waitingTitle(), waiting.extras.getCharSequence(Notification.EXTRA_TITLE).toString())
        assertNull(waiting.extras.getCharSequence(Notification.EXTRA_TEXT))
        assertEquals(R.drawable.ic_notification, waiting.smallIcon.resId)
        assertNull(waiting.actions)
        shadowOf(Looper.getMainLooper()).idleFor(9, TimeUnit.SECONDS)

        assertDropped(service)
        listing.countDown()
        await("the scan to end") { app.scanner.status.value is ScanStatus.Idle }
    }

    @Test
    fun `play with the folder out of reach leaves no notification of the start`() {
        remember()
        Bench.bad += one.path
        FakeDocuments.gone += BENCH_PHONE
        val service = startService()

        service.press(KeyEvent.KEYCODE_MEDIA_PLAY)
        advanceUntil("the notice") { notices.any { it is Notice.FolderUnavailable } }
        advance(2_000)

        assertEquals(emptyList<String>(), soundingSongs())
        assertNotEquals(waitingTitle(), shownTitle())
    }

    @Test
    fun `next from the notification goes to the next song when one is loaded`() {
        start(one, two)
        play(one, two)
        controller.pause()
        advance(500)

        running.press(KeyEvent.KEYCODE_MEDIA_NEXT)
        advanceUntil("the next song") { current() == "two" }

        assertTrue(!shadowOf(running).isStoppedBySelf)
    }

    private fun keyThatPlaysNothing(code: Int) {
        remember()
        val service = startService()

        service.press(code)

        assertDropped(service)
        service.press(code, KeyEvent.ACTION_UP, 2)
        advance(1_000)
        assertDropped(service)
        assertEquals(emptyList<String>(), soundingSongs())
    }

    private fun assertDropped(service: BenchService) {
        assertEquals("startForeground was called", DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID, shadowOf(service).lastForegroundNotificationId)
        assertTrue(shadowOf(service).isForegroundStopped)
        assertTrue(shadowOf(service).notificationShouldRemoved)
        assertTrue(shadowOf(service).isStoppedBySelf)
        assertNull(shownTitle())
    }

    private fun remember() {
        library(one, two)
        save(SavedQueue(listOf(one.path, two.path), listOf(0, 1), 0, 0, false, QueueKind.Ordinary))
    }

    private fun waitingTitle() = app.getString(R.string.app_name)

    private fun shownTitle(): String? = shadowOf(app.getSystemService(NotificationManager::class.java))
        .getNotification(DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID)
        ?.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
}
