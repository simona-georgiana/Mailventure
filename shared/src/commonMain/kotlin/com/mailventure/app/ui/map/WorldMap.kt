package com.mailventure.app.ui.map

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mailventure.app.design.MvColors
import com.mailventure.app.model.Letter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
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

private fun quadraticPoint(
    start: Offset,
    control: Offset,
    end: Offset,
    t: Float,
): Offset {
    val mt = 1f - t
    return Offset(
        x = mt * mt * start.x + 2f * mt * t * control.x + t * t * end.x,
        y = mt * mt * start.y + 2f * mt * t * control.y + t * t * end.y,
    )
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
    val progress = letter.progressAt(nowEpochMillis)
    val textMeasurer = rememberTextMeasurer()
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

    var zoom by remember { mutableStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    val pulse by rememberInfiniteTransition(label = "messenger-pulse").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "messenger-pulse-alpha",
    )

    Box(modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = pan.x
                    translationY = pan.y
                },
        ) {
            val width = size.width
            val height = size.height
            val stroke = 1.dp.toPx()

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
                drawLine(gridColor, Offset(x, 0f), Offset(x, height), stroke)
                longitude += 30.0
            }
            var latitude = -60.0
            while (latitude < 90.0) {
                val y = ((90.0 - latitude) / 180.0 * height).toFloat()
                drawLine(gridColor, Offset(0f, y), Offset(width, y), stroke)
                latitude += 30.0
            }

            // Land
            LANDMASSES.forEach { landmass ->
                val path = Path()
                landmass.points.forEachIndexed { index, point ->
                    val projected = project(point.longitude, point.latitude, width, height)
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

            val start = project(
                letter.origin.longitude,
                letter.origin.latitude,
                width,
                height,
            )
            val destination = project(
                letter.destination.longitude,
                letter.destination.latitude,
                width,
                height,
            )

            var routeEnd = destination
            if (abs(routeEnd.x - start.x) > width / 2f) {
                routeEnd = Offset(
                    x = if (routeEnd.x > start.x) routeEnd.x - width else routeEnd.x + width,
                    y = routeEnd.y,
                )
            }

            val mid = Offset(
                x = (start.x + routeEnd.x) / 2f,
                y = (start.y + routeEnd.y) / 2f,
            )
            val dx = routeEnd.x - start.x
            val dy = routeEnd.y - start.y
            val length = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
            val normal = Offset(-dy / length, dx / length)
            val curve = length * 0.16f
            val control = Offset(
                x = mid.x + normal.x * curve,
                y = mid.y + normal.y * curve,
            )

            fun drawCurve(
                curveStart: Offset,
                curveControl: Offset,
                curveEnd: Offset,
            ) {
                val remaining = Path()
                val travelled = Path()
                val steps = 64
                for (index in 0..steps) {
                    val t = index / steps.toFloat()
                    val point = quadraticPoint(curveStart, curveControl, curveEnd, t)
                    if (index == 0) {
                        remaining.moveTo(point.x, point.y)
                        travelled.moveTo(point.x, point.y)
                    } else {
                        remaining.lineTo(point.x, point.y)
                        if (t <= progress) travelled.lineTo(point.x, point.y)
                    }
                }

                drawPath(
                    path = remaining,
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
                    path = travelled,
                    color = MvColors.Terracotta,
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    ),
                )
            }

            drawCurve(start, control, routeEnd)
            if (routeEnd.x < 0f || routeEnd.x > width) {
                val shift = if (routeEnd.x < 0f) width else -width
                drawCurve(
                    curveStart = start + Offset(shift, 0f),
                    curveControl = control + Offset(shift, 0f),
                    curveEnd = routeEnd + Offset(shift, 0f),
                )
            }

            // City markers
            fun drawCityMarker(point: Offset, color: Color) {
                drawCircle(MvColors.Paper, radius = 5.dp.toPx(), center = point)
                drawCircle(
                    color = color,
                    radius = 5.dp.toPx(),
                    center = point,
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawCircle(color, radius = 1.6.dp.toPx(), center = point)
            }

            drawCityMarker(start, MvColors.Terracotta)
            drawCityMarker(destination, MvColors.Gold)

            if (showLabels) {
                listOf(
                    letter.origin.name to start,
                    letter.destination.name to destination,
                ).forEach { (name, point) ->
                    val layout = textMeasurer.measure(text = name, style = labelStyle)
                    val labelWidth = layout.size.width.toFloat()
                    val x = (point.x - labelWidth / 2f)
                        .coerceIn(4.dp.toPx(), width - labelWidth - 4.dp.toPx())
                    val y = (point.y - 18.dp.toPx())
                        .coerceIn(4.dp.toPx(), height - layout.size.height - 4.dp.toPx())
                    drawText(layout, topLeft = Offset(x, y))
                }
            }

            // Messenger
            var messenger = quadraticPoint(start, control, routeEnd, progress)
            if (messenger.x < 0f) messenger = messenger + Offset(width, 0f)
            if (messenger.x > width) messenger = messenger - Offset(width, 0f)

            val tangentT = if (progress < 0.99f) progress + 0.01f else progress - 0.01f
            val tangent = quadraticPoint(start, control, routeEnd, tangentT) - messenger
            val angle = atan2(tangent.y, tangent.x) * 180f / PI.toFloat()

            drawCircle(
                color = MvColors.Terracotta.copy(alpha = 0.16f * pulse),
                radius = 16.dp.toPx() * pulse,
                center = messenger,
            )
            drawCircle(
                color = MvColors.Paper,
                radius = 8.dp.toPx(),
                center = messenger,
            )
            drawCircle(
                color = MvColors.Terracotta,
                radius = 6.dp.toPx(),
                center = messenger,
            )

            rotate(degrees = angle, pivot = messenger) {
                val plane = Path().apply {
                    moveTo(messenger.x + 6.dp.toPx(), messenger.y)
                    lineTo(messenger.x - 4.dp.toPx(), messenger.y - 3.dp.toPx())
                    lineTo(messenger.x - 4.dp.toPx(), messenger.y + 3.dp.toPx())
                    close()
                }
                drawPath(plane, MvColors.Cream)
            }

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
                    .pointerInput(Unit) {
                        detectTransformGestures { _, panChange, zoomChange, _ ->
                            zoom = (zoom * zoomChange).coerceIn(1f, 4f)
                            pan = if (zoom <= 1.001f) Offset.Zero else pan + panChange
                        }
                    },
            )
            if (zoom > 1.01f || pan != Offset.Zero) {
                Surface(
                    onClick = {
                        zoom = 1f
                        pan = Offset.Zero
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    shape = RoundedCornerShape(50),
                    color = MvColors.Paper.copy(alpha = 0.92f),
                ) {
                    Text(
                        text = "Reset",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MvColors.Ink,
                    )
                }
            }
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
