package com.mailventure.app.model

/**
 * How the messenger carries the letter. Speed and handling time feed the
 * journey duration calculation and each mode has its own visual character.
 */
enum class Transport(
    val displayName: String,
    val description: String,
    val speedKmPerHour: Double,
    val handlingHours: Double,
) {
    WALKING(
        displayName = "Walking",
        description = "One step at a time, with the world at eye level.",
        speedKmPerHour = 4.5,
        handlingHours = 6.0,
    ),
    BICYCLE(
        displayName = "Bicycle",
        description = "A gentle rhythm, wind in the hair and open roads.",
        speedKmPerHour = 16.0,
        handlingHours = 4.0,
    ),
    CAR(
        displayName = "Car",
        description = "Steady miles, roadside stops and a trusted engine.",
        speedKmPerHour = 65.0,
        handlingHours = 5.0,
    ),
    TRAIN(
        displayName = "Train",
        description = "Window seats, long rails and the clatter of stations.",
        speedKmPerHour = 110.0,
        handlingHours = 3.0,
    ),
    BOAT(
        displayName = "Boat",
        description = "Slow water, salt air and a horizon that never ends.",
        speedKmPerHour = 30.0,
        handlingHours = 10.0,
    ),
    AIRPLANE(
        displayName = "Airplane",
        description = "Above the clouds, the world folded into a map.",
        speedKmPerHour = 750.0,
        handlingHours = 4.0,
    ),
}
