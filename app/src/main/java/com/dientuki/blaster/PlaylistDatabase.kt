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
}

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
    suspend fun delete(id: Long)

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
)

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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setState(state: QueueStateEntity)

    @Query("UPDATE queue_state SET place = :place, positionMs = :positionMs")
    suspend fun savePosition(place: Int, positionMs: Long)

    // Spec 018, NFR-1
    @Transaction
    suspend fun replace(songs: List<QueueSongEntity>, state: QueueStateEntity) {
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
    ],
    version = 7,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7),
    ],
)
abstract class PlaylistDatabase : RoomDatabase() {
    abstract fun favorites(): FavoriteDao

    abstract fun playlists(): PlaylistDao

    abstract fun queue(): QueueDao

    abstract fun history(): HistoryDao

    abstract fun listens(): ListenDao

    abstract fun loadSpeed(): LoadSpeedDao
}

fun openPlaylistDatabase(context: Context): PlaylistDatabase =
    Room.databaseBuilder(context, PlaylistDatabase::class.java, "playlists").build()
