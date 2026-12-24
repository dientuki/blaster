package com.dientuki.blaster

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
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

// Spec 015, NFR-4
@Database(entities = [FavoriteEntity::class], version = 1)
abstract class PlaylistDatabase : RoomDatabase() {
    abstract fun favorites(): FavoriteDao
}

fun openPlaylistDatabase(context: Context): PlaylistDatabase =
    Room.databaseBuilder(context, PlaylistDatabase::class.java, "playlists").build()
