package com.mailventure.app.ui.map

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mailventure.app.design.MvColors
import com.mailventure.app.domain.JourneyRoute
import com.mailventure.app.domain.RoutePlanner
import com.mailventure.app.model.Letter
import com.mailventure.app.util.currentTimeMillis
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt

private data class GeoPoint(val longitude: Double, val latitude: Double)

private data class Landmass(val points: List<GeoPoint>)

private fun landmass(vararg coordinates: Double): Landmass {
    val points = coordinates.toList().chunked(2).map { GeoPoint(it[0], it[1]) }
    return Landmass(points)
}

/**
 * Coarse, hand-simplified coastlines. The map is deliberately stylised like an
 * old atlas rather than pretending to be a precise geographic service.
 */
private val LANDMASSES: List<Landmass> = listOf(
    // North America
    landmass(
        -168.0, 66.0, -160.0, 71.0, -145.0, 70.0, -130.0, 70.0, -120.0, 74.0,
        -105.0, 73.0, -95.0, 74.0, -80.0, 73.0, -70.0, 68.0, -60.0, 60.0,
        -55.0, 52.0, -60.0, 47.0, -67.0, 45.0, -70.0, 42.0, -74.0, 39.0,
        -76.0, 35.0, -81.0, 31.0, -80.0, 25.0, -84.0, 30.0, -89.0, 29.0,
        -94.0, 29.0, -97.0, 26.0, -97.0, 22.0, -91.0, 18.0, -88.0, 21.0,
        -84.0, 10.0, -78.0, 8.0, -83.0, 15.0, -92.0, 16.0, -95.0, 16.0,
        -105.0, 20.0, -110.0, 24.0, -114.0, 30.0, -117.0, 33.0, -122.0, 37.0,
        -124.0, 42.0, -124.0, 48.0, -130.0, 54.0, -140.0, 59.0, -150.0, 60.0,
        -160.0, 58.0, -165.0, 60.0, -168.0, 66.0,
    ),
    // Greenland
    landmass(
        -45.0, 60.0, -30.0, 64.0, -22.0, 70.0, -20.0, 76.0, -28.0, 82.0,
        -45.0, 83.0, -58.0, 81.0, -62.0, 76.0, -55.0, 68.0, -48.0, 63.0,
        -45.0, 60.0,
    ),
    // South America
    landmass(
        -81.0, 8.0, -77.0, 11.0, -70.0, 12.0, -60.0, 11.0, -52.0, 5.0,
        -50.0, 0.0, -44.0, -2.0, -35.0, -5.0, -38.0, -13.0, -43.0, -23.0,
        -48.0, -25.0, -54.0, -34.0, -58.0, -38.0, -62.0, -40.0, -65.0, -45.0,
        -68.0, -52.0, -70.0, -55.0, -75.0, -52.0, -74.0, -45.0, -73.0, -37.0,
        -71.0, -30.0, -70.0, -23.0, -71.0, -18.0, -75.0, -14.0, -78.0, -8.0,
        -81.0, -4.0, -81.0, 8.0,
    ),
    // Africa
    landmass(
        -17.0, 15.0, -16.0, 21.0, -12.0, 28.0, -9.0, 31.0, -5.0, 35.0,
        0.0, 36.0, 10.0, 37.0, 15.0, 33.0, 20.0, 32.0, 25.0, 32.0,
        32.0, 31.0, 34.0, 28.0, 35.0, 23.0, 38.0, 17.0, 43.0, 12.0,
        48.0, 12.0, 51.0, 10.0, 45.0, 2.0, 41.0, -5.0, 40.0, -12.0,
        36.0, -18.0, 33.0, -26.0, 28.0, -33.0, 20.0, -35.0, 15.0, -28.0,
        12.0, -18.0, 9.0, -5.0, 9.0, 3.0, 5.0, 5.0, -2.0, 5.0,
        -8.0, 4.0, -13.0, 8.0, -17.0, 15.0,
    ),
    // Eurasia
    landmass(
        -10.0, 36.0, -9.0, 43.0, -2.0, 48.0, 2.0, 51.0, 5.0, 53.0,
        8.0, 57.0, 11.0, 58.0, 18.0, 55.0, 22.0, 60.0, 28.0, 60.0,
        30.0, 65.0, 35.0, 67.0, 45.0, 68.0, 55.0, 70.0, 65.0, 72.0,
        80.0, 74.0, 95.0, 76.0, 110.0, 76.0, 125.0, 73.0, 140.0, 71.0,
        155.0, 69.0, 170.0, 67.0, 180.0, 65.0, 180.0, 60.0, 165.0, 60.0,
        155.0, 55.0, 145.0, 47.0, 140.0, 42.0, 132.0, 35.0, 128.0, 32.0,
        122.0, 30.0, 120.0, 23.0, 110.0, 20.0, 105.0, 10.0, 100.0, 5.0,
        95.0, 8.0, 90.0, 10.0, 82.0, 7.0, 77.0, 8.0, 72.0, 20.0,
        66.0, 25.0, 60.0, 25.0, 56.0, 20.0, 50.0, 15.0, 45.0, 12.0,
        43.0, 12.0, 40.0, 30.0, 35.0, 36.0, 30.0, 40.0, 26.0, 38.0,
        24.0, 35.0, 18.0, 40.0, 13.0, 45.0, 3.0, 42.0, -10.0, 36.0,
    ),
    // British Isles
    landmass(
        -6.0, 50.0, -2.0, 51.0, 1.0, 52.0, 0.0, 55.0, -2.0, 58.0,
        -5.0, 57.0, -5.0, 54.0, -7.0, 52.0, -6.0, 50.0,
    ),
    landmass(
        -10.0, 52.0, -6.0, 52.0, -6.0, 55.0, -10.0, 55.0, -10.0, 52.0,
    ),
    // Japan
    landmass(
        130.0, 31.0, 132.0, 33.0, 136.0, 34.0, 140.0, 36.0, 142.0, 41.0,
        145.0, 44.0, 143.0, 45.0, 140.0, 41.0, 137.0, 37.0, 133.0, 34.0,
        130.0, 31.0,
    ),
    // Australia
    landmass(
        114.0, -22.0, 122.0, -18.0, 130.0, -12.0, 137.0, -12.0, 142.0, -11.0,
        146.0, -19.0, 153.0, -25.0, 153.0, -32.0, 150.0, -38.0, 143.0, -39.0,
        137.0, -35.0, 130.0, -32.0, 122.0, -34.0, 115.0, -35.0, 114.0, -28.0,
        114.0, -22.0,
    ),
    landmass(
        145.0, -41.0, 148.0, -41.0, 148.0, -44.0, 145.0, -43.0, 145.0, -41.0,
    ),
    // New Zealand
    landmass(
        173.0, -35.0, 178.0, -38.0, 175.0, -41.0, 171.0, -44.0, 167.0, -47.0,
        166.0, -45.0, 170.0, -43.0, 172.0, -40.0, 173.0, -35.0,
    ),
    // Madagascar
    landmass(
        43.0, -16.0, 50.0, -15.0, 50.0, -25.0, 45.0, -25.0, 43.0, -20.0,
        43.0, -16.0,
    ),
    // Antarctica
    landmass(
        -180.0, -72.0, -140.0, -75.0, -100.0, -73.0, -60.0, -70.0, -20.0, -70.0,
        20.0, -70.0, 60.0, -68.0, 100.0, -68.0, 140.0, -70.0, 180.0, -72.0,
        180.0, -90.0, -180.0, -90.0, -180.0, -72.0,
    ),
)

