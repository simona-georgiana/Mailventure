package com.mailventure.app.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mailventure.app.model.Personality
import com.mailventure.app.model.Transport

enum class MvIconKind {
    HOME, MAIL, PERSON, BACK, CLOSE, SEARCH, CHECK, PLUS, SEND, CLOCK,
    PIN, SHARE, SETTINGS, CHEVRON_RIGHT, COMPASS, BELL, SPARKLE, MAP, GLOBE,
}

/**
 * A small hand-drawn line-icon set. Keeping the icons local gives the app a
 * consistent editorial character and avoids a heavyweight icon dependency.
 */
@Composable
fun MvIcon(
    kind: MvIconKind,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    strokeWidth: Dp = 1.7.dp,
) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        val stroke = strokeWidth.toPx()
        val strokeStyle = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(tint, p(x1, y1), p(x2, y2), stroke, StrokeCap.Round)

        fun circle(cx: Float, cy: Float, r: Float, filled: Boolean = false) =
            drawCircle(
                color = tint,
                radius = r * u,
                center = p(cx, cy),
                style = if (filled) Fill else strokeStyle,
            )

        fun path(fill: Boolean = false, block: Path.() -> Unit) {
            val path = Path().apply(block)
            drawPath(path, tint, style = if (fill) Fill else strokeStyle)
        }

        when (kind) {
            MvIconKind.HOME -> {
                line(3f, 11f, 12f, 3.5f)
                line(12f, 3.5f, 21f, 11f)
                line(5.5f, 9.5f, 5.5f, 20.5f)
                line(5.5f, 20.5f, 18.5f, 20.5f)
                line(18.5f, 20.5f, 18.5f, 9.5f)
                line(9.8f, 20.5f, 9.8f, 14.5f)
                line(9.8f, 14.5f, 14.2f, 14.5f)
                line(14.2f, 14.5f, 14.2f, 20.5f)
            }

            MvIconKind.MAIL -> {
                drawRoundRect(
                    color = tint,
                    topLeft = p(3f, 6f),
                    size = Size(18f * u, 12f * u),
                    cornerRadius = CornerRadius(2.5f * u),
                    style = strokeStyle,
                )
                line(3.8f, 7f, 12f, 13f)
                line(12f, 13f, 20.2f, 7f)
            }

            MvIconKind.PERSON -> {
                circle(12f, 8f, 3.4f)
                path {
                    moveTo(5f * u, 20.5f * u)
                    quadraticBezierTo(5f * u, 14f * u, 12f * u, 14f * u)
                    quadraticBezierTo(19f * u, 14f * u, 19f * u, 20.5f * u)
                }
            }

            MvIconKind.BACK -> {
                line(15f, 5f, 8f, 12f)
                line(8f, 12f, 15f, 19f)
            }

            MvIconKind.CLOSE -> {
                line(6f, 6f, 18f, 18f)
                line(18f, 6f, 6f, 18f)
            }

            MvIconKind.SEARCH -> {
                circle(10.5f, 10.5f, 5.6f)
                line(14.6f, 14.6f, 20f, 20f)
            }

            MvIconKind.CHECK -> {
                line(5f, 12.5f, 10f, 17.5f)
                line(10f, 17.5f, 19f, 6.5f)
            }

            MvIconKind.PLUS -> {
                line(12f, 5f, 12f, 19f)
                line(5f, 12f, 19f, 12f)
            }

            MvIconKind.SEND -> {
                path {
                    moveTo(21f * u, 4f * u)
                    lineTo(3.5f * u, 11f * u)
                    lineTo(10.8f * u, 13.2f * u)
                    lineTo(13.2f * u, 20.5f * u)
                    close()
                }
                line(10.8f, 13.2f, 21f, 4f)
            }

            MvIconKind.CLOCK -> {
                circle(12f, 12f, 8.2f)
                line(12f, 12f, 12f, 7.2f)
                line(12f, 12f, 16f, 14f)
            }

            MvIconKind.PIN -> {
                path {
                    moveTo(12f * u, 21f * u)
                    cubicTo(12f * u, 21f * u, 5f * u, 14.2f * u, 5f * u, 9.5f * u)
                    cubicTo(5f * u, 5.6f * u, 8.1f * u, 3f * u, 12f * u, 3f * u)
                    cubicTo(15.9f * u, 3f * u, 19f * u, 5.6f * u, 19f * u, 9.5f * u)
                    cubicTo(19f * u, 14.2f * u, 12f * u, 21f * u, 12f * u, 21f * u)
                    close()
                }
                circle(12f, 9.5f, 2.2f)
            }

            MvIconKind.SHARE -> {
                circle(6f, 12f, 2.2f)
                circle(17.5f, 6f, 2.2f)
                circle(17.5f, 18f, 2.2f)
                line(8f, 11f, 15.5f, 6.9f)
                line(8f, 13f, 15.5f, 17.1f)
            }

            MvIconKind.SETTINGS -> {
                line(4f, 7f, 20f, 7f)
                line(4f, 12f, 20f, 12f)
                line(4f, 17f, 20f, 17f)
                circle(9f, 7f, 2.1f, filled = true)
                circle(15f, 12f, 2.1f, filled = true)
                circle(10f, 17f, 2.1f, filled = true)
            }

            MvIconKind.CHEVRON_RIGHT -> {
                line(9f, 5f, 16f, 12f)
                line(16f, 12f, 9f, 19f)
            }

            MvIconKind.COMPASS -> {
                circle(12f, 12f, 8.3f)
                path {
                    moveTo(12f * u, 4.5f * u)
                    lineTo(14.2f * u, 12f * u)
                    lineTo(12f * u, 19.5f * u)
                    lineTo(9.8f * u, 12f * u)
                    close()
                }
                circle(12f, 12f, 1.2f, filled = true)
            }

            MvIconKind.BELL -> {
                path {
                    moveTo(6f * u, 16.5f * u)
                    lineTo(6f * u, 11f * u)
                    quadraticBezierTo(6f * u, 5.5f * u, 12f * u, 5.5f * u)
                    quadraticBezierTo(18f * u, 5.5f * u, 18f * u, 11f * u)
                    lineTo(18f * u, 16.5f * u)
                }
                line(4f, 17.5f, 20f, 17.5f)
                path {
                    moveTo(10f * u, 19.5f * u)
                    quadraticBezierTo(10f * u, 21f * u, 12f * u, 21f * u)
                    quadraticBezierTo(14f * u, 21f * u, 14f * u, 19.5f * u)
                }
            }

            MvIconKind.SPARKLE -> {
                path {
                    moveTo(12f * u, 3.5f * u)
                    lineTo(13.4f * u, 10.6f * u)
                    lineTo(20.5f * u, 12f * u)
                    lineTo(13.4f * u, 13.4f * u)
                    lineTo(12f * u, 20.5f * u)
                    lineTo(10.6f * u, 13.4f * u)
                    lineTo(3.5f * u, 12f * u)
                    lineTo(10.6f * u, 10.6f * u)
                    close()
                }
            }

            MvIconKind.MAP -> {
                path {
                    moveTo(3f * u, 6f * u)
                    lineTo(9f * u, 4f * u)
                    lineTo(15f * u, 6f * u)
                    lineTo(21f * u, 4f * u)
                    lineTo(21f * u, 18f * u)
                    lineTo(15f * u, 20f * u)
                    lineTo(9f * u, 18f * u)
                    lineTo(3f * u, 20f * u)
                    close()
                }
                line(9f, 4f, 9f, 18f)
                line(15f, 6f, 15f, 20f)
            }

            MvIconKind.GLOBE -> {
                circle(12f, 12f, 8.3f)
                line(3.7f, 12f, 20.3f, 12f)
                path {
                    moveTo(12f * u, 3.7f * u)
                    cubicTo(8.5f * u, 7f * u, 8.5f * u, 17f * u, 12f * u, 20.3f * u)
                    cubicTo(15.5f * u, 17f * u, 15.5f * u, 7f * u, 12f * u, 3.7f * u)
                }
            }
        }
    }
}

