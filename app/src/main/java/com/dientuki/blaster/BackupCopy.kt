package com.dientuki.blaster

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.app.backup.FullBackupDataOutput
import android.database.sqlite.SQLiteDatabase
import android.os.ParcelFileDescriptor
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import java.io.File
import java.io.IOException
import kotlinx.coroutines.runBlocking

private val KEPT = setOf(
    "favorite",
    "playlist",
    "playlist_song",
    "smart_playlist",
    "smart_rule",
    "room_master_table",
    "android_metadata",
)
private val BESIDE = listOf("-wal", "-shm", "-journal")

private const val DATABASE = "playlists"
private const val COPY = "backup/playlists"

// Spec 031, REQ-4 NFR-1 NFR-2
// Spec 042, REQ-14 NFR-6
internal fun copyForBackup(database: File, copy: File) {
    copy.delete()
    if (!database.exists()) return
    val unfinished = File(copy.path + ".tmp")
    unfinished.parentFile?.mkdirs()
    unfinished.delete()
    try {
        open(database, SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.ENABLE_WRITE_AHEAD_LOGGING).use {
            it.execSQL("VACUUM INTO ?", arrayOf(unfinished.path))
        }
        open(unfinished, SQLiteDatabase.OPEN_READWRITE).use { it.keepOnly(KEPT) }
        if (!unfinished.renameTo(copy)) throw IOException("The copy for the backup could not be named")
    } finally {
        unfinished.delete()
        BESIDE.forEach { File(unfinished.path + it).delete() }
    }
}

private fun open(file: File, flags: Int): SQLiteDatabase =
    SQLiteDatabase.openDatabase(file.path, null, flags) {}

private fun SQLiteDatabase.keepOnly(kept: Set<String>) {
    val tables = rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null).use { rows ->
        buildList { while (rows.moveToNext()) add(rows.getString(0)) }
    }
    tables.filter { it !in kept && !it.startsWith("sqlite_") }.forEach { execSQL("DELETE FROM `$it`") }
    if ("sqlite_sequence" in tables) {
        val names = kept.joinToString { "'$it'" }
        execSQL("DELETE FROM sqlite_sequence WHERE name NOT IN ($names)")
    }
    execSQL("VACUUM")
}

// Spec 031, REQ-5
internal suspend fun finishRestore(copy: File, database: File, settings: DataStore<Preferences>) {
    if (!copy.exists()) return
    database.parentFile?.mkdirs()
    BESIDE.forEach { File(database.path + it).delete() }
    if (!copy.renameTo(database)) throw IOException("The restored copy could not be put in place")
    settings.edit {
        it.remove(lastScanKey)
        it.remove(scannedVersionKey)
        // Spec 045, REQ-10
        it.remove(bluetoothAskedKey)
    }
}

// Spec 031, REQ-4 REQ-5 NFR-3
class BackupCopy : BackupAgent() {
    private val database: File get() = getDatabasePath(DATABASE)
    private val copy: File get() = File(filesDir, COPY)

    override fun onFullBackup(data: FullBackupDataOutput) {
        try {
            copyForBackup(database, copy)
            super.onFullBackup(data)
        } finally {
            copy.delete()
        }
    }

    override fun onRestoreFinished() {
        runBlocking { finishRestore(copy, database, settings) }
    }

    override fun onBackup(oldState: ParcelFileDescriptor?, data: BackupDataOutput?, newState: ParcelFileDescriptor?) = Unit

    override fun onRestore(data: BackupDataInput?, appVersionCode: Int, newState: ParcelFileDescriptor?) = Unit
}