private fun project(
    longitude: Double,
    latitude: Double,
    width: Float,
    height: Float,
): Offset {
    val x = ((longitude + 180.0) / 360.0 * width).toFloat()
    val y = ((90.0 - latitude) / 180.0 * height).toFloat()
    return Offset(x, y)
}

/**
 * Chooses the 360-degree copy of the route that sits inside the atlas. Most
 * routes need no shift; transpacific ones are moved by one world width so the
 * fit and the usual case stay simple.
 */
private fun routeLongitudeShift(route: JourneyRoute): Double {
    if (route.points.isEmpty()) return 0.0
    var minLon = Double.MAX_VALUE
    var maxLon = -Double.MAX_VALUE
    route.points.forEach { point ->
        if (point.longitude < minLon) minLon = point.longitude
        if (point.longitude > maxLon) maxLon = point.longitude
    }
    val centre = (minLon + maxLon) / 2.0
    return when {
        centre > 180.0 -> -360.0
        centre < -180.0 -> 360.0
        else -> 0.0
    }
}

private fun fitCameraForRoute(
    route: JourneyRoute,
    longitudeShift: Double,
    viewport: Size,
    paddingPx: Float,
    maxZoom: Float = MapCamera.MAX_ZOOM,
): MapCamera {
    if (viewport.width <= 0f || viewport.height <= 0f) return MapCamera()
    val points = route.points.map {
        project(
            it.longitude + longitudeShift,
            it.latitude,
            viewport.width,
            viewport.height,
        )
    }
    return MapCamera.fitBounds(
        points = points,
        viewport = viewport,
        paddingPx = paddingPx,
        maxZoom = maxZoom,
    )
}

/**
 * Produces a concise label for the messenger's current location while a letter
 * is in transit. Returns null near the endpoints where the origin/destination
 * plates already identify the place.
 */
internal fun currentPositionLabel(
    letter: Letter,
    route: JourneyRoute,
    progress: Float,
    nowEpochMillis: Long,
): String? {
    if (progress <= 0.03f || progress >= 0.97f) return null

    val nearbyWaypoint = route.waypoints
        .minByOrNull { abs(it.progress - progress) }
        ?.takeIf { abs(it.progress - progress) <= 0.07f }
    if (nearbyWaypoint != null) {
        return "Near ${nearbyWaypoint.place.name}"
    }

    val latestEventPlace = letter.events
        .asSequence()
        .filter { it.eventAtEpochMillis <= nowEpochMillis }
        .maxByOrNull { it.eventAtEpochMillis }
        ?.placeName
        ?.takeIf {
            it.isNotBlank() &&
                !it.equals(letter.origin.name, ignoreCase = true) &&
                !it.equals(letter.destination.name, ignoreCase = true)
        }
    if (latestEventPlace != null) {
        return "Near $latestEventPlace"
    }

    val nearestWaypoint = route.waypoints.minByOrNull { abs(it.progress - progress) }
    if (nearestWaypoint != null) {
        return "Near ${nearestWaypoint.place.name}"
    }

    return "In transit · ${(progress * 100f).roundToInt().coerceIn(1, 99)}%"
}

internal fun formatZoomLabel(zoom: Float): String {
    val tenths = (zoom * 10f).roundToInt()
    val whole = tenths / 10
    val frac = tenths % 10
    return "$whole.${frac}×"
}

/**
 * Country fills grouped by parchment tone, plus one outline path per
 * antimeridian copy.
 *
 * Grouping means a frame draws a handful of large paths instead of one path per
 * country. The camera is applied as a transform, so the whole layer can be
 * cached for the lifetime of the viewport and reused by every animation frame.
 */
private class AtlasFill(
    val path: Path,
    val tone: Color,
    val shiftX: Float,
)

private class AtlasOutline(
    val path: Path,
    val shiftX: Float,
)

private class AtlasCoast(
    val path: Path,
    val shiftX: Float,
)

private class AtlasRender(
    val fills: List<AtlasFill>,
    val outlines: List<AtlasOutline>,
    val coasts: List<AtlasCoast>,
)

