package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The widget is wrong only at a size nobody looked at: a button pushed off the edge, a cover larger than the widget,
 * text over the buttons, or a plate whose corners stick out of the round corner. Nothing fails or logs when it happens.
 */
class WidgetLayoutTest {
    private val sizes = (110..400 step 10).flatMap { width -> (40..400 step 10).map { width.toFloat() to it.toFloat() } }

    @Test
    fun sizesOfTheLauncherGetTheirLayout() {
        assertEquals(WidgetShape.TwoColumns, widgetLayout(123f, 224f).shape)
        assertEquals(WidgetShape.RowWithText, widgetLayout(262f, 104f).shape)
        assertEquals(WidgetShape.Large, widgetLayout(262f, 224f).shape)
        assertEquals(WidgetShape.Large, widgetLayout(332f, 224f).shape)
        assertEquals(WidgetShape.Large, widgetLayout(193f, 344f).shape)
        assertEquals(WidgetShape.Large, widgetLayout(262f, 344f).shape)
        assertEquals(WidgetShape.RowWithText, widgetLayout(332f, 104f).shape)
        assertEquals(WidgetShape.RowWithCover, widgetLayout(193f, 104f).shape)
        assertEquals(WidgetShape.TwoColumns, widgetLayout(123f, 104f).shape)
        assertEquals(WidgetShape.RowOfButtons, widgetLayout(123f, 70f).shape)
    }

    @Test
    fun coverStaysInsideTheWidget() = sizes.forEach { (width, height) ->
        val layout = widgetLayout(width, height)
        assertTrue("$width x $height", layout.coverLeft >= 0f && layout.coverTop >= 0f)
        assertTrue("$width x $height", layout.coverLeft + layout.coverSide <= width + SLACK)
        assertTrue("$width x $height", layout.coverTop + layout.coverSide <= height + SLACK)
    }

    @Test
    fun emptyIconStaysOnItsPlate() = sizes.filter { widgetLayout(it.first, it.second).coverSide > 0f }.forEach { (width, height) ->
        val layout = widgetLayout(width, height)
        assertTrue("$width x $height", layout.iconSide > 0f && layout.iconTop >= layout.coverTop - SLACK)
        assertTrue("$width x $height", layout.iconTop + layout.iconSide <= layout.coverTop + layout.coverSide + SLACK)
    }

    @Test
    fun buttonsAndTextFit() = sizes.forEach { (width, height) ->
        val layout = widgetLayout(width, height)
        val across = if (layout.oneRow) width - layout.coverSide else width
        val down = layout.textHeight + layout.tapHeight +
            if (layout.oneRow) 0f else WidgetLayout.BOTTOM + WidgetLayout.TEXT_GAP
        assertTrue("$width x $height", layout.button > 0f && layout.buttonsWidth <= across + SLACK)
        assertTrue("$width x $height", down <= height + SLACK)
    }

    @Test
    fun plateIsRoundExactlyWhereACornerWouldShow() {
        assertEquals(Plate.Left, widgetLayout(262f, 104f).plate)
        assertEquals(Plate.Round, widgetLayout(224f, 224f).plate)
        assertEquals(Plate.Square, widgetLayout(123f, 224f).plate)
        assertEquals(Plate.Square, widgetLayout(262f, 224f).plate)
    }

    private companion object {
        const val SLACK = 0.01f
    }
}
