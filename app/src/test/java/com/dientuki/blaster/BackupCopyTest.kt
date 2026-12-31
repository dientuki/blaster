// Defends against a backup that takes along what the user heard, or a restored copy that Room cannot open.
package com.dientuki.blaster

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import kotlin.concurrent.thread
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private const val SONGS = 5_941
private const val ONLY_HEARD = "content://card/only-heard/Canción secreta.opus"
private const val LIMIT = 5L * 1024 * 1024
private val SMART = SmartSpec(
    listOf(SmartRule(SmartThing.Genre, Comparison.NoneOf, names = listOf("Live", "Demo"))),
    SmartOrder.Most,
    25,
)
private val KEPT_TABLES = setOf(
    "favorite",
    "playlist",
    "playlist_song",
    "smart_playlist",
    "smart_rule",
    "room_master_table",
    "android_metadata",
)

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class BackupCopyTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val context: Context = RuntimeEnvironment.getApplication()
    private val database: File get() = context.getDatabasePath("playlists")
    private val copy: File get() = File(context.filesDir, "backup/playlists")

    private fun song(number: Int) =
        "content://com.android.externalstorage.documents/tree/1234-5678%3AMusic/document/1234-5678%3AMusic%2F" +
            "Artist%20${number % 400}%2FAlbum%20${number % 900}%2F${number}%20-%20A%20song%20title.opus"

    private val songs = (1..SONGS).map(::song)

    @Before
    fun fill() = runBlocking {
        context.deleteDatabase("playlists")
        copy.delete()
        withDatabase { database ->
            database.favorites().insert(songs.map { FavoriteEntity(it) })
            database.playlists().send(songs, emptyList(), "Everything")
            database.queue().replace(
                listOf(QueueSongEntity(0, ONLY_HEARD, 0)),
                QueueStateEntity(0, 1_000L, false, QueueKind.entries.first(), null),
            )
            database.history().insert(HeardEntity(ONLY_HEARD, 1L))
            repeat(50) { database.listens().insert(ListenEntity(ONLY_HEARD, it.toLong())) }
            database.uses().count(PlaylistKind.Favorites, 0, 1L)
            val id = database.smart().create(SmartPlaylistEntity("Loud", SmartOrder.Most, 25))
            database.smart().insert(SMART.rows(id))
        }
    }

    @After
    fun delete() {
        context.deleteDatabase("playlists")
    }

    private fun <T> withDatabase(block: suspend (PlaylistDatabase) -> T): T {
        val database = openPlaylistDatabase(context)
        try {
            return runBlocking { block(database) }
        } finally {
            database.close()
        }
    }

    private fun <T> read(file: File, block: (SQLiteDatabase) -> T): T =
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use(block)

    private fun SQLiteDatabase.strings(sql: String): List<String> = rawQuery(sql, null).use { rows ->
        buildList { while (rows.moveToNext()) add(rows.getString(0)) }
    }

    private fun SQLiteDatabase.count(table: String) = strings("SELECT COUNT(*) FROM `$table`").single().toInt()

    private fun File.holds(text: String) = String(readBytes(), Charsets.ISO_8859_1)
        .contains(String(text.toByteArray(), Charsets.ISO_8859_1))

    @Test
    fun `the copy holds favorites and playlists and nothing that was heard`() {
        copyForBackup(database, copy)

        read(copy) { saved ->
            val tables = saved.strings("SELECT name FROM sqlite_master WHERE type = 'table'")
            assertTrue(tables.containsAll(listOf("favorite", "playlist", "queue_song", "queue_state", "heard", "listen")))
            tables.filter { it !in KEPT_TABLES && !it.startsWith("sqlite_") }
                .forEach { assertEquals(it, 0, saved.count(it)) }
            assertFalse("listen" in saved.strings("SELECT name FROM sqlite_sequence"))
            assertEquals(SONGS, saved.count("favorite"))
            assertEquals(SONGS, saved.count("playlist_song"))
        }
        assertFalse(copy.holds(ONLY_HEARD))
        assertTrue("${copy.length()} bytes", copy.length() < LIMIT)
        assertEquals(listOf(copy.name), copy.parentFile!!.list()!!.toList())
    }

    @Test
    fun `the original is untouched`() {
        copyForBackup(database, copy)

        withDatabase {
            assertEquals(listOf(ONLY_HEARD), it.history().paths().first())
            assertEquals(1, it.queue().songs().size)
            assertEquals(50, it.listens().since(0).first().size)
        }
    }

    @Test
    fun `Room opens the restored copy and finds favorites and the playlist in order`() = runBlocking {
        copyForBackup(database, copy)
        context.deleteDatabase("playlists")
        val scope = CoroutineScope(Job())
        val settings = PreferenceDataStoreFactory.create(scope = scope) { folder.newFile("a.preferences_pb").apply { delete() } }

        finishRestore(copy, database, settings)

        withDatabase {
            assertEquals(songs.reversed(), it.favorites().paths().first())
            val playlist = it.playlists().playlists().first().single().playlist
            assertEquals(songs, it.playlists().paths(playlist.id))
            val smart = it.smart().saved().single().toSmart()
            assertEquals("Loud" to SMART, smart.name to smart.spec)
            assertTrue(it.uses().uses().isEmpty())
        }
        scope.cancel()
    }

    @Test
    fun `a copy made while another connection writes opens`() {
        val live = openPlaylistDatabase(context)
        val writer = thread {
            runBlocking { repeat(300) { live.listens().insert(ListenEntity(ONLY_HEARD, it.toLong())) } }
        }

        copyForBackup(database, copy)
        writer.join()
        live.close()

        read(copy) {
            assertEquals(listOf("ok"), it.strings("PRAGMA integrity_check"))
            assertEquals(SONGS, it.count("favorite"))
        }
    }

    @Test
    fun `with no database there is no copy`() {
        context.deleteDatabase("playlists")

        copyForBackup(database, copy)

        assertFalse(copy.exists())
        assertFalse(database.exists())
    }

    @Test
    fun `a restore replaces the database and its log and forgets only the last scan`() = runBlocking {
        copyForBackup(database, copy)
        withDatabase { it.favorites().delete(songs) }
        val log = File(database.path + "-wal").apply { writeBytes(ByteArray(4096) { 7 }) }
        val scope = CoroutineScope(Job())
        val settings = PreferenceDataStoreFactory.create(scope = scope) { folder.newFile("b.preferences_pb").apply { delete() } }
        val sort = stringPreferencesKey("sort_tracks")
        settings.edit {
            it[sort] = "Title"
            it[longPreferencesKey("last_scan")] = 5L
            it[intPreferencesKey("scanned_library_version")] = 3
        }

        finishRestore(copy, database, settings)

        assertFalse(log.exists())
        assertFalse(copy.exists())
        assertEquals(mapOf<Preferences.Key<*>, Any>(Pair(sort, "Title")), settings.data.first().asMap())
        withDatabase { assertEquals(SONGS, it.favorites().paths().first().size) }
        scope.cancel()
    }

    @Test
    fun `a restore forgets that the Bluetooth permission was asked for`() = runBlocking {
        val scope = CoroutineScope(Job())
        val settings = PreferenceDataStoreFactory.create(scope = scope) { folder.newFile("d.preferences_pb").apply { delete() } }
        settings.edit { it[bluetoothAskedKey] = true }
        copyForBackup(database, copy)

        finishRestore(copy, database, settings)

        assertEquals(null, settings.data.first()[bluetoothAskedKey])
        scope.cancel()
    }

    @Test
    fun `a restore with no copy changes nothing`() = runBlocking {
        val scope = CoroutineScope(Job())
        val settings = PreferenceDataStoreFactory.create(scope = scope) { folder.newFile("c.preferences_pb").apply { delete() } }
        val scan = longPreferencesKey("last_scan")
        settings.edit { it[scan] = 5L }

        finishRestore(copy, database, settings)

        assertEquals(5L, settings.data.first()[scan])
        withDatabase { assertEquals(SONGS, it.favorites().paths().first().size) }
        scope.cancel()
    }
}
