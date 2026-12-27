package com.dientuki.blaster

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.createBitmap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val COVER_PIXELS = 300f
private const val LONGEST_SIDE = 800f
private const val SMALL = 64
private const val MARGIN = 15
private const val INNER = SMALL - MARGIN * 2
private const val BLUR_RADIUS = 5
private const val BLUR_PASSES = 3
private const val CORNER_DP = 24f
private const val ROW_SATURATION = 1.8f
private const val ROW_DIM = 0x4D0B0E13
private const val ROW_FADE_FROM = 0.62f
private const val LARGE_FADE = 0.12f

// Spec 002, REQ-24 NFR-3 NFR-4
fun widgetPicture(cover: Bitmap, layout: WidgetLayout): Bitmap {
    val scale = min(COVER_PIXELS / layout.coverSide, LONGEST_SIDE / max(layout.width, layout.height))
    val across = (layout.width * scale).roundToInt().coerceAtLeast(1)
    val down = (layout.height * scale).roundToInt().coerceAtLeast(1)
    val place = RectF(
        layout.coverLeft * scale,
        layout.coverTop * scale,
        (layout.coverLeft + layout.coverSide) * scale,
        (layout.coverTop + layout.coverSide) * scale,
    )
    val composed = createBitmap(across, down)
    val canvas = Canvas(composed)
    drawAmbilight(canvas, cover, layout, across, down)
    drawCover(canvas, cover, layout, place)
    return rounded(composed, CORNER_DP * scale)
}

private fun drawAmbilight(canvas: Canvas, cover: Bitmap, layout: WidgetLayout, across: Int, down: Int) {
    val inner = if (layout.shape == WidgetShape.Large) {
        RectF(MARGIN.toFloat(), MARGIN.toFloat(), (MARGIN + INNER).toFloat(), (MARGIN + INNER).toFloat())
    } else {
        RectF(
            MARGIN + INNER * layout.coverLeft / layout.width,
            MARGIN + INNER * layout.coverTop / layout.height,
            MARGIN + INNER * (layout.coverLeft + layout.coverSide) / layout.width,
            MARGIN + INNER * (layout.coverTop + layout.coverSide) / layout.height,
        )
    }
    val small = createBitmap(SMALL, SMALL)
    val stretched = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        shader = BitmapShader(cover, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(
                Matrix().apply {
                    setScale(inner.width() / cover.width, inner.height() / cover.height)
                    postTranslate(inner.left, inner.top)
                },
            )
        }
    }
    Canvas(small).drawRect(0f, 0f, SMALL.toFloat(), SMALL.toFloat(), stretched)
    val pixels = IntArray(SMALL * SMALL)
    small.getPixels(pixels, 0, SMALL, 0, 0, SMALL, SMALL)
    small.setPixels(blurred(pixels, SMALL, BLUR_RADIUS, BLUR_PASSES), 0, SMALL, 0, 0, SMALL, SMALL)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    if (layout.oneRow) {
        paint.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(ROW_SATURATION) })
    }
    val from = Rect(MARGIN, MARGIN, MARGIN + INNER, MARGIN + INNER)
    canvas.drawBitmap(small, from, Rect(0, 0, across, down), paint)
    if (layout.oneRow) canvas.drawColor(ROW_DIM)
}

private fun drawCover(canvas: Canvas, cover: Bitmap, layout: WidgetLayout, place: RectF) {
    val layer = canvas.saveLayer(place, null)
    canvas.drawBitmap(cover, null, place, Paint(Paint.FILTER_BITMAP_FLAG))
    if (layout.oneRow) {
        fade(canvas, place, place.left, place.right, horizontal = true, ROW_FADE_FROM, fadeStart = false)
    } else if (layout.shape == WidgetShape.Large) {
        fade(canvas, place, place.left, place.right, horizontal = true, 1 - LARGE_FADE, fadeStart = true)
        fade(canvas, place, place.top, place.bottom, horizontal = false, 1 - LARGE_FADE, fadeStart = true)
    }
    canvas.restoreToCount(layer)
}

private fun fade(
    canvas: Canvas,
    place: RectF,
    from: Float,
    to: Float,
    horizontal: Boolean,
    opaqueUntil: Float,
    fadeStart: Boolean,
) {
    val colors = if (fadeStart) {
        intArrayOf(Color.TRANSPARENT, Color.BLACK, Color.BLACK, Color.TRANSPARENT)
    } else {
        intArrayOf(Color.BLACK, Color.BLACK, Color.BLACK, Color.TRANSPARENT)
    }
    val stops = floatArrayOf(0f, if (fadeStart) 1 - opaqueUntil else 0f, opaqueUntil, 1f)
    val paint = Paint().apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        shader = if (horizontal) {
            LinearGradient(from, 0f, to, 0f, colors, stops, Shader.TileMode.CLAMP)
        } else {
            LinearGradient(0f, from, 0f, to, colors, stops, Shader.TileMode.CLAMP)
        }
    }
    canvas.drawRect(place, paint)
}

private fun rounded(picture: Bitmap, radius: Float): Bitmap {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    }
    val result = createBitmap(picture.width, picture.height)
    Canvas(result).drawRoundRect(0f, 0f, picture.width.toFloat(), picture.height.toFloat(), radius, radius, paint)
    return result
}
