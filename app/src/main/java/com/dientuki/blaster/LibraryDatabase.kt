package com.dientuki.blaster

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

const val LIBRARY_VERSION = 5

@Entity(tableName = "track", indices = [Index("folder", "path", unique = true)])
data class TrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @Embedded val file: ScanFile,
    val title: String?,
    val track: Int?,
    val disc: Int?,
    val year: Int?,
    val compilation: Boolean,
    val durationMs: Long?,
    val trackGainDb: Double?,
    val albumGainDb: Double?,
    val albumId: Long?,
    val coverHash: String?,
    val found: Boolean,
    // Spec 019, REQ-6
    val added: Long,
    // Spec 019, REQ-6
    val firstModified: Long,
)

@Entity(tableName = "album")
data class AlbumEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String)

@Entity(tableName = "artist", indices = [Index("name", unique = true)])
data class ArtistEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String)

@Entity(tableName = "genre", indices = [Index("name", unique = true)])
data class GenreEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String)

@Entity(tableName = "track_artist", primaryKeys = ["trackId", "position"])
data class TrackArtistEntity(val trackId: Long, val position: Int, val artistId: Long)

@Entity(tableName = "track_genre", primaryKeys = ["trackId", "position"])
data class TrackGenreEntity(val trackId: Long, val position: Int, val genreId: Long)

@Entity(tableName = "album_artist", primaryKeys = ["albumId", "position"])
data class AlbumArtistEntity(val albumId: Long, val position: Int, val artistId: Long)

@Entity(tableName = "unreadable_file", primaryKeys = ["folder", "path"])
data class UnreadableEntity(@Embedded val file: ScanFile)

// Spec 004, REQ-5 REQ-9 NFR-5
@Entity(tableName = "loudness")
class LoudnessEntity(@PrimaryKey val trackId: Long, val gainDb: Double?, val blocks: ByteArray?)

@Entity(tableName = "album_loudness")
data class AlbumLoudnessEntity(@PrimaryKey val albumId: Long, val gainDb: Double)

data class SongLoudness(val trackId: Long, val gainDb: Double?)

data class PendingSong(val id: Long, @Embedded val file: ScanFile, val albumId: Long?)

data class AlbumSong(val gainedByFile: Boolean, val gainDb: Double?, val blocks: ByteArray?)

data class AlbumArtistName(val albumId: Long, val title: String, val artist: String?)

data class SavedTrack(val id: Long, val added: Long, val firstModified: Long)

data class TrackName(val trackId: Long, val name: String)

data class FolderCount(val folder: String, val files: Int)

data class LibraryTotals(val songs: Int, val albums: Int, val artists: Int, val genres: Int)

class KnownNames(
    val artists: MutableMap<String, Long>,
    val genres: MutableMap<String, Long>,
    val albums: MutableMap<AlbumKey, Long>,
)

@Dao
interface LibraryDao {
    @Query("SELECT id, folder, path, size, modified, found FROM track")
    suspend fun tracks(): List<KnownTrack>

    @Query("SELECT folder, path, size, modified FROM unreadable_file ORDER BY folder, path")
    suspend fun unreadable(): List<ScanFile>

    // Spec 006, REQ-12
    @Query("SELECT folder, COUNT(*) AS files FROM track WHERE found GROUP BY folder")
    fun songCounts(): Flow<List<FolderCount>>

    @Query("SELECT folder, path, size, modified FROM unreadable_file ORDER BY folder, path")
    fun unreadableFiles(): Flow<List<ScanFile>>

    @Query("SELECT folder, COUNT(*) AS files FROM unreadable_file GROUP BY folder")
    fun unreadableCounts(): Flow<List<FolderCount>>

    @Query(
        """
        SELECT
            (SELECT COUNT(*) FROM track WHERE found AND folder IN (:folders)) AS songs,
            (SELECT COUNT(DISTINCT albumId) FROM track WHERE found AND folder IN (:folders)) AS albums,
            (SELECT COUNT(DISTINCT artistId) FROM track_artist JOIN track ON track.id = trackId
                WHERE found AND folder IN (:folders)) AS artists,
            (SELECT COUNT(DISTINCT genreId) FROM track_genre JOIN track ON track.id = trackId
                WHERE found AND folder IN (:folders)) AS genres
        """,
    )
    suspend fun totals(folders: List<String>): LibraryTotals

    @Query("SELECT DISTINCT coverHash FROM track WHERE coverHash IS NOT NULL")
    suspend fun coverHashes(): List<String>

    @Query("UPDATE track SET found = :found WHERE id IN (:ids)")
    suspend fun setFound(ids: List<Long>, found: Boolean)

    @Query("DELETE FROM unreadable_file WHERE folder = :folder AND path = :path")
    suspend fun forgetUnreadable(folder: String, path: String)

    @Query("SELECT * FROM artist")
    suspend fun artists(): List<ArtistEntity>