private fun buildAtlasRender(
    atlas: List<AtlasCountry>,
    coastlines: List<AtlasLine>,
    viewport: Size,
): AtlasRender {
    if (viewport.width <= 0f || viewport.height <= 0f) {
        return AtlasRender(emptyList(), emptyList(), emptyList())
    }

    val toneCount = MvColors.AtlasLands.size
    val mainFills = List(toneCount) { Path().apply { fillType = PathFillType.EvenOdd } }
    val westFills = List(toneCount) { Path().apply { fillType = PathFillType.EvenOdd } }
    val eastFills = List(toneCount) { Path().apply { fillType = PathFillType.EvenOdd } }
    val mainCounts = IntArray(toneCount)
    val westCounts = IntArray(toneCount)
    val eastCounts = IntArray(toneCount)
    val mainOutline = Path()
    val westOutline = Path()
    val eastOutline = Path()
    var mainOutlines = 0
    var westOutlines = 0
    var eastOutlines = 0

    atlas.forEach { country ->
        val path = Path().apply {
            fillType = PathFillType.EvenOdd
            country.rings.forEach { ring ->
                var first = true
                var index = 0
                while (index + 1 < ring.size) {
                    val projected = project(
                        ring[index].toDouble(),
                        ring[index + 1].toDouble(),
                        viewport.width,
                        viewport.height,
                    )
                    if (first) {
                        moveTo(projected.x, projected.y)
                        first = false
                    } else {
                        lineTo(projected.x, projected.y)
                    }
                    index += 2
                }
                close()
            }
        }
        val tone = atlasTone(country)
        mainFills[tone].addPath(path)
        mainCounts[tone] += 1
        mainOutline.addPath(path)
        mainOutlines += 1

        // Unwrapped rings can cross the antimeridian. Keep their other copy in
        // a separate layer so Russia, Fiji and Antarctica stay whole.
        if (country.maxLongitude > 180.0) {
            westFills[tone].addPath(path)
            westCounts[tone] += 1
            westOutline.addPath(path)
            westOutlines += 1
        }
        if (country.minLongitude < -180.0) {
            eastFills[tone].addPath(path)
            eastCounts[tone] += 1
            eastOutline.addPath(path)
            eastOutlines += 1
        }
    }

    val fills = buildList {
        mainFills.forEachIndexed { index, path ->
            if (mainCounts[index] > 0) {
                add(AtlasFill(path, MvColors.AtlasLands[index], 0f))
            }
        }
        westFills.forEachIndexed { index, path ->
            if (westCounts[index] > 0) {
                add(AtlasFill(path, MvColors.AtlasLands[index], -viewport.width))
            }
        }
        eastFills.forEachIndexed { index, path ->
            if (eastCounts[index] > 0) {
                add(AtlasFill(path, MvColors.AtlasLands[index], viewport.width))
            }
        }
    }
    val outlines = buildList {
        if (mainOutlines > 0) add(AtlasOutline(mainOutline, 0f))
        if (westOutlines > 0) add(AtlasOutline(westOutline, -viewport.width))
        if (eastOutlines > 0) add(AtlasOutline(eastOutline, viewport.width))
    }

    val mainCoast = Path()
    val westCoast = Path()
    val eastCoast = Path()
    var mainCoasts = 0
    var westCoasts = 0
    var eastCoasts = 0
    coastlines.forEach { line ->
        val path = Path().apply {
            var first = true
            var index = 0
            while (index + 1 < line.values.size) {
                val projected = project(
                    line.values[index].toDouble(),
                    line.values[index + 1].toDouble(),
                    viewport.width,
                    viewport.height,
                )
                if (first) {
                    moveTo(projected.x, projected.y)
                    first = false
                } else {
                    lineTo(projected.x, projected.y)
                }
                index += 2
            }
        }
        mainCoast.addPath(path)
        mainCoasts += 1
        if (line.maxLongitude > 180.0) {
            westCoast.addPath(path)
            westCoasts += 1
        }
        if (line.minLongitude < -180.0) {
            eastCoast.addPath(path)
            eastCoasts += 1
        }
    }
    val coasts = buildList {
        if (mainCoasts > 0) add(AtlasCoast(mainCoast, 0f))
        if (westCoasts > 0) add(AtlasCoast(westCoast, -viewport.width))
        if (eastCoasts > 0) add(AtlasCoast(eastCoast, viewport.width))
    }

    return AtlasRender(fills = fills, outlines = outlines, coasts = coasts)
}

private fun atlasTone(country: AtlasCountry): Int {
    val hash = country.name.hashCode() * 31 +
        (country.labelLongitude * 37.0).toInt() +
        (country.labelLatitude * 17.0).toInt()
    return (hash and 0x7fffffff) % MvColors.AtlasLands.size
}

/** Cartographic short names that read better than the raw Natural Earth name. */
private fun atlasLabelName(name: String): String = when (name) {
    "United States of America" -> "United States"
    "Dem. Rep. Congo" -> "DR Congo"
    else -> name
}

private data class CountryLabelPlan(
    val rankLimit: Int,
    val minAreaDegrees: Double,
    val maxLabels: Int,
)

/**
 * Country-label density rises with the camera. The area floor keeps tiny
 * countries from flooding the low zooms, while the viewport filter and the
 * collision pass decide which of the visible ones actually get a label.
 */
private fun countryLabelPlan(zoom: Float): CountryLabelPlan = when {
    zoom < 1.35f -> CountryLabelPlan(rankLimit = 2, minAreaDegrees = 300.0, maxLabels = 6)
    zoom < 1.9f -> CountryLabelPlan(rankLimit = 3, minAreaDegrees = 100.0, maxLabels = 8)
    zoom < 2.6f -> CountryLabelPlan(rankLimit = 3, minAreaDegrees = 8.0, maxLabels = 9)
    zoom < 3.4f -> CountryLabelPlan(rankLimit = 4, minAreaDegrees = 4.0, maxLabels = 11)
    zoom < 4.6f -> CountryLabelPlan(rankLimit = 5, minAreaDegrees = 2.0, maxLabels = 14)
    else -> CountryLabelPlan(rankLimit = 6, minAreaDegrees = 0.8, maxLabels = 18)
}

/**
 * Intermediate stop labels appear in tiers so medium zoom shows only the
 * largest cities and close zoom reveals the smaller waypoints. A rank of 8 is
 * used by the generated place list for the least prominent settlements.
 */
private fun waypointRankLimit(zoom: Float): Int = when {
    zoom < 1.9f -> 0
    zoom < 2.8f -> 2
    zoom < 3.8f -> 3
    zoom < 5.0f -> 4
    else -> 8
}

