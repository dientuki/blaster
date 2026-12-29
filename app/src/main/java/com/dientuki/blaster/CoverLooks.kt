package com.dientuki.blaster

import android.graphics.BitmapFactory
import android.util.Log
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val TAG = "BlasterPlayback"
private const val DECODED = PRINT_SIDE * 16

// Spec 036, REQ-2 NFR-4 NFR-5
class CoverLooks(private val directory: File, private val covers: CoverFiles) {
    private val mutex = Mutex()
    private val prints = mutableMapOf<String, ByteArray>()
    private var looks = emptyMap<String, String>()

    suspend fun of(hashes: Set<String>): Map<String, String> = withContext(Dispatchers.IO) {
        mutex.withLock {
            var changed = prints.keys.retainAll(hashes)
            for (hash in hashes) {
                if (hash in prints) continue
                prints[hash] = kept(hash) ?: made(hash) ?: continue
                changed = true
            }
            if (changed) looks = lookAlikes(prints)
            looks
        }
    }

    fun deleteUnused(used: Set<String>) {
        directory.listFiles().orEmpty().filterNot { it.name in used }.forEach { it.delete() }
    }

    private fun kept(hash: String): ByteArray? =
        File(directory, hash).takeIf { it.length() == PRINT_SIDE * PRINT_SIDE * 3L }?.readBytes()

    private fun made(hash: String): ByteArray? {
        val path = covers.file(hash).path
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        options.inSampleSize = maxOf(minOf(options.outWidth, options.outHeight) / DECODED, 1)
        options.inJustDecodeBounds = false
        val picture = BitmapFactory.decodeFile(path, options) ?: return null
        val pixels = IntArray(picture.width * picture.height)
        picture.getPixels(pixels, 0, picture.width, 0, 0, picture.width, picture.height)
        val print = printOf(pixels, picture.width, picture.height)
        try {
            directory.mkdirs()
            File(directory, hash).writeBytes(print)
        } catch (error: IOException) {
            Log.w(TAG, "Could not keep the look of the cover $hash", error)
        }
        return print
    }
}
