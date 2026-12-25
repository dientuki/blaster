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

    @Query("SELECT path FROM playlist_song WHERE playlistId = :id ORDER BY position")
    suspend fun paths(id: Long): List<String>

    @Insert
    suspend fun create(playlist: PlaylistEntity): Long

    @Insert
    suspend fun insert(songs: List<PlaylistSongEntity>)

    @Query("DELETE FROM playlist_song WHERE playlistId = :id")
    suspend fun clear(id: Long)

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

// Spec 015, NFR-4
// Spec 008, NFR-3
@Database(
    entities = [FavoriteEntity::class, PlaylistEntity::class, PlaylistSongEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class PlaylistDatabase : RoomDatabase() {
    abstract fun favorites(): FavoriteDao

    abstract fun playlists(): PlaylistDao
}

fun openPlaylistDatabase(context: Context): PlaylistDatabase =
    Room.databaseBuilder(context, PlaylistDatabase::class.java, "playlists").build()