    @Query("SELECT * FROM genre")
    suspend fun genres(): List<GenreEntity>

    @Query(
        """
        SELECT album.id AS albumId, album.title AS title, artist.name AS artist
        FROM album
        LEFT JOIN album_artist ON album_artist.albumId = album.id
        LEFT JOIN artist ON artist.id = album_artist.artistId
        ORDER BY album.id, album_artist.position
        """,
    )
    suspend fun albumArtistNames(): List<AlbumArtistName>

    @Query("SELECT * FROM track")
    suspend fun allTracks(): List<TrackEntity>

    @Query(
        """
        SELECT trackId, artist.name AS name
        FROM track_artist JOIN artist ON artist.id = artistId
        ORDER BY trackId, position
        """,
    )
    suspend fun trackArtistNames(): List<TrackName>

    @Query(
        """
        SELECT trackId, genre.name AS name
        FROM track_genre JOIN genre ON genre.id = genreId
        ORDER BY trackId, position
        """,
    )
    suspend fun trackGenreNames(): List<TrackName>

    // Spec 007, REQ-1
    @Transaction
    suspend fun scannedSongs(): List<ScannedSong> {
        val albums = albumKeys()
        val artists = trackArtistNames().groupBy({ it.trackId }, { it.name })
        val genres = trackGenreNames().groupBy({ it.trackId }, { it.name })
        return allTracks().map { track ->
            val row = SongRow(
                title = track.title,
                artists = artists[track.id].orEmpty(),
                genres = genres[track.id].orEmpty(),
                album = track.albumId?.let(albums::get),
                track = track.track,
                disc = track.disc,
                year = track.year,
                compilation = track.compilation,
                durationMs = track.durationMs,
                trackGainDb = track.trackGainDb,
                albumGainDb = track.albumGainDb,
                coverHash = track.coverHash,
            )
            ScannedSong(track.id, row, track.file, track.albumId, track.found, track.added, track.firstModified)
        }
    }

    // Spec 006, REQ-7
    suspend fun albumKeys(): Map<Long, AlbumKey> =
        albumArtistNames()
            .groupBy { it.albumId }
            .mapValues { (_, rows) -> AlbumKey(rows.first().title, rows.mapNotNull { it.artist }) }

    @Query("SELECT id, added, firstModified FROM track WHERE folder = :folder AND path = :path")
    suspend fun savedTrack(folder: String, path: String): SavedTrack?

    @Query("UPDATE track SET found = 0 WHERE folder = :folder AND path = :path")
    suspend fun loseTrack(folder: String, path: String)

    @Upsert
    suspend fun upsert(track: TrackEntity): Long

    @Insert
    suspend fun insert(album: AlbumEntity): Long

    @Insert
    suspend fun insert(artist: ArtistEntity): Long

    @Insert
    suspend fun insert(genre: GenreEntity): Long

    @Insert
    suspend fun insertTrackArtists(links: List<TrackArtistEntity>)

    @Insert
    suspend fun insertTrackGenres(links: List<TrackGenreEntity>)

    @Insert
    suspend fun insertAlbumArtists(links: List<AlbumArtistEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(file: UnreadableEntity)

    @Query("DELETE FROM track_artist WHERE trackId = :trackId")
    suspend fun deleteTrackArtists(trackId: Long)

    @Query("DELETE FROM track_genre WHERE trackId = :trackId")
    suspend fun deleteTrackGenres(trackId: Long)

    // Spec 006, REQ-5 REQ-8 NFR-4
    @Transaction
    suspend fun save(file: ScanFile, song: SongRow, names: KnownNames, firstScan: Boolean, scanTime: Long) {
        val artistIds = song.artists.map { artistId(it, names) }
        val genreIds = song.genres.map { name -> names.genres[name] ?: insert(GenreEntity(name = name)).also { names.genres[name] = it } }
        val albumId = song.album?.let { albumId(it, names) }
        val existing = savedTrack(file.folder, file.path)
        // Spec 004, REQ-6
        existing?.let {
            forgetAlbumLoudnessOf(it.id)
            forgetLoudness(it.id)
        }
        albumId?.let { forgetAlbumLoudness(it) }
        val inserted = upsert(
            TrackEntity(
                id = existing?.id ?: 0,
                file = file,
                title = song.title,
                track = song.track,
                disc = song.disc,
                year = song.year,
                compilation = song.compilation,
                durationMs = song.durationMs,
                trackGainDb = song.trackGainDb,
                albumGainDb = song.albumGainDb,
                albumId = albumId,
                coverHash = song.coverHash,
                found = true,
                added = dateAdded(existing?.added, file, firstScan, scanTime),
                firstModified = existing?.firstModified ?: file.modified,
            ),
        )
        val id = existing?.id ?: inserted
        deleteTrackArtists(id)
        deleteTrackGenres(id)
        insertTrackArtists(artistIds.mapIndexed { position, artistId -> TrackArtistEntity(id, position, artistId) })
        insertTrackGenres(genreIds.mapIndexed { position, genreId -> TrackGenreEntity(id, position, genreId) })
        forgetUnreadable(file.folder, file.path)
    }

    @Query("DELETE FROM loudness WHERE trackId = :trackId")
    suspend fun forgetLoudness(trackId: Long)

    @Query("DELETE FROM album_loudness WHERE albumId = :albumId")
    suspend fun forgetAlbumLoudness(albumId: Long)

    @Query("DELETE FROM album_loudness WHERE albumId = (SELECT albumId FROM track WHERE id = :trackId)")
    suspend fun forgetAlbumLoudnessOf(trackId: Long)

    // Spec 006, REQ-9
    @Transaction
    suspend fun saveUnreadable(file: ScanFile) {
        loseTrack(file.folder, file.path)
        insert(UnreadableEntity(file))
    }

    private suspend fun artistId(name: String, names: KnownNames): Long =
        names.artists[name] ?: insert(ArtistEntity(name = name)).also { names.artists[name] = it }

    // Spec 006, REQ-7
    private suspend fun albumId(key: AlbumKey, names: KnownNames): Long =
        names.albums[key] ?: insert(AlbumEntity(title = key.title)).also { id ->
            insertAlbumArtists(key.artists.mapIndexed { position, name -> AlbumArtistEntity(id, position, artistId(name, names)) })
            names.albums[key] = id
        }
}

@Dao
interface LoudnessDao {
    @Query("SELECT trackId, gainDb FROM loudness")
    fun songs(): Flow<List<SongLoudness>>

