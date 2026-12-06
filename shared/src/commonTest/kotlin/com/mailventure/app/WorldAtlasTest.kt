package com.mailventure.app

import com.mailventure.app.ui.map.WorldAtlas
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WorldAtlasTest {

    @Test
    fun parsesCountriesLabelsAndRings() {
        val atlas = WorldAtlas.parseAtlas(
            """
            {
              "countries": [
                {
                  "n": "France",
                  "lx": 2.2,
                  "ly": 46.6,
                  "r": 2,
                  "p": [
                    [-5.0, 48.0, 8.0, 48.0, 8.0, 42.0, -5.0, 42.0],
                    [2.0, 45.0, 3.0, 45.0, 3.0, 44.0, 2.0, 44.0]
                  ]
                },
                {
                  "n": "Fiji",
                  "lx": 178.0,
                  "ly": -17.8,
                  "r": 6,
                  "p": [[177.0, -17.0, 183.0, -17.0, 183.0, -19.0, 177.0, -19.0]]
                }
              ],
              "coastlines": [
                [-5.0, 48.0, 8.0, 48.0, 8.0, 42.0],
                [177.0, -17.0, 183.0, -17.0]
              ]
            }
            """.trimIndent(),
        )

        assertEquals(2, atlas.countries.size)
        assertEquals(2, atlas.coastlines.size)
        assertEquals(183.0, atlas.coastlines[1].maxLongitude, 0.0001)
        val france = atlas.countries[0]
        assertEquals("France", france.name)
        assertEquals(2, france.labelRank)
        assertEquals(46.6, france.labelLatitude, 0.0001)
        assertEquals(2, france.rings.size)
        assertEquals(-5.0, france.minLongitude, 0.0001)
        assertEquals(8.0, france.maxLongitude, 0.0001)
        assertTrue(france.areaDegrees > 0.0, "The country area should be measurable")

        val fiji = atlas.countries[1]
        assertTrue(fiji.maxLongitude > 180.0, "The antimeridian ring must stay unwrapped")
        assertEquals(177.0, fiji.minLongitude, 0.0001)
        assertEquals(183.0, fiji.maxLongitude, 0.0001)
    }

    @Test
    fun dropsRingsTooSmallToDraw() {
        val atlas = WorldAtlas.parseAtlas(
            """
            {
              "countries": [
                {"n": "Specks", "lx": 0.0, "ly": 0.0, "r": 9, "p": [[0.0, 0.0, 1.0, 0.0]]}
              ]
            }
            """.trimIndent(),
        )
        assertTrue(atlas.countries.isEmpty())
    }
}