@Composable
fun WorldMap(
    letter: Letter,
    nowEpochMillis: Long,
    modifier: Modifier = Modifier,
    interactive: Boolean = false,
    showLabels: Boolean = true,
    showCompass: Boolean = true,
    showLegend: Boolean = interactive,
    focusRouteInitially: Boolean = true,
) {
    val textMeasurer = rememberTextMeasurer(cacheSize = 64)
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val atlas = rememberWorldAtlas()
    val labelStyle = TextStyle(
        color = MvColors.Cream,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        shadow = Shadow(
            color = MvColors.SeaDeep.copy(alpha = 0.85f),
            offset = Offset(0f, 1f),
            blurRadius = 3f,
        ),
    )
    val countryLabelStyle = TextStyle(
        color = MvColors.Ink.copy(alpha = 0.62f),
        fontSize = 9.sp,
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.7.sp,
        shadow = Shadow(
            color = MvColors.Parchment.copy(alpha = 0.9f),
            offset = Offset.Zero,
            blurRadius = 2.5f,
        ),
    )
    val waypointLabelStyle = TextStyle(
        color = MvColors.Ink.copy(alpha = 0.78f),
        fontSize = 8.sp,
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
    )
    val route = remember(letter.id, letter.origin.id, letter.destination.id, letter.transport) {
        RoutePlanner.plan(letter.origin, letter.destination, letter.transport)
    }
    val routeShift = remember(route) { routeLongitudeShift(route) }
    val routePaddingPx = with(density) { if (interactive) 36.dp.toPx() else 24.dp.toPx() }
    val initialMaxZoom = if (interactive) MapCamera.MAX_ZOOM else 3.8f

    var viewport by remember { mutableStateOf(Size.Zero) }
    var camera by remember(letter.id) { mutableStateOf(MapCamera()) }
    var autoFocused by remember(letter.id) { mutableStateOf(false) }
    var cameraAnimJob by remember(letter.id) { mutableStateOf<Job?>(null) }

    fun animateCameraTo(target: MapCamera) {
        cameraAnimJob?.cancel()
        val startCamera = camera
        val clampedTarget = target.clamped(viewport)
        if (abs(startCamera.zoom - clampedTarget.zoom) < 0.005f &&
            abs(startCamera.pan.x - clampedTarget.pan.x) < 0.5f &&
            abs(startCamera.pan.y - clampedTarget.pan.y) < 0.5f
        ) {
            camera = clampedTarget
            return
        }
        cameraAnimJob = scope.launch {
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220),
            ) { fraction, _ ->
                camera = MapCamera(
                    zoom = startCamera.zoom + (clampedTarget.zoom - startCamera.zoom) * fraction,
                    pan = Offset(
                        x = startCamera.pan.x + (clampedTarget.pan.x - startCamera.pan.x) * fraction,
                        y = startCamera.pan.y + (clampedTarget.pan.y - startCamera.pan.y) * fraction,
                    ),
                ).clamped(viewport)
            }
        }
    }

    // The coarse clock refresh (10–15 s) still drives the ETA text elsewhere.
    // The marker itself samples wall-clock time on every frame so it glides
    // along the route instead of jumping between ticks. The journey window
    // remains the server-authored one, so the timing is unchanged.
    val smoothProgress = remember(
        letter.id,
        letter.journeyStartEpochMillis,
        letter.journeyEndEpochMillis,
    ) {
        mutableFloatStateOf(letter.progressAt(nowEpochMillis))
    }

    LaunchedEffect(
        letter.id,
        letter.journeyStartEpochMillis,
        letter.journeyEndEpochMillis,
    ) {
        while (true) {
            val now = currentTimeMillis()
            when {
                now < letter.journeyStartEpochMillis -> {
                    smoothProgress.floatValue = 0f
                    delay(
                        (letter.journeyStartEpochMillis - now)
                            .coerceIn(50L, 1_000L),
                    )
                }
                now >= letter.journeyEndEpochMillis -> {
                    smoothProgress.floatValue = 1f
                    break
                }
                else -> {
                    smoothProgress.floatValue = letter.progressAt(now)
                    // Wait for the next frame before sampling again. Reading
                    // this state inside the Canvas draw scope invalidates only
                    // the map drawing, not the whole screen.
                    withFrameNanos { }
                }
            }
        }
    }

    // Country and coastline geometry is expensive to project, so cache it per
    // viewport. The camera is applied as a draw-time transform, which lets the
    // animation reuse this cache for every frame while zooming and panning stay
    // correct.
    val atlasRender = remember(atlas, viewport) {
        buildAtlasRender(atlas.countries, atlas.coastlines, viewport)
    }

    LaunchedEffect(letter.id, viewport, interactive, focusRouteInitially, route, routeShift) {
        if (viewport.width > 0f && viewport.height > 0f) {
            if (focusRouteInitially && !autoFocused) {
                camera = fitCameraForRoute(
                    route = route,
                    longitudeShift = routeShift,
                    viewport = viewport,
                    paddingPx = routePaddingPx,
                    maxZoom = initialMaxZoom,
                )
                autoFocused = true
            } else {
                camera = camera.clamped(viewport)
            }
        }
    }

    // The pulse only runs while a letter is actually moving. A delivered or
    // not-yet-departed letter keeps a static marker, so the atlas is not
    // invalidated every frame and an idle map costs no GPU time.
    val travelling = remember(
        letter.id,
        letter.journeyStartEpochMillis,
        letter.journeyEndEpochMillis,
        nowEpochMillis,
    ) {
        nowEpochMillis >= letter.journeyStartEpochMillis &&
            nowEpochMillis < letter.journeyEndEpochMillis
    }
    val pulse = if (travelling) {
        val transition = rememberInfiniteTransition(label = "messenger-pulse")
        val animated by transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "messenger-pulse-alpha",
        )
        animated
    } else {
        0.82f
    }

    Box(
        modifier = modifier.onSizeChanged {
            viewport = Size(it.width.toFloat(), it.height.toFloat())
        },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val viewportSize = Size(width, height)
            val activeCamera = camera
            val stroke = 1.dp.toPx()
            // Sampled on every frame by the LaunchedEffect above.
            val progress = smoothProgress.floatValue

            fun screen(point: Offset): Offset =
                activeCamera.worldToScreen(point, viewportSize)

            // Ocean
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(MvColors.Sea, MvColors.SeaDeep),
                ),
            )

            // Graticule
            val gridColor = MvColors.Cream.copy(alpha = 0.07f)
            var longitude = -150.0
            while (longitude < 180.0) {
                val x = ((longitude + 180.0) / 360.0 * width).toFloat()
                drawLine(
                    gridColor,
                    screen(Offset(x, 0f)),
                    screen(Offset(x, height)),
                    stroke,
                )
                longitude += 30.0
            }
            var latitude = -60.0
            while (latitude < 90.0) {
                val y = ((90.0 - latitude) / 180.0 * height).toFloat()
                drawLine(
                    gridColor,
                    screen(Offset(0f, y)),
                    screen(Offset(width, y)),
                    stroke,
                )
                latitude += 30.0
            }

            // Land: real Natural Earth country outlines and a separate
            // coastline layer, with the old hand-drawn continents as a tiny
            // fallback while loading. Cached paths live in zoom-independent
            // atlas coordinates and are transformed by the camera at draw time,
            // so the 60 fps messenger animation never re-tessellates thousands
            // of coastline points.
            if (atlasRender.fills.isNotEmpty()) {
                val borderStroke = Stroke(
                    width = 0.6.dp.toPx() / activeCamera.zoom,
                    join = StrokeJoin.Round,
                )
                val borderColor = MvColors.AtlasBorder.copy(alpha = 0.82f)
                val coastHaloStroke = Stroke(
                    width = 2.2.dp.toPx() / activeCamera.zoom,
                    join = StrokeJoin.Round,
                    cap = StrokeCap.Round,
                )
                val coastStroke = Stroke(
                    width = 1.0.dp.toPx() / activeCamera.zoom,
                    join = StrokeJoin.Round,
                    cap = StrokeCap.Round,
                )
                withTransform({
                    translate(
                        left = width / 2f + activeCamera.pan.x,
                        top = height / 2f + activeCamera.pan.y,
                    )
                    scale(
                        scaleX = activeCamera.zoom,
                        scaleY = activeCamera.zoom,
                        pivot = Offset.Zero,
                    )
                    translate(left = -width / 2f, top = -height / 2f)
                }) {
                    atlasRender.fills.forEach { layer ->
                        translate(left = layer.shiftX) {
                            drawPath(layer.path, layer.tone)
                        }
                    }
                    atlasRender.outlines.forEach { layer ->
                        translate(left = layer.shiftX) {
                            drawPath(layer.path, borderColor, style = borderStroke)
                        }
                    }
                    atlasRender.coasts.forEach { layer ->
                        translate(left = layer.shiftX) {
                            drawPath(
                                path = layer.path,
                                color = MvColors.Parchment.copy(alpha = 0.34f),
                                style = coastHaloStroke,
                            )
                            drawPath(
                                path = layer.path,
                                color = MvColors.AtlasCoast,
                                style = coastStroke,
                            )
                        }
                    }
                }
            } else {
                LANDMASSES.forEach { landmass ->
                    val path = Path()
                    landmass.points.forEachIndexed { index, point ->
                        val projected = screen(project(point.longitude, point.latitude, width, height))
                        if (index == 0) {
                            path.moveTo(projected.x, projected.y)
                        } else {
                            path.lineTo(projected.x, projected.y)
                        }
                    }
                    path.close()
                    drawPath(path, MvColors.Land)
                    drawPath(
                        path = path,
                        color = MvColors.LandLine,
                        style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round),
                    )
                }
            }

            // Planned route geometry is computed before the labels: markers and
            // the messenger reserve their space so labels never cover them.
            fun routeScreenAt(routeProgress: Float): Offset {
                val point = route.positionAt(routeProgress)
                return screen(
                    project(
                        point.longitude + routeShift,
                        point.latitude,
                        width,
                        height,
                    ),
                )
            }

            val routeScreen = route.points.map {
                screen(project(it.longitude + routeShift, it.latitude, width, height))
            }
            val (travelledPoints, remainingPoints) = route.splitAt(progress)
            val travelledScreen = travelledPoints.map {
                screen(project(it.longitude + routeShift, it.latitude, width, height))
            }
            val remainingScreen = remainingPoints.map {
                screen(project(it.longitude + routeShift, it.latitude, width, height))
            }

            fun polylinePath(points: List<Offset>): Path = Path().apply {
                if (points.isEmpty()) return@apply
                moveTo(points.first().x, points.first().y)
                for (index in 1 until points.size) {
                    lineTo(points[index].x, points[index].y)
                }
            }

            val remainingPath = polylinePath(remainingScreen)
            val travelledPath = polylinePath(travelledScreen)
            val seamShift = width * camera.zoom
            val minRouteX = routeScreen.minOf { it.x }
            val maxRouteX = routeScreen.maxOf { it.x }
            val start = routeScreen.first()
            val destination = routeScreen.last()
            val waypointAnchors = route.waypoints.map { waypoint ->
                waypoint to screen(
                    project(
                        waypoint.place.longitude + routeShift,
                        waypoint.place.latitude,
                        width,
                        height,
                    ),
                )
            }

            fun forEachScreenCopy(point: Offset, block: (Offset) -> Unit) {
                block(point)
                if (point.x > width) block(point - Offset(seamShift, 0f))
                if (point.x < 0f) block(point + Offset(seamShift, 0f))
            }

            fun visibleCopy(point: Offset): Offset? {
                if (point.x in 0f..width && point.y in 0f..height) return point
                val west = point - Offset(seamShift, 0f)
                if (west.x in 0f..width && west.y in 0f..height) return west
                val east = point + Offset(seamShift, 0f)
                if (east.x in 0f..width && east.y in 0f..height) return east
                return null
            }

            val labelInset = 4.dp.toPx()
            val labelPadX = 5.dp.toPx()
            val labelPadY = 2.dp.toPx()
            val placer = LabelPlacer(
                width = width,
                height = height,
                inset = labelInset,
                overlapPadding = 2.dp.toPx(),
            )
            val markerBoxRadius = 8.dp.toPx()
            fun reserveMarker(point: Offset) {
                placer.reserve(
                    Rect(
                        point.x - markerBoxRadius,
                        point.y - markerBoxRadius,
                        point.x + markerBoxRadius,
                        point.y + markerBoxRadius,
                    ),
                )
            }

            if (interactive) {
                // Keep the status chip and the zoom/focus/reset controls clear of
                // labels. The chip is drawn by the journey screen above the map.
                placer.reserve(
                    Rect(0f, 0f, 110.dp.toPx(), 50.dp.toPx()),
                )
                placer.reserve(
                    Rect(
                        width - 108.dp.toPx(),
                        height - 236.dp.toPx(),
                        width,
                        height,
                    ),
                )
            }
            if (showLegend) {
                // Reserve bottom-left for the travelled / remaining route legend.
                placer.reserve(
                    Rect(
                        0f,
                        height - 48.dp.toPx(),
                        188.dp.toPx(),
                        height,
                    ),
                )
            }
            if (showCompass) {
                placer.reserve(Rect(width - 58.dp.toPx(), 0f, width, 58.dp.toPx()))
            }
            forEachScreenCopy(start) { reserveMarker(it) }
            forEachScreenCopy(destination) { reserveMarker(it) }
            waypointAnchors.forEach { (_, point) ->
                forEachScreenCopy(point) { reserveMarker(it) }
            }

            /** Keep labels off the journey line itself. */
            fun reserveRoute(points: List<Offset>, shiftX: Float) {
                if (points.size < 2) return
                val sampleStep = 9.dp.toPx()
                val radius = 2.5.dp.toPx()
                var previous = points.first() + Offset(shiftX, 0f)
                points.drop(1).forEach { raw ->
                    val current = raw + Offset(shiftX, 0f)
                    val dx = current.x - previous.x
                    val dy = current.y - previous.y
                    val length = sqrt(dx * dx + dy * dy)
                    val steps = (length / sampleStep).toInt().coerceAtLeast(1)
                    for (step in 0..steps) {
                        val fraction = step.toFloat() / steps
                        val point = Offset(
                            previous.x + dx * fraction,
                            previous.y + dy * fraction,
                        )
                        if (point.x in -radius..(width + radius) &&
                            point.y in -radius..(height + radius)
                        ) {
                            placer.reserve(
                                Rect(
                                    point.x - radius,
                                    point.y - radius,
                                    point.x + radius,
                                    point.y + radius,
                                ),
                            )
                        }
                    }
                    previous = current
                }
            }
            reserveRoute(routeScreen, 0f)
            if (maxRouteX > width) reserveRoute(routeScreen, -seamShift)
            if (minRouteX < 0f) reserveRoute(routeScreen, seamShift)

            val messenger = routeScreenAt(progress)
            val before = routeScreenAt((progress - 0.004f).coerceAtLeast(0f))
            val after = routeScreenAt((progress + 0.004f).coerceAtMost(1f))
            fun nearestCopy(point: Offset, anchor: Offset): Offset {
                var adjusted = point
                if (adjusted.x - anchor.x > seamShift / 2f) adjusted -= Offset(seamShift, 0f)
                if (adjusted.x - anchor.x < -seamShift / 2f) adjusted += Offset(seamShift, 0f)
                return adjusted
            }

            /** Reserve a label-free halo around each visible messenger copy. */
            fun reserveMessenger(point: Offset) {
                if (point.x in -24f..(width + 24f) &&
                    point.y in -24f..(height + 24f)
                ) {
                    val radius = 14.dp.toPx()
                    placer.reserve(
                        Rect(
                            point.x - radius,
                            point.y - radius,
                            point.x + radius,
                            point.y + radius,
                        ),
                    )
                }
            }
            reserveMessenger(messenger)
            if (messenger.x > width) reserveMessenger(messenger - Offset(seamShift, 0f))
            if (messenger.x < 0f) reserveMessenger(messenger + Offset(seamShift, 0f))

            val cityLabels = mutableListOf<Triple<TextLayoutResult, Rect, Color>>()

            fun placeCityLabel(
                text: String,
                style: TextStyle,
                anchor: Offset,
                plate: Color,
                gap: Float,
                maxClamp: Float,
            ) {
                val layout = textMeasurer.measure(text = text, style = style)
                val size = Size(
                    width = layout.size.width + labelPadX * 2f,
                    height = layout.size.height + labelPadY * 2f,
                )
                val box = placer.place(
                    anchor = anchor,
                    size = size,
                    gap = gap,
                    sides = listOf(
                        LabelSide.ABOVE,
                        LabelSide.BELOW,
                        LabelSide.RIGHT,
                        LabelSide.LEFT,
                        LabelSide.ABOVE_RIGHT,
                        LabelSide.ABOVE_LEFT,
                        LabelSide.BELOW_RIGHT,
                        LabelSide.BELOW_LEFT,
                    ),
                    maxClamp = maxClamp,
                ) ?: return
                cityLabels += Triple(layout, box, plate)
            }

            // Cities take priority over country names. Place them first, then
            // draw them after the route so their paper plates stay readable.
            if (showLabels) {
                visibleCopy(start)?.let { point ->
                    placeCityLabel(
                        text = letter.origin.name,
                        style = labelStyle,
                        anchor = point,
                        plate = MvColors.SeaDeep.copy(alpha = 0.82f),
                        gap = 20.dp.toPx(),
                        maxClamp = 30.dp.toPx(),
                    )
                }
                visibleCopy(destination)?.let { point ->
                    placeCityLabel(
                        text = letter.destination.name,
                        style = labelStyle,
                        anchor = point,
                        plate = MvColors.SeaDeep.copy(alpha = 0.82f),
                        gap = 20.dp.toPx(),
                        maxClamp = 30.dp.toPx(),
                    )
                }

                // Label the messenger's current location while in transit.
                currentPositionLabel(letter, route, progress, nowEpochMillis)?.let { posText ->
                    visibleCopy(messenger)?.let { point ->
                        placeCityLabel(
                            text = posText,
                            style = labelStyle,
                            anchor = point,
                            plate = MvColors.Terracotta.copy(alpha = 0.90f),
                            gap = 16.dp.toPx(),
                            maxClamp = 24.dp.toPx(),
                        )
                    }
                }

                val waypointLimit = waypointRankLimit(camera.zoom)
                if (waypointLimit > 0) {
                    waypointAnchors
                        .sortedBy { (waypoint, _) -> waypoint.place.rank }
                        .forEach { (waypoint, basePoint) ->
                            if (waypoint.place.rank > waypointLimit) return@forEach
                            val point = visibleCopy(basePoint) ?: return@forEach
                            placeCityLabel(
                                text = waypoint.place.name,
                                style = waypointLabelStyle,
                                anchor = point,
                                plate = MvColors.Paper.copy(alpha = 0.86f),
                                gap = 12.dp.toPx(),
                                maxClamp = 24.dp.toPx(),
                            )
                        }
                }
            }

            // Country names are drawn under the route: they explain the
            // geography without competing with the journey line.
            if (showLabels && atlas.countries.isNotEmpty()) {
                val plan = countryLabelPlan(camera.zoom)
                val style = if (camera.zoom >= 3.8f) {
                    countryLabelStyle.copy(fontSize = 10.sp)
                } else {
                    countryLabelStyle
                }
                var placed = 0
                val countryPad = 2.dp.toPx()
                atlas.countries
                    .asSequence()
                    .filter { country ->
                        country.labelRank <= plan.rankLimit &&
                            country.areaDegrees >= plan.minAreaDegrees
                    }
                    .sortedWith(
                        compareBy<AtlasCountry>(
                            { it.labelRank },
                            { -it.areaDegrees },
                        ),
                    )
                    .forEach { country ->
                        if (placed >= plan.maxLabels) return@forEach
                        val anchor = screen(
                            project(
                                country.labelLongitude,
                                country.labelLatitude,
                                width,
                                height,
                            ),
                        )
                        if (anchor.x < 0f || anchor.x > width ||
                            anchor.y < 0f || anchor.y > height
                        ) {
                            return@forEach
                        }
                        val layout = textMeasurer.measure(
                            text = atlasLabelName(country.name).uppercase(),
                            style = style,
                        )
                        val box = placer.place(
                            anchor = anchor,
                            size = Size(
                                width = layout.size.width + countryPad * 2f,
                                height = layout.size.height + countryPad * 2f,
                            ),
                            gap = 3.dp.toPx(),
                            sides = listOf(
                                LabelSide.CENTER,
                                LabelSide.ABOVE,
                                LabelSide.BELOW,
                                LabelSide.RIGHT,
                                LabelSide.LEFT,
                            ),
                            maxClamp = 7.dp.toPx(),
                        ) ?: return@forEach
                        drawRoundRect(
                            color = MvColors.Paper.copy(alpha = 0.56f),
                            topLeft = box.topLeft,
                            size = box.size,
                            cornerRadius = CornerRadius(3.dp.toPx()),
                        )
                        drawText(
                            layout,
                            topLeft = Offset(
                                box.left + countryPad,
                                box.top + countryPad,
                            ),
                        )
                        placed += 1
                    }
            }

            // The route gets a parchment halo so it stays legible over busy
            // borders and coastlines without hiding the geography underneath.
            fun drawRouteCopies(shiftX: Float) {
                translate(left = shiftX) {
                    drawPath(
                        path = remainingPath,
                        color = MvColors.Parchment.copy(alpha = 0.52f),
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawPath(
                        path = remainingPath,
                        color = MvColors.Gold.copy(alpha = 0.92f),
                        style = Stroke(
                            width = 2.4.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(6.dp.toPx(), 5.dp.toPx()),
                            ),
                        ),
                    )
                    drawPath(
                        path = travelledPath,
                        color = MvColors.Parchment.copy(alpha = 0.62f),
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawPath(
                        path = travelledPath,
                        color = MvColors.Terracotta,
                        style = Stroke(width = 3.4.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            drawRouteCopies(0f)
            if (maxRouteX > width) drawRouteCopies(-seamShift)
            if (minRouteX < 0f) drawRouteCopies(seamShift)

            // City markers stay a constant size so they remain easy to see.
            fun drawCityMarker(point: Offset, color: Color) {
                if (point.x < -24f || point.x > width + 24f ||
                    point.y < -24f || point.y > height + 24f
                ) {
                    return
                }
                drawCircle(
                    color = MvColors.SeaDeep.copy(alpha = 0.22f),
                    radius = 9.dp.toPx(),
                    center = point,
                )
                drawCircle(MvColors.Paper, radius = 6.dp.toPx(), center = point)
                drawCircle(
                    color = color,
                    radius = 6.dp.toPx(),
                    center = point,
                    style = Stroke(width = 2.4.dp.toPx()),
                )
                drawCircle(color, radius = 2.dp.toPx(), center = point)
            }

            // Intermediate stops are small, quiet dots. Their names appear at
            // medium zoom and increase in number as the camera closes in.
            if (camera.zoom >= 1.7f) {
                waypointAnchors.forEach { (_, point) ->
                    forEachScreenCopy(point) { copy ->
                        if (copy.x < 0f || copy.x > width ||
                            copy.y < 0f || copy.y > height
                        ) {
                            return@forEachScreenCopy
                        }
                        drawCircle(
                            color = MvColors.Paper,
                            radius = 3.2.dp.toPx(),
                            center = copy,
                        )
                        drawCircle(
                            color = MvColors.SeaDeep.copy(alpha = 0.86f),
                            radius = 1.9.dp.toPx(),
                            center = copy,
                        )
                    }
                }
            }

            forEachScreenCopy(start) { drawCityMarker(it, MvColors.Terracotta) }
            forEachScreenCopy(destination) { drawCityMarker(it, MvColors.Gold) }

            // City labels sit above the route on small parchment plates.
            cityLabels.forEach { (layout, box, plate) ->
                drawRoundRect(
                    color = plate,
                    topLeft = box.topLeft,
                    size = box.size,
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
                drawText(
                    layout,
                    topLeft = Offset(box.left + labelPadX, box.top + labelPadY),
                )
            }

            // Messenger
            val tangent = nearestCopy(after, messenger) - nearestCopy(before, messenger)
            val angle = atan2(tangent.y, tangent.x) * 180f / PI.toFloat()

            fun drawMessenger(point: Offset) {
                drawCircle(
                    color = MvColors.Terracotta.copy(alpha = 0.16f * pulse),
                    radius = 16.dp.toPx() * pulse,
                    center = point,
                )
                drawCircle(
                    color = MvColors.Paper,
                    radius = 8.dp.toPx(),
                    center = point,
                )
                drawCircle(
                    color = MvColors.Terracotta,
                    radius = 6.dp.toPx(),
                    center = point,
                )
                rotate(degrees = angle, pivot = point) {
                    val plane = Path().apply {
                        moveTo(point.x + 6.dp.toPx(), point.y)
                        lineTo(point.x - 4.dp.toPx(), point.y - 3.dp.toPx())
                        lineTo(point.x - 4.dp.toPx(), point.y + 3.dp.toPx())
                        close()
                    }
                    drawPath(plane, MvColors.Cream)
                }
            }

            if (messenger.x in -24f..(width + 24f) &&
                messenger.y in -24f..(height + 24f)
            ) {
                drawMessenger(messenger)
            }
            if (messenger.x > width) drawMessenger(messenger - Offset(seamShift, 0f))
            if (messenger.x < 0f) drawMessenger(messenger + Offset(seamShift, 0f))

            if (showCompass) {
                drawCompassRose(
                    center = Offset(width - 30.dp.toPx(), 30.dp.toPx()),
                    radius = 16.dp.toPx(),
                )
            }
        }

        if (interactive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(viewport) {
                        detectTransformGestures { centroid, panChange, zoomChange, _ ->
                            cameraAnimJob?.cancel()
                            camera = camera
                                .zoomedBy(zoomChange, centroid, viewport)
                                .pannedBy(panChange, viewport)
                        }
                    }
                    .pointerInput(viewport, route, routeShift) {
                        detectTapGestures(
                            onDoubleTap = { tapOffset ->
                                val target = if (camera.zoom < MapCamera.MAX_ZOOM - 0.25f) {
                                    camera.zoomedBy(1.8f, tapOffset, viewport)
                                } else {
                                    fitCameraForRoute(
                                        route = route,
                                        longitudeShift = routeShift,
                                        viewport = viewport,
                                        paddingPx = routePaddingPx,
                                    )
                                }
                                animateCameraTo(target)
                            },
                        )
                    }
                    .pointerInput(viewport) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.type != PointerEventType.Scroll) continue
                                val change = event.changes.firstOrNull() ?: continue
                                val scroll = change.scrollDelta.y
                                if (scroll == 0f) continue
                                cameraAnimJob?.cancel()
                                val factor = if (scroll < 0f) 1.12f else 1f / 1.12f
                                camera = camera.zoomedBy(factor, change.position, viewport)
                                change.consume()
                            }
                        }
                    },
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val viewportCentre = Offset(viewport.width / 2f, viewport.height / 2f)
                Surface(
                    modifier = Modifier.testTag("map-zoom-indicator"),
                    shape = RoundedCornerShape(50),
                    color = MvColors.Paper.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MvColors.Sand),
                ) {
                    Text(
                        text = formatZoomLabel(camera.zoom),
                        style = MaterialTheme.typography.labelSmall,
                        color = MvColors.InkSoft,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                MapControlButton(
                    label = "+",
                    description = "Zoom in",
                    enabled = camera.zoom < MapCamera.MAX_ZOOM - 0.01f,
                    testTag = "map-zoom-in",
                ) {
                    animateCameraTo(camera.zoomedBy(1.35f, viewportCentre, viewport))
                }
                MapControlButton(
                    label = "−",
                    description = "Zoom out",
                    enabled = camera.zoom > MapCamera.MIN_ZOOM + 0.01f,
                    testTag = "map-zoom-out",
                ) {
                    animateCameraTo(camera.zoomedBy(1f / 1.35f, viewportCentre, viewport))
                }
                MapControlButton(
                    label = "Route",
                    description = "Focus on the letter's route",
                    enabled = viewport.width > 0f && viewport.height > 0f,
                    testTag = "map-focus-route",
                ) {
                    animateCameraTo(
                        fitCameraForRoute(
                            route = route,
                            longitudeShift = routeShift,
                            viewport = viewport,
                            paddingPx = routePaddingPx,
                        ),
                    )
                }
                MapControlButton(
                    label = "Reset",
                    description = "Reset the map to the full view",
                    enabled = camera.zoom > MapCamera.MIN_ZOOM + 0.01f ||
                        abs(camera.pan.x) > 0.5f || abs(camera.pan.y) > 0.5f,
                    testTag = "map-reset",
                ) {
                    animateCameraTo(MapCamera())
                }
            }
        }

        if (showLegend) {
            RouteLegend(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
            )
        }
    }
}

