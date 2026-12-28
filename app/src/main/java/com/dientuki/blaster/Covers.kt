package com.dientuki.blaster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import androidx.annotation.DrawableRes
import androidx.core.graphics.createBitmap
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.size.Scale
import coil3.toBitmap
import java.io.File
import java.io.IOException

// Spec 007, REQ-14 REQ-15 REQ-17 NFR-10
class CoverFiles(private val directory: File) {
    fun file(hash: String) = File(directory, hash)

    fun save(hash: String, bytes: ByteArray) {
        val target = file(hash)
        if (target.exists()) return
        directory.mkdirs()
        val partial = File(directory, "$hash.partial")
        try {
            partial.writeBytes(bytes)
            if (!partial.renameTo(target)) throw IOException("Could not keep the cover $hash")
        } finally {
            partial.delete()
        }
    }

    fun deleteUnused(used: Set<String>): Int =
        directory.listFiles().orEmpty().count { it.name !in used && it.delete() }
}

// Spec 002, NFR-3
fun drawableBitmap(context: Context, @DrawableRes drawable: Int, pixels: Int): Bitmap {
    val bitmap = createBitmap(pixels, pixels)
    context.getDrawable(drawable)?.run {
        setBounds(0, 0, pixels, pixels)
        draw(Canvas(bitmap))
    }
    return bitmap
}

// Spec 007, NFR-9
suspend fun coverBitmap(context: Context, cover: File?, pixels: Int): Bitmap =
    cover?.let { readCover(context, it, pixels) } ?: drawableBitmap(context, R.drawable.cover_missing, pixels)

// Spec 036, NFR-3 NFR-5
suspend fun readCover(context: Context, cover: File, pixels: Int): Bitmap? {
    val request = ImageRequest.Builder(context)
        .data(cover)
        .size(pixels)
        .scale(Scale.FILL)
        .precision(Precision.INEXACT)
        .allowHardware(false)
        .build()
    val picture = (context.imageLoader.execute(request) as? SuccessResult)?.image?.toBitmap() ?: return null
    val side = minOf(picture.width, picture.height)
    val left = (picture.width - side) / 2
    val top = (picture.height - side) / 2
    val square = createBitmap(pixels, pixels)
    Canvas(square).drawBitmap(picture, Rect(left, top, left + side, top + side), Rect(0, 0, pixels, pixels), null)
    return square
}
