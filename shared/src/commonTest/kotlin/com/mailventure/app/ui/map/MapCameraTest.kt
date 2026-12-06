package com.mailventure.app.ui.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.mailventure.app.domain.RoutePlanner
import com.mailventure.app.model.AdventureLevel
import com.mailventure.app.model.City
import com.mailventure.app.model.Letter
import com.mailventure.app.model.Personality
import com.mailventure.app.model.Transport
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MapCameraTest {

    private val viewport = Size(1000f, 500f)

    @Test
    fun defaultCameraIsIdentity() {
        val camera = MapCamera()
        val point = Offset(123f, 45f)
        val screen = camera.worldToScreen(point, viewport)
        assertEquals(point.x, screen.x, 0.001f)
        assertEquals(point.y, screen.y, 0.001f)
        assertEquals(1f, camera.zoom, 0.001f)
        assertEquals(Offset.Zero, camera.pan)
    }

    @Test
    fun screenToWorldRoundTrips() {
        val camera = MapCamera(zoom = 2.4f, pan = Offset(120f, -80f))
        val point = Offset(317f, 199f)
        val world = camera.screenToWorld(point, viewport)
        val screen = camera.worldToScreen(world, viewport)
        assertEquals(point.x, screen.x, 0.01f)
        assertEquals(point.y, screen.y, 0.01f)
    }

    @Test
    fun zoomKeepsTheFocalPointFixed() {
        val camera = MapCamera()
        val focal = Offset(250f, 150f)
        val worldAtFocal = camera.screenToWorld(focal, viewport)
        val zoomed = camera.zoomedBy(2.5f, focal, viewport)
        val screen = zoomed.worldToScreen(worldAtFocal, viewport)
        assertEquals(focal.x, screen.x, 0.01f)
        assertEquals(focal.y, screen.y, 0.01f)
        assertEquals(2.5f, zoomed.zoom, 0.001f)
    }

    @Test
    fun zoomIsClampedToTheAllowedRange() {
        val camera = MapCamera()
        assertEquals(
            MapCamera.MAX_ZOOM,
            camera.zoomedBy(100f, Offset(500f, 250f), viewport).zoom,
            0.001f,
        )
        assertEquals(
            MapCamera.MIN_ZOOM,
            camera.zoomedBy(0.001f, Offset(500f, 250f), viewport).zoom,
            0.001f,
        )
    }

    @Test
    fun panCannotPushTheMapOffScreen() {
        val zoomed = MapCamera(zoom = 2f).pannedBy(Offset(10_000f, -10_000f), viewport)
        assertEquals(500f, zoomed.pan.x, 0.001f)
        assertEquals(-250f, zoomed.pan.y, 0.001f)
    }

    @Test
    fun panIsForcedBackAtFullZoom() {
        val camera = MapCamera().pannedBy(Offset(120f, 90f), viewport)
        assertEquals(Offset.Zero, camera.pan)
        assertEquals(1f, camera.zoom, 0.001f)
    }

    @Test
    fun fitRouteCentresTheRouteInsideThePadding() {
        val start = Offset(400f, 200f)
        val control = Offset(450f, 250f)
        val end = Offset(500f, 300f)
        val camera = MapCamera.fitRoute(start, control, end, viewport, paddingPx = 40f)

        assertTrue(camera.zoom > 1f)
        val startScreen = camera.worldToScreen(start, viewport)
        val endScreen = camera.worldToScreen(end, viewport)
        assertTrue(startScreen.x in 40f..960f)
        assertTrue(startScreen.y in 40f..460f)
        assertTrue(endScreen.x in 40f..960f)
        assertTrue(endScreen.y in 40f..460f)

        val centre = camera.worldToScreen(Offset(450f, 250f), viewport)
        assertEquals(500f, centre.x, 0.5f)
        assertEquals(250f, centre.y, 0.5f)
    }

    @Test
    fun fitRouteFallsBackToFullMapForAHugeRoute() {
        val camera = MapCamera.fitRoute(
            start = Offset(10f, 10f),
            control = Offset(500f, 250f),
            end = Offset(990f, 490f),
            viewport = viewport,
            paddingPx = 40f,
        )
        assertEquals(1f, camera.zoom, 0.001f)
        assertEquals(Offset.Zero, camera.pan)
    }

    @Test
    fun madridLondonEndpointsStayVisibleAfterFitting() {
        val map = Size(1000f, 900f)
        val padding = 40f
        val start = project(-3.7038, 40.4168, map) // Madrid
        val end = project(-0.1278, 51.5074, map) // London

        val dx = end.x - start.x
        val dy = end.y - start.y
        val length = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
        val normal = Offset(-dy / length, dx / length)
        val mid = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f)
        val control = mid + normal * (length * 0.16f)

        val camera = MapCamera.fitRoute(start, control, end, map, padding)
        assertTrue(camera.zoom > 3f)
        assertTrue(camera.zoom <= MapCamera.MAX_ZOOM)

        val startScreen = camera.worldToScreen(start, map)
        val endScreen = camera.worldToScreen(end, map)
        assertTrue(startScreen.x in padding..(map.width - padding))
        assertTrue(startScreen.y in padding..(map.height - padding))
        assertTrue(endScreen.x in padding..(map.width - padding))
        assertTrue(endScreen.y in padding..(map.height - padding))
        assertTrue(abs(startScreen.y - endScreen.y) > 200f)
    }

    @Test
    fun formatZoomLabelFormatsToOneDecimalPlace() {
        assertEquals("1.0×", formatZoomLabel(1f))
        assertEquals("2.4×", formatZoomLabel(2.38f))
        assertEquals("6.0×", formatZoomLabel(6f))
    }

    @Test
    fun currentPositionLabelHidesNearEndpointsAndLabelsInTransit() {
        val madrid = City("madrid", "Madrid", "Spain", 40.4168, -3.7038)
        val london = City("london", "London", "United Kingdom", 51.5074, -0.1278)
        val letter = Letter(
            id = "test-pos",
            recipientName = "Sam",
            message = "Hello from Madrid",
            origin = madrid,
            destination = london,
            transport = Transport.TRAIN,
            personality = Personality.DAYDREAMER,
            adventureLevel = AdventureLevel.CURIOUS,
            createdAtEpochMillis = 0L,
            journeyStartEpochMillis = 0L,
            journeyEndEpochMillis = 10_000L,
            senderName = "Ada",
        )
        val route = RoutePlanner.plan(madrid, london, Transport.TRAIN)

        assertNull(currentPositionLabel(letter, route, 0.0f, 0L))
        assertNull(currentPositionLabel(letter, route, 0.02f, 200L))
        assertNull(currentPositionLabel(letter, route, 0.99f, 9_900L))
        assertNull(currentPositionLabel(letter, route, 1.0f, 10_000L))

        val midLabel = currentPositionLabel(letter, route, 0.5f, 5_000L)
        assertNotNull(midLabel)
        assertTrue(midLabel.isNotBlank())
    }

    private fun project(longitude: Double, latitude: Double, map: Size): Offset = Offset(
        x = ((longitude + 180.0) / 360.0 * map.width).toFloat(),
        y = ((90.0 - latitude) / 180.0 * map.height).toFloat(),
    )
}
