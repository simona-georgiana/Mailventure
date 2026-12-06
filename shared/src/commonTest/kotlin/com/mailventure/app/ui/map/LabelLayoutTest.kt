package com.mailventure.app.ui.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LabelLayoutTest {

    private fun placer(
        width: Float = 400f,
        height: Float = 300f,
        inset: Float = 4f,
    ) = LabelPlacer(
        width = width,
        height = height,
        inset = inset,
        overlapPadding = 2f,
    )

    @Test
    fun secondLabelAtTheSameAnchorFallsBackWithoutOverlapping() {
        val placer = placer()
        val anchor = Offset(200f, 150f)
        val size = Size(90f, 20f)
        val sides = listOf(LabelSide.ABOVE, LabelSide.BELOW, LabelSide.RIGHT, LabelSide.LEFT)

        val first = placer.place(anchor, size, gap = 10f, sides = sides, maxClamp = 0f)
        val second = placer.place(anchor, size, gap = 10f, sides = sides, maxClamp = 0f)

        assertNotNull(first)
        assertNotNull(second)
        assertTrue(!first.overlaps(second), "Placed labels must not overlap: $first / $second")
    }

    @Test
    fun aLabelThatWouldBePushedOffItsAnchorIsRejected() {
        val placer = placer(width = 200f, height = 100f, inset = 4f)
        val box = placer.place(
            anchor = Offset(198f, 50f),
            size = Size(80f, 20f),
            gap = 6f,
            sides = listOf(LabelSide.ABOVE),
            maxClamp = 4f,
        )

        assertNull(box, "A clamped label far from its anchor should be skipped")
    }

    @Test
    fun aCityLabelCanBeClampedGentlyInsideTheViewport() {
        val placer = placer(width = 200f, height = 100f, inset = 4f)
        val box = placer.place(
            anchor = Offset(180f, 50f),
            size = Size(40f, 16f),
            gap = 6f,
            sides = listOf(LabelSide.RIGHT),
            maxClamp = 30f,
        )

        assertNotNull(box)
        assertTrue(box.right <= 196f, "The label must stay inside the viewport: $box")
        assertTrue(box.left >= 4f, "The label must stay inside the viewport: $box")
    }

    @Test
    fun aReservedMarkerBlocksTheDefaultLabelSide() {
        val placer = placer()
        val marker = Rect(190f, 130f, 210f, 150f)
        placer.reserve(marker)

        val box = placer.place(
            anchor = Offset(200f, 140f),
            size = Size(60f, 16f),
            gap = 14f,
            sides = listOf(LabelSide.CENTER, LabelSide.ABOVE, LabelSide.RIGHT, LabelSide.BELOW),
            maxClamp = 20f,
        )

        assertNotNull(box)
        assertTrue(!box.overlaps(marker), "The label must not cover its marker: $box")
    }
}
