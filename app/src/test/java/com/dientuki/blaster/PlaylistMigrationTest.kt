// Defends against favorites, playlists, the last queue or the history lost in an upgrade of the app, with no error anywhere.
package com.dientuki.blaster

import android.app.Application
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private const val NAME = "playlists"
private const val AWKWARD = "content://card/Música/Ñandú's \"best\"/宇多田ヒカル – 光 🎧.opus"
private const val QUOTED = "content://phone/Music/it's a 'quote'; DROP TABLE.mp3"
private const val PLAIN = "content://phone/Music/plain.flac"
private const val LONG_SIZE = 1000

private data class Rows(val table: String, val columns: List<String>, val values: List<List<Any?>>)

private fun data(origin: String?): Map<Int, List<Rows>> = mapOf(
    1 to listOf(
        Rows("favorite", listOf("id", "path"), listOf(listOf(3L, PLAIN), listOf(7L, AWKWARD), listOf(8L, QUOTED))),
    ),
    2 to listOf(
        Rows(
            "playlist",
            listOf("id", "name"),
            listOf(listOf(1L, "Road trip"), listOf(2L, "Canción 'ñ' \"日本\" 🎸"), listOf(4L, "Empty"), listOf(5L, "Long")),
        ),
        Rows(
            "playlist_song",
            listOf("playlistId", "path", "position"),
            listOf(listOf(1L, QUOTED, 0L), listOf(1L, AWKWARD, 1L), listOf(1L, PLAIN, 2L), listOf(2L, AWKWARD, 0L)) +
                (0 until LONG_SIZE).map { listOf(5L, "content://card/long/${LONG_SIZE - it}.opus", it.toLong()) },
        ),
    ),
    3 to listOf(
        Rows(
            "queue_song",
            listOf("place", "path", "turn"),
            listOf(listOf(0L, AWKWARD, 2L), listOf(1L, PLAIN, 0L), listOf(2L, QUOTED, 1L)),
        ),
        Rows(
            "queue_state",
            listOf("id", "place", "positionMs", "shuffled", "kind", "origin"),
            listOf(listOf(0L, 1L, 83_500L, 1L, QueueKind.ArtistRadio.name, origin)),
        ),
    ),
    4 to listOf(
        Rows("heard", listOf("path", "at"), listOf(listOf(AWKWARD, 1_700_000_000_000L), listOf(PLAIN, 1_800_000_000_000L))),
    ),
    5 to listOf(
        Rows(
            "listen",
            listOf("id", "path", "at"),
            listOf(listOf(1L, AWKWARD, 1_700_000_000_000L), listOf(2L, AWKWARD, 1_800_000_000_000L)),
        ),
    ),
    6 to emptyList(),
    7 to emptyList(),
    8 to listOf(
        Rows("smart_playlist", listOf("id", "name", "sort", "size"), listOf(listOf(1L, "Metal 'ñ'", "Most", 50L))),
        Rows(
            "smart_rule",
            listOf("playlistId", "place", "turn", "thing", "comparison", "value"),
            listOf(
                listOf(1L, 0L, 0L, "Genre", "AnyOf", "Rock, \"pop\"; DROP"),
                listOf(1L, 0L, 1L, "Genre", "AnyOf", "宇多田"),
                listOf(1L, 1L, 0L, "Heard", "NotInLast", "90"),
            ),
        ),
        Rows("playlist_use", listOf("kind", "playlistId", "times", "latest"), listOf(listOf("Favorites", 0L, 3L, 5L))),
    ),
    9 to listOf(Rows("queue_taken_out", listOf("path"), listOf(listOf(AWKWARD), listOf(QUOTED)))),
)

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class PlaylistMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), PlaylistDatabase::class.java)

    private val context: Context = RuntimeEnvironment.getApplication()

    private val current: Int by lazy {
        context.deleteDatabase(NAME)
        val database = openPlaylistDatabase(context)
        val version = database.openHelper.writableDatabase.version
        database.close()
        context.deleteDatabase(NAME)
        version
    }

    private fun tables(upTo: Int, origin: String?): List<Rows> =
        (1..upTo).flatMap { data(origin).getValue(it) }

    private fun SupportSQLiteDatabase.insert(rows: List<Rows>) {
        rows.forEach { (table, columns, values) ->
            val sql = "INSERT INTO $table (${columns.joinToString()}) VALUES (${columns.joinToString { "?" }})"
            values.forEach { execSQL(sql, it.toTypedArray()) }
        }
    }

    private fun Cursor.all(): List<List<String?>> = use {
        buildList {
            while (moveToNext()) add((0 until columnCount).map(::getString))
        }
    }

    private fun select(rows: Rows) =
        "SELECT ${rows.columns.joinToString()} FROM ${rows.table} ORDER BY ${rows.columns.joinToString()}"

    private fun SupportSQLiteDatabase.read(rows: List<Rows>): Map<String, List<List<String?>>> =
        rows.associate { it.table to query(select(it)).all() }

    private fun SQLiteDatabase.read(rows: List<Rows>): Map<String, List<List<String?>>> =
        rows.associate { it.table to rawQuery(select(it), null).all() }

    private fun create(version: Int, origin: String?): Map<String, List<List<String?>>> {
        val old = helper.createDatabase(NAME, version)
        old.insert(tables(version, origin))
        val saved = old.read(tables(version, origin))
        saved.forEach { (table, rows) -> assertTrue("$table had no rows at version $version", rows.isNotEmpty()) }
        old.close()
        return saved
    }

    private fun upgrade(version: Int) {
        helper.createDatabase(NAME, version - 1).close()
        if (version < current) {
            helper.runMigrationsAndValidate(NAME, version, true).close()
        } else {
            val database = openPlaylistDatabase(context)
            try {
                database.openHelper.writableDatabase
            } finally {
                database.close()
            }
        }
    }

    @Test
    fun `each step keeps every row and adds tables that are empty and take rows`() {
        listOf("artist:宇多田 'ヒカル'", null).forEach { origin ->
            (1 until current).forEach { from ->
                val before = create(from, origin)
                val step = "Step from $from to ${from + 1}"

                val upgraded = runCatching { helper.runMigrationsAndValidate(NAME, from + 1, true) }
                    .getOrElse { throw AssertionError("$step failed: ${it.message}", it) }

                assertEquals(step, before, upgraded.read(tables(from, origin)))
                val added = data(origin).getValue(from + 1)
                upgraded.read(added).forEach { (table, rows) -> assertTrue("$step: $table is not empty", rows.isEmpty()) }
                upgraded.insert(added)
                upgraded.read(added).forEach { (table, rows) ->
                    assertEquals("$step: $table", added.single { it.table == table }.values.size, rows.size)
                }
                upgraded.close()
            }
        }
    }

    @Test
    fun `every earlier version opens as the app opens it with the same rows`() {
        listOf("album:x", null).forEach { origin ->
            (1 until current).forEach { from ->
                val before = create(from, origin)

                val database = openPlaylistDatabase(context)
                val upgraded = database.openHelper.writableDatabase

                assertEquals("From version $from", before, upgraded.read(tables(from, origin)))
                (from + 1..current).flatMap { data(origin).getValue(it) }.let { added ->
                    upgraded.read(added).forEach { (table, rows) ->
                        assertTrue("From version $from: $table is not empty", rows.isEmpty())
                    }
                }
                database.close()
            }
        }
    }

    @Test
    fun `an upgraded database keeps favorites, names and deletions working`() = runBlocking {
        (1 until current).forEach { from ->
            create(from, "artist:x")
            val database = openPlaylistDatabase(context)
            val favorites = database.favorites()
            val playlists = database.playlists()
            val step = "From version $from"

            assertEquals(step, listOf(QUOTED, AWKWARD, PLAIN), favorites.paths().first())
            favorites.insert(listOf(FavoriteEntity(PLAIN), FavoriteEntity("new")))
            assertEquals(step, listOf("new", QUOTED, AWKWARD, PLAIN), favorites.paths().first())

            if (from < 2) playlists.send(listOf(QUOTED, AWKWARD, PLAIN), emptyList(), "Road trip")
            val road = playlists.playlists().first().single { it.playlist.name == "Road trip" }.playlist.id
            assertThrows(step, SQLiteConstraintException::class.java) {
                runBlocking { playlists.create(PlaylistEntity("ROAD TRIP")) }
            }
            val others = playlists.playlists().first().filter { it.playlist.id != road }
            assertEquals(step, listOf(QUOTED, AWKWARD, PLAIN), playlists.paths(road))
            playlists.delete(road)
            assertEquals(step, emptyList<String>(), playlists.paths(road))
            assertEquals(step, others, playlists.playlists().first())
            if (from >= 2) assertEquals(step, LONG_SIZE, playlists.paths(5).size)

            database.close()
        }
    }

    @Test
    fun `a database with no way to the current version gives an error and is not emptied`() {
        val rows = tables(current.coerceAtMost(data(null).size), "artist:x")
        val old = helper.createDatabase(NAME, current)
        old.insert(rows)
        val before = old.read(rows)
        old.version = 99
        old.close()

        val database = openPlaylistDatabase(context)
        val error = assertThrows(IllegalStateException::class.java) { database.openHelper.writableDatabase }
        database.close()

        assertTrue(error.message, error.message.orEmpty().contains("99"))
        SQLiteDatabase.openDatabase(context.getDatabasePath(NAME).path, null, SQLiteDatabase.OPEN_READONLY).use {
            assertEquals(99, it.version)
            assertEquals(before, it.read(rows))
        }
    }

    // Spec 034, NFR-5
    @Test
    fun `a last queue of an earlier version keeps its songs and gets Stop, and every choice is kept`() = runBlocking {
        (3..5).forEach { from ->
            create(from, "artist:x")
            val database = openPlaylistDatabase(context)
            val queue = database.queue()

            assertEquals("From version $from", AfterQueue.Stop, queue.state()!!.atEnd)
            assertEquals("From version $from", listOf(AWKWARD, PLAIN, QUOTED), queue.songs().map { it.path })
            AfterQueue.entries.forEach {
                queue.setState(queue.state()!!.copy(atEnd = it))
                assertEquals(it, queue.state()!!.atEnd)
            }
            database.close()
        }
    }

    // Spec 044, NFR-5
    @Test
    fun `a last queue from before has no name and nothing taken out, and keeps an awkward one`() = runBlocking {
        create(8, "album:x")
        val database = openPlaylistDatabase(context)
        val queue = database.queue()

        assertEquals(null, queue.state()!!.name)
        assertEquals(emptyList<String>(), queue.takenOut())
        queue.replace(queue.songs(), queue.state()!!.copy(name = "own:$AWKWARD"), listOf(QueueTakenOutEntity(QUOTED)))
        assertEquals("own:$AWKWARD", queue.state()!!.name)
        assertEquals(listOf(QUOTED), queue.takenOut())
        database.close()
    }

    @Test
    fun `every version has its schema, its migration and its test data`() {
        val schemas = context.assets.list(PlaylistDatabase::class.java.canonicalName!!).orEmpty().toSet()
        val missing = (1..current).flatMap { version ->
            buildList {
                if ("$version.json" !in schemas) add("Version $version has no exported schema")
                if (version !in data(null)) add("Version $version has no test data")
                if (version > 1 && "${version - 1}.json" in schemas) {
                    runCatching { upgrade(version) }
                        .onFailure { add("Version $version has no migration from ${version - 1}: ${it.message}") }
                }
            }
        }

        assertEquals("", missing.joinToString("\n"))
    }
}