@Composable
private fun RouteLegend(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .testTag("map-route-legend")
            .semantics { contentDescription = "Route legend: solid line travelled, dashed line to come" },
        shape = RoundedCornerShape(50),
        color = MvColors.Paper.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MvColors.Sand),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(
                    modifier = Modifier
                        .width(16.dp)
                        .height(6.dp),
                ) {
                    val y = size.height / 2f
                    drawLine(
                        color = MvColors.Terracotta,
                        start = Offset(1.dp.toPx(), y),
                        end = Offset(size.width - 1.dp.toPx(), y),
                        strokeWidth = 2.8.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                Text(
                    text = "Travelled",
                    style = MaterialTheme.typography.labelSmall,
                    color = MvColors.Ink,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(
                    modifier = Modifier
                        .width(16.dp)
                        .height(6.dp),
                ) {
                    val y = size.height / 2f
                    drawLine(
                        color = MvColors.Gold,
                        start = Offset(1.dp.toPx(), y),
                        end = Offset(size.width - 1.dp.toPx(), y),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(4.dp.toPx(), 3.dp.toPx()),
                        ),
                    )
                }
                Text(
                    text = "To come",
                    style = MaterialTheme.typography.labelSmall,
                    color = MvColors.Ink,
                )
            }
        }
    }
}