    @Query("SELECT * FROM album_loudness")
    fun albums(): Flow<List<AlbumLoudnessEntity>>

    // Spec 004, REQ-1 NFR-6
    @Query(
        """
        SELECT id, folder, path, size, modified, albumId FROM track
        WHERE found AND folder IN (:folders) AND trackGainDb IS NULL AND id NOT IN (SELECT trackId FROM loudness)
        ORDER BY albumId, folder, path
        """,
    )
    suspend fun pending(folders: List<String>): List<PendingSong>

    @Query("SELECT id, folder, path, size, modified, albumId FROM track WHERE id = :trackId")
    suspend fun song(trackId: Long): PendingSong?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(loudness: LoudnessEntity)

    // Spec 004, REQ-6
    @Transaction
    suspend fun store(file: ScanFile, loudness: LoudnessEntity): PendingSong? {
        val current = song(loudness.trackId) ?: return null
        if (current.file.size != file.size || current.file.modified != file.modified) return null
        put(loudness)
        return current
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(loudness: AlbumLoudnessEntity)

    @Query(
        """
        SELECT DISTINCT albumId FROM track
        WHERE albumId IS NOT NULL AND folder IN (:folders) AND albumId NOT IN (SELECT albumId FROM album_loudness)
        """,
    )
    suspend fun albumsWithoutGain(folders: List<String>): List<Long>

    @Query(
        """
        SELECT (trackGainDb IS NOT NULL OR albumGainDb IS NOT NULL) AS gainedByFile, gainDb, blocks
        FROM track LEFT JOIN loudness ON loudness.trackId = track.id
        WHERE albumId = :albumId AND folder IN (:folders)
        """,
    )
    suspend fun albumSongs(albumId: Long, folders: List<String>): List<AlbumSong>

    // Spec 004, REQ-9
    @Transaction
    suspend fun measureAlbum(albumId: Long, folders: List<String>): Double? {
        val songs = albumSongs(albumId, folders)
        if (songs.isEmpty() || songs.any { it.gainedByFile || it.gainDb == null || it.blocks == null }) return null
        val loudness = songs.map { BlockHistogram.of(it.blocks!!) }.reduce(BlockHistogram::plus).loudness() ?: return null
        return gainFor(loudness).also { put(AlbumLoudnessEntity(albumId, it)) }
    }
}

@Database(
    entities = [
        TrackEntity::class,
        AlbumEntity::class,
        ArtistEntity::class,
        GenreEntity::class,
        TrackArtistEntity::class,
        TrackGenreEntity::class,
        AlbumArtistEntity::class,
        UnreadableEntity::class,
        LoudnessEntity::class,
        AlbumLoudnessEntity::class,
    ],
    version = LIBRARY_VERSION,
)
abstract class LibraryDatabase : RoomDatabase() {
    abstract fun dao(): LibraryDao

    abstract fun loudness(): LoudnessDao
}

// Spec 019, REQ-6
private val keepDatesAndLoudness = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE track ADD COLUMN firstModified INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE track SET firstModified = modified")
    }
}

fun openLibraryDatabase(context: Context): LibraryDatabase =
    Room.databaseBuilder(context, LibraryDatabase::class.java, "library")
        .addMigrations(keepDatesAndLoudness)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
