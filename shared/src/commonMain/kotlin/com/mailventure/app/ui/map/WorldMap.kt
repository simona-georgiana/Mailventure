package com.mailventure.app.ui.map

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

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
    )
}

/**
 * A country outline projected into zoom-independent atlas coordinates.
 *
 * The camera is applied at draw time with a canvas transform, so this list can
 * be reused for as long as the viewport size and the atlas data stay the same.
 * That keeps the messenger animation from re-tessellating thousands of
 * coastline points on every frame.
 */
private class AtlasPath(
    val path: Path,
    val tone: Color,
    val minLongitude: Double,
    val maxLongitude: Double,
)

private fun buildAtlasPaths(
    atlas: List<AtlasCountry>,
    viewport: Size,
): List<AtlasPath> {
    if (viewport.width <= 0f || viewport.height <= 0f) return emptyList()
    return atlas.map { country ->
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
        val tone = when (((country.name.hashCode() % 3) + 3) % 3) {
            0 -> MvColors.Land
            1 -> lerp(MvColors.Land, MvColors.PaperDeep, 0.18f)
            else -> lerp(MvColors.Land, MvColors.Sand, 0.16f)
        }
        AtlasPath(
            path = path,
            tone = tone,
            minLongitude = country.minLongitude,
            maxLongitude = country.maxLongitude,
        )
    }
}

