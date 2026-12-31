package com.dientuki.blaster

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

private const val TWO_ROWS = 110f
private const val THREE_COLUMNS = 180f
private const val FOUR_COLUMNS = 250f
private const val ROW_TEXT_HEIGHT = 84f
private const val TAP_HEIGHT = 48f
private const val TITLE_HEIGHT = 20f
private const val ARTIST_HEIGHT = 16f
private const val CORNER = 24f
private const val SCROLL_DP_PER_SECOND = 30f
private const val EMPTY_ICON_ROW = 72f
private const val EMPTY_ICON_LARGE = 96f

enum class Scroll(val seconds: Int) { Short(8), Medium(16), Long(30) }

enum class WidgetShape { RowWithText, RowWithCover, RowOfButtons, TwoColumns, Large }

enum class Plate { Left, Round, Square }

// Spec 002, REQ-24
enum class OutputPlace { TitleLine, Corner, Cover, Nowhere }

data class WidgetLayout(
    val shape: WidgetShape,
    val width: Float,
    val height: Float,
    val coverSide: Float,
    val coverLeft: Float,
    val coverTop: Float,
    val button: Float,
    val tapHeight: Float,
    val buttonGap: Float,
    val textSize: Float,
    val textWidth: Float,
    val textHeight: Float,
) {
    val oneRow: Boolean get() = shape <= WidgetShape.RowOfButtons
    val hasText: Boolean get() = textHeight > 0f
    val buttonsWidth: Float get() = button * 3 + buttonGap * 2

    // Spec 002, REQ-24
    val plate: Plate
        get() {
            val across = CORNER - coverLeft
            val down = CORNER - coverTop
            return when {
                oneRow -> Plate.Left
                across > 0 && down > 0 && hypot(across, down) > CORNER -> Plate.Round
                else -> Plate.Square
            }
        }

    private val iconRoomTop: Float get() = if (oneRow) 0f else coverTop
    private val iconRoomBottom: Float
        get() = if (oneRow) height else min(coverTop + coverSide, height - BOTTOM - tapHeight)
    val iconSide: Float
        get() = min(if (oneRow) EMPTY_ICON_ROW else EMPTY_ICON_LARGE, min(coverSide, iconRoomBottom - iconRoomTop))
    val iconLeft: Float get() = if (oneRow) (coverSide - iconSide) / 2 else (width - iconSide) / 2
    val iconTop: Float get() = (iconRoomTop + iconRoomBottom - iconSide) / 2

    val outputPlace: OutputPlace
        get() = when {
            !oneRow -> OutputPlace.Corner
            hasText -> OutputPlace.TitleLine
            coverSide > 0f -> OutputPlace.Cover
            else -> OutputPlace.Nowhere
        }
    private val coverInset: Float get() = min(OUTPUT_INSET, (coverSide - OUTPUT_DISC) / 2)
    val outputLeft: Float get() = if (outputPlace == OutputPlace.Cover) coverInset else width - OUTPUT_INSET - OUTPUT_DISC
    val outputTop: Float
        get() = if (outputPlace == OutputPlace.Cover) {
            coverInset
        } else {
            (height - BOTTOM - tapHeight - OUTPUT_DISC).coerceIn(0f, OUTPUT_INSET)
        }

    val titleRoom: Float
        get() = when (outputPlace) {
            OutputPlace.TitleLine -> OUTPUT_ICON + OUTPUT_GAP
            OutputPlace.Corner -> {
                val textTop = height - BOTTOM - tapHeight - TEXT_GAP - textHeight
                if (textTop < outputTop + OUTPUT_DISC) OUTPUT_INSET + OUTPUT_DISC + TEXT_GAP - SIDE else 0f
            }
            else -> 0f
        }

    companion object {
        const val BOTTOM = 8f
        const val TEXT_GAP = 4f
        const val ROW_START = 4f
        const val ROW_END = 8f
        const val SIDE = 10f
        const val OUTPUT_ICON = 18f
        const val OUTPUT_GAP = 6f
        const val OUTPUT_DISC = 28f
        const val OUTPUT_INSET = 10f
    }
}

// Spec 011, REQ-3
fun widgetLayout(width: Float, height: Float): WidgetLayout {
    val shape = when {
        height >= TWO_ROWS -> if (width < THREE_COLUMNS) WidgetShape.TwoColumns else WidgetShape.Large
        width >= FOUR_COLUMNS -> WidgetShape.RowWithText
        width >= THREE_COLUMNS -> WidgetShape.RowWithCover
        height >= ROW_TEXT_HEIGHT -> WidgetShape.TwoColumns
        else -> WidgetShape.RowOfButtons
    }
    val oneRow = shape <= WidgetShape.RowOfButtons
    val cover = when (shape) {
        WidgetShape.RowWithText, WidgetShape.RowWithCover -> height
        WidgetShape.RowOfButtons -> 0f
        WidgetShape.TwoColumns -> min(width, height)
        WidgetShape.Large -> min(width, height) * 0.95f
    }
    val gap = when (shape) {
        WidgetShape.RowWithCover -> 0f
        WidgetShape.Large -> if (width >= FOUR_COLUMNS) 20f else 8f
        else -> 6f
    }
    val largest = when (shape) {
        WidgetShape.RowWithText -> 40f
        WidgetShape.TwoColumns -> 44f
        else -> 48f
    }
    val beside = width - cover - WidgetLayout.ROW_START - WidgetLayout.ROW_END
    val room = when (shape) {
        WidgetShape.RowWithText -> beside
        WidgetShape.RowWithCover -> width - cover
        else -> width - WidgetLayout.ROW_END
    }
    val button = min(largest, (room - gap * 2) / 3)
    val textSize = when (shape) {
        WidgetShape.TwoColumns -> 14f
        else -> 15f
    }
    val textWidth = if (oneRow) beside else width - WidgetLayout.SIDE * 2
    val textHeight = when {
        shape == WidgetShape.RowWithText && height >= ROW_TEXT_HEIGHT -> TITLE_HEIGHT + ARTIST_HEIGHT
        oneRow -> 0f
        else -> TITLE_HEIGHT
    }
    return WidgetLayout(
        shape = shape,
        width = width,
        height = height,
        coverSide = cover,
        coverLeft = if (oneRow) 0f else (width - cover) / 2,
        coverTop = if (oneRow) 0f else (height - cover) / 2,
        button = button,
        tapHeight = min(TAP_HEIGHT, height - if (oneRow) textHeight else 0f),
        buttonGap = gap,
        textSize = textSize,
        textWidth = textWidth,
        textHeight = textHeight,
    )
}

// Spec 011, REQ-3
fun scrollOf(loopDp: Float): Scroll = Scroll.entries.minBy { abs(it.seconds * SCROLL_DP_PER_SECOND - loopDp) }