@Composable
fun TransportGlyph(
    transport: Transport,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    tint: Color = LocalContentColor.current,
    strokeWidth: Dp = 1.6.dp,
) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        val stroke = strokeWidth.toPx()
        val strokeStyle = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(tint, p(x1, y1), p(x2, y2), stroke, StrokeCap.Round)

        fun circle(cx: Float, cy: Float, r: Float, filled: Boolean = false) =
            drawCircle(
                color = tint,
                radius = r * u,
                center = p(cx, cy),
                style = if (filled) Fill else strokeStyle,
            )

        fun path(fill: Boolean = false, block: Path.() -> Unit) {
            val path = Path().apply(block)
            drawPath(path, tint, style = if (fill) Fill else strokeStyle)
        }

        when (transport) {
            Transport.WALKING -> {
                circle(12f, 4.5f, 2.2f)
                line(12f, 7f, 11.5f, 14f)
                line(8f, 10f, 15.5f, 9f)
                line(11.5f, 14f, 8f, 20f)
                line(11.5f, 14f, 15f, 19.5f)
            }

            Transport.BICYCLE -> {
                circle(7f, 16f, 3.5f)
                circle(17f, 16f, 3.5f)
                line(7f, 16f, 10.5f, 10f)
                line(10.5f, 10f, 15.5f, 10f)
                line(15.5f, 10f, 17f, 16f)
                line(10.5f, 10f, 13f, 16f)
                line(13f, 16f, 7f, 16f)
                line(9.5f, 8.8f, 11.5f, 8.8f)
                line(15.5f, 10f, 16.5f, 8.5f)
            }

            Transport.CAR -> {
                drawRoundRect(
                    color = tint,
                    topLeft = p(4f, 9.5f),
                    size = Size(16f * u, 7f * u),
                    cornerRadius = CornerRadius(2.5f * u),
                    style = strokeStyle,
                )
                path {
                    moveTo(7f * u, 9.5f * u)
                    lineTo(9f * u, 6f * u)
                    lineTo(15f * u, 6f * u)
                    lineTo(17f * u, 9.5f * u)
                }
                line(4f, 13f, 20f, 13f)
                circle(7.5f, 17.5f, 1.8f)
                circle(16.5f, 17.5f, 1.8f)
            }

            Transport.TRAIN -> {
                drawRoundRect(
                    color = tint,
                    topLeft = p(6f, 4f),
                    size = Size(12f * u, 12f * u),
                    cornerRadius = CornerRadius(3f * u),
                    style = strokeStyle,
                )
                drawRoundRect(
                    color = tint,
                    topLeft = p(9f, 7f),
                    size = Size(6f * u, 3f * u),
                    cornerRadius = CornerRadius(1f * u),
                    style = strokeStyle,
                )
                line(6f, 12f, 18f, 12f)
                circle(9f, 18f, 1.7f)
                circle(15f, 18f, 1.7f)
                line(4f, 20.5f, 20f, 20.5f)
                circle(12f, 14.5f, 1f, filled = true)
            }

            Transport.BOAT -> {
                path {
                    moveTo(3f * u, 15f * u)
                    lineTo(21f * u, 15f * u)
                    lineTo(17f * u, 20f * u)
                    lineTo(7f * u, 20f * u)
                    close()
                }
                line(12f, 15f, 12f, 4f)
                path {
                    moveTo(12f * u, 5f * u)
                    lineTo(12f * u, 13f * u)
                    lineTo(18f * u, 13f * u)
                    close()
                }
                line(3f, 22f, 6f, 22f)
                line(8f, 22f, 11f, 22f)
                line(13f, 22f, 16f, 22f)
                line(18f, 22f, 21f, 22f)
            }

            Transport.AIRPLANE -> {
                path(fill = true) {
                    moveTo(12f * u, 3f * u)
                    lineTo(13.8f * u, 9f * u)
                    lineTo(21f * u, 12.5f * u)
                    lineTo(21f * u, 14.5f * u)
                    lineTo(13.8f * u, 12.5f * u)
                    lineTo(13.8f * u, 17.5f * u)
                    lineTo(16.5f * u, 19.5f * u)
                    lineTo(16.5f * u, 20.5f * u)
                    lineTo(12f * u, 18.8f * u)
                    lineTo(7.5f * u, 20.5f * u)
                    lineTo(7.5f * u, 19.5f * u)
                    lineTo(10.2f * u, 17.5f * u)
                    lineTo(10.2f * u, 12.5f * u)
                    lineTo(3f * u, 14.5f * u)
                    lineTo(3f * u, 12.5f * u)
                    lineTo(10.2f * u, 9f * u)
                    close()
                }
            }
        }
    }
}

