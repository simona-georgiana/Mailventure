package com.mailventure.app.ui.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import kotlin.math.max
import kotlin.math.min

/**
 * Camera for the stylised atlas map.
 *
 * World coordinates are the projected atlas coordinates (the same space the
 * landmasses and cities are drawn in). The camera maps them to the viewport:
 *
 *   screen = viewportCentre + (world - viewportCentre) * zoom + pan
 *
 * Keeping this as a small immutable value makes route fitting, focal-point
 * zooming and pan bounds easy to test without a UI.
 */
data class MapCamera(
    val zoom: Float = MIN_ZOOM,
    val pan: Offset = Offset.Zero,
) {
    fun worldToScreen(point: Offset, viewport: Size): Offset {
        if (viewport.width <= 0f || viewport.height <= 0f) return point
        val centre = viewport.center
        return centre + (point - centre) * zoom + pan
    }

    fun screenToWorld(point: Offset, viewport: Size): Offset {
        if (viewport.width <= 0f || viewport.height <= 0f) return point
        val centre = viewport.center
        return centre + (point - centre - pan) / zoom
    }

    /** Zooms by [factor] while keeping [focal] fixed on screen. */
    fun zoomedBy(
        factor: Float,
        focal: Offset,
        viewport: Size,
        minZoom: Float = MIN_ZOOM,
        maxZoom: Float = MAX_ZOOM,
    ): MapCamera {
        if (viewport.width <= 0f || viewport.height <= 0f) return this
        val targetZoom = (zoom * factor).coerceIn(minZoom, maxZoom)
        if (targetZoom == zoom) return this
        val centre = viewport.center
        val ratio = targetZoom / zoom
        val newPan = focal - centre - (focal - centre - pan) * ratio
        return MapCamera(targetZoom, newPan).clamped(viewport)
    }

    fun pannedBy(delta: Offset, viewport: Size): MapCamera =
        copy(pan = pan + delta).clamped(viewport)

    /**
     * Keeps the map covering the viewport. At zoom 1 the pan is forced to zero;
     * when zoomed in, the map may move only until one of its edges reaches the
     * viewport edge.
     */
    fun clamped(viewport: Size): MapCamera {
        if (viewport.width <= 0f || viewport.height <= 0f) return this
        val maxPanX = max(0f, viewport.width * (zoom - MIN_ZOOM) / 2f)
        val maxPanY = max(0f, viewport.height * (zoom - MIN_ZOOM) / 2f)
        return copy(
            pan = Offset(
                x = pan.x.coerceIn(-maxPanX, maxPanX),
                y = pan.y.coerceIn(-maxPanY, maxPanY),
            ),
        )
    }

    companion object {
        const val MIN_ZOOM: Float = 1f
        const val MAX_ZOOM: Float = 6f

        /**
         * Fits the route (start, control point, end) inside [viewport] with
         * [paddingPx] of breathing room. The route is centred, and zoom never
         * goes below the full map or above [maxZoom].
         */
        fun fitRoute(
            start: Offset,
            control: Offset,
            end: Offset,
            viewport: Size,
            paddingPx: Float,
            minZoom: Float = MIN_ZOOM,
            maxZoom: Float = MAX_ZOOM,
        ): MapCamera = fitBounds(
            points = listOf(start, control, end),
            viewport = viewport,
            paddingPx = paddingPx,
            minZoom = minZoom,
            maxZoom = maxZoom,
        )

        /** Fits every point of a planned polyline inside the viewport. */
        fun fitBounds(
            points: List<Offset>,
            viewport: Size,
            paddingPx: Float,
            minZoom: Float = MIN_ZOOM,
            maxZoom: Float = MAX_ZOOM,
        ): MapCamera {
            if (viewport.width <= 0f || viewport.height <= 0f || points.isEmpty()) {
                return MapCamera()
            }

            var minX = Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE
            points.forEach { point ->
                if (point.x < minX) minX = point.x
                if (point.y < minY) minY = point.y
                if (point.x > maxX) maxX = point.x
                if (point.y > maxY) maxY = point.y
            }

            val bboxWidth = (maxX - minX).coerceAtLeast(1f)
            val bboxHeight = (maxY - minY).coerceAtLeast(1f)
            val availableWidth = (viewport.width - 2f * paddingPx).coerceAtLeast(1f)
            val availableHeight = (viewport.height - 2f * paddingPx).coerceAtLeast(1f)

            val fittedZoom = min(availableWidth / bboxWidth, availableHeight / bboxHeight)
                .coerceIn(minZoom, maxZoom)
            if (fittedZoom <= minZoom + 0.0001f) return MapCamera()

            val bboxCentre = Offset((minX + maxX) / 2f, (minY + maxY) / 2f)
            val viewportCentre = viewport.center
            val pan = (viewportCentre - bboxCentre) * fittedZoom
            return MapCamera(fittedZoom, pan).clamped(viewport)
        }
    }
}