@Composable
fun WorldMap(
    letter: Letter,
    nowEpochMillis: Long,
    modifier: Modifier = Modifier,
    interactive: Boolean = false,
    showLabels: Boolean = true,
    showCompass: Boolean = true,
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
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
        color = MvColors.Ink.copy(alpha = 0.48f),
        fontSize = 9.sp,
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.7.sp,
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
    val routePaddingPx = with(density) { 36.dp.toPx() }

    var viewport by remember { mutableStateOf(Size.Zero) }
    var camera by remember(letter.id) { mutableStateOf(MapCamera()) }
    var autoFocused by remember(letter.id) { mutableStateOf(false) }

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

    // Country outlines are expensive to project, so cache them per viewport.
    // The camera is applied as a draw-time transform, which lets the animation
    // reuse this cache for every frame while zooming and panning stay correct.
    val atlasPaths = remember(atlas, viewport) {
        buildAtlasPaths(atlas, viewport)
    }

    LaunchedEffect(letter.id, viewport, interactive, route, routeShift) {
        if (viewport.width > 0f && viewport.height > 0f) {
            if (interactive && !autoFocused) {
                camera = fitCameraForRoute(route, routeShift, viewport, routePaddingPx)
                autoFocused = true
            } else {
                camera = camera.clamped(viewport)
            }
        }
    }

    val pulse by rememberInfiniteTransition(label = "messenger-pulse").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "messenger-pulse-alpha",
    )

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

            // Land: real Natural Earth country outlines when available, with
            // the old hand-drawn continents as a tiny fallback while loading.
            // Cached paths live in zoom-independent atlas coordinates and are
            // transformed by the camera at draw time, so the 60 fps messenger
            // animation never re-tessellates thousands of coastline points.
            if (atlasPaths.isNotEmpty()) {
                val countryStroke = Stroke(
                    width = 0.9.dp.toPx() / activeCamera.zoom,
                    join = StrokeJoin.Round,
                )
                val borderColor = MvColors.LandLine.copy(alpha = 0.9f)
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
                    atlasPaths.forEach { country ->
                        drawPath(country.path, country.tone)
                        drawPath(country.path, borderColor, style = countryStroke)
                        // Unwrapped rings can cross the antimeridian; draw
                        // their other copy so Russia, Fiji and Antarctica stay
                        // whole. The shift is one world width inside the
                        // camera transform, matching `width * zoom` on screen.
                        if (country.maxLongitude > 180.0) {
                            translate(left = -width) {
                                drawPath(country.path, country.tone)
                                drawPath(country.path, borderColor, style = countryStroke)
                            }
                        }
                        if (country.minLongitude < -180.0) {
                            translate(left = width) {
                                drawPath(country.path, country.tone)
                                drawPath(country.path, borderColor, style = countryStroke)
                            }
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

            // Country names appear only once the camera is close enough to
            // make them useful, and are skipped when they would overlap.
            if (showLabels && atlas.isNotEmpty()) {
                val rankLimit = when {
                    camera.zoom >= 3.2f -> 10
                    camera.zoom >= 2.4f -> 6
                    camera.zoom >= 1.7f -> 4
                    camera.zoom >= 1.25f -> 2
                    else -> 0
                }
                if (rankLimit > 0) {
                    val occupied = mutableListOf<Rect>()
                    atlas.asSequence()
                        .filter { it.labelRank <= rankLimit }
                        .sortedBy { it.labelRank }
                        .forEach { country ->
                            val point = screen(
                                project(
                                    country.labelLongitude,
                                    country.labelLatitude,
                                    width,
                                    height,
                                ),
                            )
                            if (point.x < 0f || point.x > width ||
                                point.y < 0f || point.y > height
                            ) {
                                return@forEach
                            }
                            val layout = textMeasurer.measure(
                                text = country.name.uppercase(),
                                style = countryLabelStyle,
                            )
                            val labelWidth = layout.size.width.toFloat()
                            val labelHeight = layout.size.height.toFloat()
                            val inset = 4.dp.toPx()
                            val maxX = (width - labelWidth - inset).coerceAtLeast(inset)
                            val maxY = (height - labelHeight - inset).coerceAtLeast(inset)
                            val x = (point.x - labelWidth / 2f).coerceIn(inset, maxX)
                            val y = (point.y - labelHeight / 2f).coerceIn(inset, maxY)
                            val box = Rect(x, y, x + labelWidth, y + labelHeight)
                            if (occupied.any { it.overlaps(box) }) return@forEach
                            occupied += box
                            drawText(layout, topLeft = Offset(x, y))
                        }
                }
            }

            // Planned route: a real great-circle polyline through intermediate
            // places, split at the current progress.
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

            fun drawRouteCopies(shiftX: Float) {
                translate(left = shiftX) {
                    drawPath(
                        path = remainingPath,
                        color = MvColors.Gold.copy(alpha = 0.55f),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(6.dp.toPx(), 5.dp.toPx()),
                            ),
                        ),
                    )
                    drawPath(
                        path = travelledPath,
                        color = MvColors.Terracotta,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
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
                drawCircle(MvColors.Paper, radius = 5.dp.toPx(), center = point)
                drawCircle(
                    color = color,
                    radius = 5.dp.toPx(),
                    center = point,
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawCircle(color, radius = 1.6.dp.toPx(), center = point)
            }

            fun forEachScreenCopy(point: Offset, block: (Offset) -> Unit) {
                block(point)
                if (point.x > width) block(point - Offset(seamShift, 0f))
                if (point.x < 0f) block(point + Offset(seamShift, 0f))
            }

            // Intermediate stops are small, quiet dots with names at close zoom.
            if (showLabels && camera.zoom >= 2.2f) {
                val occupied = mutableListOf<Rect>()
                route.waypoints.forEach { waypoint ->
                    val point = screen(
                        project(
                            waypoint.place.longitude + routeShift,
                            waypoint.place.latitude,
                            width,
                            height,
                        ),
                    )
                    forEachScreenCopy(point) { copy ->
                        if (copy.x < 0f || copy.x > width ||
                            copy.y < 0f || copy.y > height
                        ) {
                            return@forEachScreenCopy
                        }
                        drawCircle(
                            color = MvColors.Paper,
                            radius = 3.dp.toPx(),
                            center = copy,
                        )
                        drawCircle(
                            color = MvColors.SeaDeep.copy(alpha = 0.78f),
                            radius = 1.8.dp.toPx(),
                            center = copy,
                        )
                        val layout = textMeasurer.measure(
                            text = waypoint.place.name,
                            style = waypointLabelStyle,
                        )
                        val labelWidth = layout.size.width.toFloat()
                        val labelHeight = layout.size.height.toFloat()
                        var x = copy.x + 5.dp.toPx()
                        if (x + labelWidth > width - 4.dp.toPx()) {
                            x = copy.x - labelWidth - 5.dp.toPx()
                        }
                        val inset = 4.dp.toPx()
                        val maxX = (width - labelWidth - inset).coerceAtLeast(inset)
                        val maxY = (height - labelHeight - inset).coerceAtLeast(inset)
                        x = x.coerceIn(inset, maxX)
                        val y = (copy.y - labelHeight / 2f).coerceIn(inset, maxY)
                        val box = Rect(x, y, x + labelWidth, y + labelHeight)
                        if (occupied.any { it.overlaps(box) }) return@forEachScreenCopy
                        occupied += box
                        drawText(layout, topLeft = Offset(x, y))
                    }
                }
            }

            val start = routeScreen.first()
            val destination = routeScreen.last()
            forEachScreenCopy(start) { drawCityMarker(it, MvColors.Terracotta) }
            forEachScreenCopy(destination) { drawCityMarker(it, MvColors.Gold) }

            if (showLabels) {
                listOf(
                    letter.origin.name to start,
                    letter.destination.name to destination,
                ).forEach { (name, basePoint) ->
                    val layout = textMeasurer.measure(text = name, style = labelStyle)
                    val labelWidth = layout.size.width.toFloat()
                    val labelHeight = layout.size.height.toFloat()
                    forEachScreenCopy(basePoint) { point ->
                        if (point.x < 0f || point.x > width ||
                            point.y < 0f || point.y > height
                        ) {
                            return@forEachScreenCopy
                        }
                        val maxX = (width - labelWidth - 4.dp.toPx())
                            .coerceAtLeast(4.dp.toPx())
                        val maxY = (height - labelHeight - 4.dp.toPx())
                            .coerceAtLeast(4.dp.toPx())
                        val x = (point.x - labelWidth / 2f)
                            .coerceIn(4.dp.toPx(), maxX)
                        val y = (point.y - 18.dp.toPx())
                            .coerceIn(4.dp.toPx(), maxY)
                        drawText(layout, topLeft = Offset(x, y))
                    }
                }
            }

            // Messenger
            val messenger = routeScreenAt(progress)
            val before = routeScreenAt((progress - 0.004f).coerceAtLeast(0f))
            val after = routeScreenAt((progress + 0.004f).coerceAtMost(1f))
            fun nearestCopy(point: Offset, anchor: Offset): Offset {
                var adjusted = point
                if (adjusted.x - anchor.x > seamShift / 2f) adjusted -= Offset(seamShift, 0f)
                if (adjusted.x - anchor.x < -seamShift / 2f) adjusted += Offset(seamShift, 0f)
                return adjusted
            }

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
                            camera = camera
                                .zoomedBy(zoomChange, centroid, viewport)
                                .pannedBy(panChange, viewport)
                        }
                    }
                    .pointerInput(viewport) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.type != PointerEventType.Scroll) continue
                                val change = event.changes.firstOrNull() ?: continue
                                val scroll = change.scrollDelta.y
                                if (scroll == 0f) continue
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
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val viewportCentre = Offset(viewport.width / 2f, viewport.height / 2f)
                MapControlButton(
                    label = "+",
                    description = "Zoom in",
                    enabled = camera.zoom < MapCamera.MAX_ZOOM - 0.01f,
                    testTag = "map-zoom-in",
                ) {
                    camera = camera.zoomedBy(1.35f, viewportCentre, viewport)
                }
                MapControlButton(
                    label = "−",
                    description = "Zoom out",
                    enabled = camera.zoom > MapCamera.MIN_ZOOM + 0.01f,
                    testTag = "map-zoom-out",
                ) {
                    camera = camera.zoomedBy(1f / 1.35f, viewportCentre, viewport)
                }
                MapControlButton(
                    label = "Reset",
                    description = "Reset the map to the full view",
                    enabled = camera.zoom > MapCamera.MIN_ZOOM + 0.01f ||
                        abs(camera.pan.x) > 0.5f || abs(camera.pan.y) > 0.5f,
                    testTag = "map-reset",
                ) {
                    camera = MapCamera()
                }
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
    val isReset = label == "Reset"
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .height(40.dp)
            .widthIn(min = 40.dp)
            .testTag(testTag)
            .semantics { contentDescription = description },
        shape = RoundedCornerShape(50),
        color = MvColors.Paper.copy(alpha = if (enabled) 0.94f else 0.58f),
        border = BorderStroke(1.dp, MvColors.Sand),
        shadowElevation = 2.dp,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = if (isReset) 12.dp else 0.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = if (isReset) {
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