@Composable
fun PersonalityGlyph(
    personality: Personality,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    tint: Color = LocalContentColor.current,
    strokeWidth: Dp = 1.6.dp,
) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        val stroke = strokeWidth.toPx()
        val strokeStyle = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(tint, p(x1, y1), p(x2, y2), stroke, StrokeCap.Round)

        fun circle(cx: Float, cy: Float, r: Float, filled: Boolean = false) =
            drawCircle(
                color = tint,
                radius = r * u,
                center = p(cx, cy),
                style = if (filled) Fill else strokeStyle,
            )

        fun path(fill: Boolean = false, block: Path.() -> Unit) {
            val path = Path().apply(block)
            drawPath(path, tint, style = if (fill) Fill else strokeStyle)
        }

        when (personality) {
            Personality.REGULAR -> {
                circle(12f, 12f, 8.3f)
                path {
                    moveTo(12f * u, 4.5f * u)
                    lineTo(14.2f * u, 12f * u)
                    lineTo(12f * u, 19.5f * u)
                    lineTo(9.8f * u, 12f * u)
                    close()
                }
                circle(12f, 12f, 1.2f, filled = true)
            }

            Personality.RUSHER -> {
                path(fill = true) {
                    moveTo(13f * u, 2f * u)
                    lineTo(6f * u, 13f * u)
                    lineTo(11f * u, 13f * u)
                    lineTo(9f * u, 22f * u)
                    lineTo(18f * u, 10f * u)
                    lineTo(13f * u, 10f * u)
                    close()
                }
            }

            Personality.DAYDREAMER -> {
                path {
                    moveTo(15f * u, 3f * u)
                    cubicTo(9f * u, 4.5f * u, 6f * u, 9f * u, 7f * u, 14f * u)
                    cubicTo(8f * u, 18f * u, 11f * u, 21f * u, 15f * u, 21f * u)
                    cubicTo(11f * u, 18f * u, 10f * u, 14f * u, 11f * u, 10f * u)
                    cubicTo(12f * u, 7f * u, 13f * u, 5f * u, 15f * u, 3f * u)
                    close()
                }
                path {
                    moveTo(18f * u, 4f * u)
                    lineTo(18.6f * u, 6.4f * u)
                    lineTo(21f * u, 7f * u)
                    lineTo(18.6f * u, 7.6f * u)
                    lineTo(18f * u, 10f * u)
                    lineTo(17.4f * u, 7.6f * u)
                    lineTo(15f * u, 7f * u)
                    lineTo(17.4f * u, 6.4f * u)
                    close()
                }
            }

            Personality.CHATTERBOX -> {
                drawRoundRect(
                    color = tint,
                    topLeft = p(3.5f, 4.5f),
                    size = Size(17f * u, 11f * u),
                    cornerRadius = CornerRadius(3f * u),
                    style = strokeStyle,
                )
                path {
                    moveTo(8f * u, 15.5f * u)
                    lineTo(7f * u, 20.5f * u)
                    lineTo(13f * u, 15.5f * u)
                }
                circle(9f, 10f, 1f, filled = true)
                circle(12f, 10f, 1f, filled = true)
                circle(15f, 10f, 1f, filled = true)
            }
        }
    }
}