@Composable
private fun MapControlButton(
    label: String,
    description: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val isTextLabel = label.length > 1
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .height(36.dp)
            .widthIn(min = 36.dp)
            .testTag(testTag)
            .semantics { contentDescription = description },
        shape = RoundedCornerShape(50),
        color = MvColors.Paper.copy(alpha = if (enabled) 0.94f else 0.58f),
        border = BorderStroke(1.dp, MvColors.Sand),
        shadowElevation = 2.dp,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = if (isTextLabel) 11.dp else 0.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = if (isTextLabel) {
                    MaterialTheme.typography.labelSmall
                } else {
                    MaterialTheme.typography.titleMedium
                },
                color = if (enabled) MvColors.Ink else MvColors.InkSoft.copy(alpha = 0.6f),
            )
        }
    }
}

private fun DrawScope.drawCompassRose(center: Offset, radius: Float) {
    val color = MvColors.Cream.copy(alpha = 0.5f)
    drawCircle(color, radius, center, style = Stroke(width = 1.dp.toPx()))
    drawCircle(color, radius * 0.62f, center, style = Stroke(width = 0.8.dp.toPx()))

    val long = radius * 0.92f
    val short = radius * 0.34f
    drawLine(
        color,
        Offset(center.x, center.y - long),
        Offset(center.x, center.y + long),
        strokeWidth = 0.9.dp.toPx(),
    )
    drawLine(
        color,
        Offset(center.x - long, center.y),
        Offset(center.x + long, center.y),
        strokeWidth = 0.9.dp.toPx(),
    )
    drawLine(
        color,
        Offset(center.x - short, center.y - short),
        Offset(center.x + short, center.y + short),
        strokeWidth = 0.7.dp.toPx(),
    )
    drawLine(
        color,
        Offset(center.x + short, center.y - short),
        Offset(center.x - short, center.y + short),
        strokeWidth = 0.7.dp.toPx(),
    )
}
