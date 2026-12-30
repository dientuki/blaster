package com.dientuki.blaster

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

private const val DELETE_CHUNK = 900

@Entity(tableName = "favorite", indices = [Index("path", unique = true)])
data class FavoriteEntity(val path: String, @PrimaryKey(autoGenerate = true) val id: Long = 0)

@Dao
interface FavoriteDao {
    // Spec 015, REQ-8
    @Query("SELECT path FROM favorite ORDER BY id DESC")
    fun paths(): Flow<List<String>>

    // Spec 035, NFR-1
    @Query("SELECT path FROM favorite ORDER BY id DESC")
    suspend fun read(): List<String>

    @Query("DELETE FROM favorite")
    suspend fun clear()

    // Spec 035, REQ-6
    @Transaction
    suspend fun rewrite(paths: List<String>) {
        clear()
        insert(paths.asReversed().map { FavoriteEntity(it) })
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(favorites: List<FavoriteEntity>)

    @Query("DELETE FROM favorite WHERE path IN (:paths)")
    suspend fun deleteSome(paths: List<String>)

    // Spec 015, NFR-1
    @Transaction
    suspend fun delete(paths: List<String>) {
        paths.chunked(DELETE_CHUNK).forEach { deleteSome(it) }
    }

    // Spec 046, REQ-13 NFR-2
    @Transaction
    suspend fun change(songs: List<Song>): FavoriteChange {
        val before = read()
        if (allIn(songs, before)) {
            val removed = songs.map { it.path }
            delete(removed)
            return FavoriteChange(before, emptyList(), removed)
        }
        val added = missingFrom(songs, before)
        insert(added.map { FavoriteEntity(it) })
        return FavoriteChange(before, added.asReversed(), emptyList())
    }

    // Spec 046, REQ-1 NFR-2
    @Transaction
    suspend fun addMissing(songs: List<Song>): List<String> {
        val added = missingFrom(songs, read())
        insert(added.map { FavoriteEntity(it) })
        return added.asReversed()
    }

    // Spec 046, REQ-3 NFR-2
    @Transaction
    suspend fun take(paths: List<String>): List<String> {
        val before = read()
        delete(paths)
        return before
    }

    // Spec 046, REQ-4 NFR-2
    @Transaction
    suspend fun bringBack(before: List<String>, removed: List<String>) {
        rewrite(putBack(read(), before, removed))
    }
}

class FavoriteChange(val before: List<String>, val added: List<String>, val removed: List<String>)

// Spec 008, REQ-2
@Entity(tableName = "playlist", indices = [Index("name", unique = true)])
data class PlaylistEntity(
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)

// Spec 008, REQ-5
@Entity(
    tableName = "playlist_song",
    primaryKeys = ["playlistId", "path"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class PlaylistSongEntity(val playlistId: Long, val path: String, val position: Int)

data class SavedPlaylist(
    @Embedded val playlist: PlaylistEntity,
    @Relation(parentColumn = "id", entityColumn = "playlistId") val songs: List<PlaylistSongEntity>,
)

@Dao
interface PlaylistDao {
    @Transaction
    @Query("SELECT * FROM playlist")
    fun playlists(): Flow<List<SavedPlaylist>>

    // Spec 035, NFR-1
    @Transaction
    @Query("SELECT * FROM playlist")
    suspend fun saved(): List<SavedPlaylist>

    @Query("SELECT path FROM playlist_song WHERE playlistId = :id ORDER BY position")
    suspend fun paths(id: Long): List<String>

    @Insert
    suspend fun create(playlist: PlaylistEntity): Long

    @Insert
    suspend fun insert(songs: List<PlaylistSongEntity>)

    @Query("DELETE FROM playlist_song WHERE playlistId = :id")
    suspend fun clear(id: Long)

    // Spec 008, REQ-16
    @Query("UPDATE playlist SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM playlist WHERE id = :id")
    suspend fun remove(id: Long)

    @Query("DELETE FROM playlist_use WHERE kind = 'Manual' AND playlistId = :id")
    suspend fun forget(id: Long)

    // Spec 042, REQ-27
    @Transaction
    suspend fun delete(id: Long) {
        remove(id)
        forget(id)
    }

    // Spec 008, NFR-1
    @Transaction
    suspend fun rewrite(id: Long, change: (List<String>) -> List<String>) {
        val saved = paths(id)
        val changed = change(saved)
        if (changed == saved) return
        clear(id)
        insert(changed.mapIndexed { position, path -> PlaylistSongEntity(id, path, position) })
    }

    // Spec 008, REQ-1 REQ-4 NFR-6
    @Transaction
    suspend fun send(paths: List<String>, ids: List<Long>, newName: String?) {
        val created = newName?.let { create(PlaylistEntity(it)) }
        (ids + listOfNotNull(created)).forEach { id -> rewrite(id) { withAdded(it, paths) } }
    }
}

// Spec 042, REQ-1 NFR-2
@Entity(tableName = "smart_playlist", indices = [Index("name", unique = true)])
data class SmartPlaylistEntity(
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val sort: SmartOrder,
    val size: Int,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)

@Entity(
    tableName = "smart_rule",
    primaryKeys = ["playlistId", "place", "turn"],
    foreignKeys = [
        ForeignKey(
            entity = SmartPlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class SmartRuleEntity(
    val playlistId: Long,
    val place: Int,
    val turn: Int,
    val thing: SmartThing,
    val comparison: Comparison,
    val value: String,
)

data class SavedSmartPlaylist(
    @Embedded val playlist: SmartPlaylistEntity,
    @Relation(parentColumn = "id", entityColumn = "playlistId") val rules: List<SmartRuleEntity>,
)

@Dao
interface SmartDao {
    @Transaction
    @Query("SELECT * FROM smart_playlist")
    fun playlists(): Flow<List<SavedSmartPlaylist>>

    @Transaction
    @Query("SELECT * FROM smart_playlist")
    suspend fun saved(): List<SavedSmartPlaylist>

    @Insert
    suspend fun create(playlist: SmartPlaylistEntity): Long

    @Query("UPDATE smart_playlist SET name = :name, sort = :sort, size = :size WHERE id = :id")
    suspend fun update(id: Long, name: String, sort: SmartOrder, size: Int): Int

    @Query("UPDATE smart_playlist SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Insert
    suspend fun insert(rules: List<SmartRuleEntity>)

    @Query("DELETE FROM smart_rule WHERE playlistId = :id")
    suspend fun clear(id: Long)

    @Query("DELETE FROM smart_playlist WHERE id = :id")
    suspend fun delete(id: Long)
}

// Spec 042, REQ-22 NFR-5
@Entity(tableName = "playlist_use", primaryKeys = ["kind", "playlistId"])
data class PlaylistUseEntity(val kind: PlaylistKind, val playlistId: Long, val times: Int, val latest: Long)

@Dao
interface PlaylistUseDao {
    @Query("SELECT * FROM playlist_use")
    suspend fun uses(): List<PlaylistUseEntity>

    @Query("SELECT times FROM playlist_use WHERE kind = :kind AND playlistId = :id")
    suspend fun times(kind: PlaylistKind, id: Long): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(use: PlaylistUseEntity)

    @Transaction
    suspend fun count(kind: PlaylistKind, id: Long, at: Long) {
        save(PlaylistUseEntity(kind, id, (times(kind, id) ?: 0) + 1, at))
    }

    @Query("DELETE FROM playlist_use WHERE kind = :kind AND playlistId = :id")
    suspend fun forget(kind: PlaylistKind, id: Long)
}

// Spec 018, REQ-3
@Entity(tableName = "queue_song")
data class QueueSongEntity(@PrimaryKey val place: Int, val path: String, val turn: Int)

@Entity(tableName = "queue_state")
data class QueueStateEntity(
    val place: Int,
    val positionMs: Long,
    val shuffled: Boolean,
    val kind: QueueKind,
    val origin: String?,
    @ColumnInfo(defaultValue = "Stop") val atEnd: AfterQueue = AfterQueue.Stop,
    @PrimaryKey val id: Int = 0,
    val name: String? = null,
)

// Spec 044, REQ-5
@Entity(tableName = "queue_taken_out")
data class QueueTakenOutEntity(@PrimaryKey val path: String)

@Dao
interface QueueDao {
    @Query("SELECT * FROM queue_state")
    suspend fun state(): QueueStateEntity?

    @Query("SELECT * FROM queue_song ORDER BY place")
    suspend fun songs(): List<QueueSongEntity>

    @Query("DELETE FROM queue_song")
    suspend fun clearSongs()

    @Insert
    suspend fun insert(songs: List<QueueSongEntity>)

    @Query("SELECT path FROM queue_taken_out")
    suspend fun takenOut(): List<String>

    @Query("DELETE FROM queue_taken_out")
    suspend fun clearTakenOut()

    @Insert
    suspend fun insertTakenOut(paths: List<QueueTakenOutEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setState(state: QueueStateEntity)

    @Query("UPDATE queue_state SET place = :place, positionMs = :positionMs")
    suspend fun savePosition(place: Int, positionMs: Long)

    // Spec 018, NFR-1
    @Transaction
    suspend fun replace(
        songs: List<QueueSongEntity>,
        state: QueueStateEntity,
        takenOut: List<QueueTakenOutEntity> = emptyList(),
    ) {
        clearTakenOut()
        insertTakenOut(takenOut)
        clearSongs()
        insert(songs)
        setState(state)
    }
}

// Spec 019, REQ-4
@Entity(tableName = "heard")
data class HeardEntity(@PrimaryKey val path: String, val at: Long)

@Dao
interface HistoryDao {
    @Query("SELECT path FROM heard ORDER BY at DESC")
    fun paths(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(heard: HeardEntity)
}

// Spec 016, REQ-9 REQ-14
@Entity(tableName = "listen")
data class ListenEntity(val path: String, val at: Long, @PrimaryKey(autoGenerate = true) val id: Long = 0)

data class SongListens(val path: String, val times: Int, val latest: Long)

@Dao
interface ListenDao {
    @Insert
    suspend fun insert(listen: ListenEntity)

    @Query("SELECT path, COUNT(*) AS times, MAX(at) AS latest FROM listen GROUP BY path")
    fun songs(): Flow<List<SongListens>>

    @Query("SELECT * FROM listen WHERE at >= :since")
    fun since(since: Long): Flow<List<ListenEntity>>

    // Spec 043, REQ-2 REQ-8
    @Query("SELECT path, COUNT(*) AS times, MAX(at) AS latest FROM listen WHERE at >= :from AND at < :until GROUP BY path")
    fun between(from: Long, until: Long): Flow<List<SongListens>>

    @Query("SELECT COUNT(*) FROM listen WHERE at >= :from AND at < :until")
    fun count(from: Long, until: Long): Flow<Int>

    @Query("SELECT at FROM listen")
    fun moments(): Flow<List<Long>>

    @Query("SELECT DISTINCT path FROM listen")
    suspend fun paths(): List<String>

    @Query("UPDATE listen SET path = :to WHERE path = :from")
    suspend fun move(from: String, to: String)

    // Spec 043, NFR-4 NFR-6
    @Transaction
    suspend fun moveAll(moves: Map<String, String>) {
        moves.forEach { (from, to) -> move(from, to) }
    }
}

// Spec 034, REQ-12
@Entity(tableName = "load_speed")
data class LoadSpeedEntity(val songs: Int, val millis: Long, @PrimaryKey val id: Int = 0)

@Dao
interface LoadSpeedDao {
    @Query("SELECT * FROM load_speed")
    suspend fun speed(): LoadSpeedEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(speed: LoadSpeedEntity)
}

// Spec 015, NFR-4
// Spec 008, NFR-3
// Spec 018, NFR-1
// Spec 019, NFR-4
// Spec 016, NFR-1
// Spec 042, NFR-2 NFR-5
// Spec 044, NFR-5
@Database(
    entities = [
        FavoriteEntity::class,
        PlaylistEntity::class,
        PlaylistSongEntity::class,
        QueueSongEntity::class,
        QueueStateEntity::class,
        HeardEntity::class,
        ListenEntity::class,
        LoadSpeedEntity::class,
        SmartPlaylistEntity::class,
        SmartRuleEntity::class,
        PlaylistUseEntity::class,
        QueueTakenOutEntity::class,
    ],
    version = 9,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7),
        AutoMigration(from = 7, to = 8),
        AutoMigration(from = 8, to = 9),
    ],
)
abstract class PlaylistDatabase : RoomDatabase() {
    abstract fun favorites(): FavoriteDao

    abstract fun playlists(): PlaylistDao

    abstract fun queue(): QueueDao

    abstract fun history(): HistoryDao

    abstract fun listens(): ListenDao

    abstract fun loadSpeed(): LoadSpeedDao

    abstract fun smart(): SmartDao

    abstract fun uses(): PlaylistUseDao
}

fun openPlaylistDatabase(context: Context): PlaylistDatabase =
    Room.databaseBuilder(context, PlaylistDatabase::class.java, "playlists").build()
