package com.mailventure.app.model

/**
 * A place a letter can start from or travel to. Coordinates are used by the
 * world map and by the distance calculation.
 */
data class City(
    val id: String,
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
) {
    val label: String
        get() = "$name, $country"
}
