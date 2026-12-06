package com.mailventure.app.ui.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.math.abs

/**
 * Where a label may sit relative to its anchor.
 *
 * Order matters: the placer tries the sides from left to right and takes the
 * first one that fits, so callers express typographic preference simply by the
 * order of this list.
 */
internal enum class LabelSide {
    CENTER,
    ABOVE,
    BELOW,
    RIGHT,
    LEFT,
    ABOVE_RIGHT,
    ABOVE_LEFT,
    BELOW_RIGHT,
    BELOW_LEFT,
}

/**
 * A small, deterministic label layout engine for the atlas.
 *
 * Labels are placed in priority order (cities before countries). Every accepted
 * label reserves its box, and marker boxes or map-control safe areas can be
 * reserved before the first label. A candidate that would overlap, or that
 * would have to be pushed too far from its anchor to stay inside the viewport,
 * is rejected instead of being drawn clipped or in the wrong place.
 */
internal class LabelPlacer(
    private val width: Float,
    private val height: Float,
    private val inset: Float,
    private val overlapPadding: Float,
) {
    private val occupied = mutableListOf<Rect>()

    fun reserve(box: Rect) {
        occupied += box
    }

    fun place(
        anchor: Offset,
        size: Size,
        gap: Float,
        sides: List<LabelSide>,
        maxClamp: Float,
    ): Rect? {
        if (width <= 0f || height <= 0f || size.width <= 0f || size.height <= 0f) {
            return null
        }
        val labelWidth = size.width
        val labelHeight = size.height
        val maxX = (width - labelWidth - inset).coerceAtLeast(inset)
        val maxY = (height - labelHeight - inset).coerceAtLeast(inset)

        sides.forEach { side ->
            val (rawX, rawY) = topLeftFor(side, anchor, labelWidth, labelHeight, gap)
            val x = rawX.coerceIn(inset, maxX)
            val y = rawY.coerceIn(inset, maxY)
            if (abs(x - rawX) + abs(y - rawY) > maxClamp) return@forEach
            val box = Rect(x, y, x + labelWidth, y + labelHeight)
            if (occupied.any { it.inflate(overlapPadding).overlaps(box.inflate(overlapPadding)) }) {
                return@forEach
            }
            occupied += box
            return box
        }
        return null
    }

    private fun topLeftFor(
        side: LabelSide,
        anchor: Offset,
        labelWidth: Float,
        labelHeight: Float,
        gap: Float,
    ): Pair<Float, Float> = when (side) {
        LabelSide.CENTER ->
            (anchor.x - labelWidth / 2f) to (anchor.y - labelHeight / 2f)
        LabelSide.ABOVE ->
            (anchor.x - labelWidth / 2f) to (anchor.y - gap - labelHeight)
        LabelSide.BELOW ->
            (anchor.x - labelWidth / 2f) to (anchor.y + gap)
        LabelSide.RIGHT ->
            (anchor.x + gap) to (anchor.y - labelHeight / 2f)
        LabelSide.LEFT ->
            (anchor.x - gap - labelWidth) to (anchor.y - labelHeight / 2f)
        LabelSide.ABOVE_RIGHT ->
            (anchor.x + gap) to (anchor.y - gap - labelHeight)
        LabelSide.ABOVE_LEFT ->
            (anchor.x - gap - labelWidth) to (anchor.y - gap - labelHeight)
        LabelSide.BELOW_RIGHT ->
            (anchor.x + gap) to (anchor.y + gap)
        LabelSide.BELOW_LEFT ->
            (anchor.x - gap - labelWidth) to (anchor.y + gap)
    }
}

private fun Rect.inflate(amount: Float): Rect =
    Rect(left - amount, top - amount, right + amount, bottom + amount)
