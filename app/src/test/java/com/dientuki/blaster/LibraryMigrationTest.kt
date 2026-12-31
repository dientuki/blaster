// Defends against the dates added and the measured loudness lost in an upgrade, or a file's first date overwritten, with no error anywhere.
package com.dientuki.blaster

import android.app.Application
import android.content.Context
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private const val NAME = "library"
private const val FOLDER = "content://phone/Music"
private const val AWKWARD = "primary:Music/Ñandú's \"best\"/宇多田 – 光.opus"

// Spec 019, REQ-6
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class LibraryMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), LibraryDatabase::class.java)

    private val context: Context = RuntimeEnvironment.getApplication()

    private fun SupportSQLiteDatabase.insertTrack(id: Long, path: String, modified: Long, added: Long) = execSQL(
        "INSERT INTO track (id, folder, path, size, modified, compilation, found, added) VALUES (?, ?, ?, 10, ?, 0, 1, ?)",
        arrayOf<Any>(id, FOLDER, path, modified, added),
    )

    private fun SupportSQLiteDatabase.rows(sql: String): List<List<String?>> = query(sql).use {
        buildList {
            while (it.moveToNext()) add((0 until it.columnCount).map(it::getString))
        }
    }

    @Test
    fun `opening a database of version 4 keeps its dates and loudness and takes the date of each file`() {
        val old = helper.createDatabase(NAME, 4)
        old.insertTrack(3, AWKWARD, modified = 900, added = 100)
        old.insertTrack(7, "plain.opus", modified = 800, added = 200)
        old.execSQL("INSERT INTO loudness (trackId, gainDb) VALUES (3, -4.5)")
        old.execSQL("INSERT INTO album_loudness (albumId, gainDb) VALUES (1, -2.5)")
        old.close()

        val database = openLibraryDatabase(context)
        val upgraded = database.openHelper.writableDatabase

        assertEquals(
            listOf(listOf("3", "900", "100", "900"), listOf("7", "800", "200", "800")),
            upgraded.rows("SELECT id, modified, added, firstModified FROM track ORDER BY id"),
        )
        assertEquals(listOf(listOf("3", "-4.5")), upgraded.rows("SELECT trackId, gainDb FROM loudness"))
        assertEquals(listOf(listOf("1", "-2.5")), upgraded.rows("SELECT albumId, gainDb FROM album_loudness"))
        database.close()
    }

    // Spec 019, REQ-6 AC-12
    @Test
    fun `keeps the first date of a file replaced or lost and found again`() = runBlocking {
        val database = openLibraryDatabase(context)
        val dao = database.dao()
        val names = KnownNames(mutableMapOf(), mutableMapOf(), mutableMapOf())
        val row = SongRow("One", listOf("Nina"), emptyList(), null, null, null, null, false, 1_000, null, null, null)
        dao.save(ScanFile(FOLDER, AWKWARD, 10, 100), row, names, false, 5_000)

        dao.loseTrack(FOLDER, AWKWARD)
        dao.save(ScanFile(FOLDER, AWKWARD, 11, 900), row, names, false, 7_000)

        val song = dao.scannedSongs().single()
        assertEquals(Triple(900L, 5_000L, 100L), Triple(song.file.modified, song.added, song.firstModified))
        database.close()
    }
}
