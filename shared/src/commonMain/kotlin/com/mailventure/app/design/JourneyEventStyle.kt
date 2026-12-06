package com.mailventure.app.design

import androidx.compose.ui.graphics.Color
import com.mailventure.app.model.JourneyEventType

/** A quiet colour for each kind of journey moment. */
fun journeyEventColor(type: JourneyEventType): Color = when (type) {
    JourneyEventType.DEPARTURE -> MvColors.Terracotta
    JourneyEventType.CITY_STOP -> MvColors.InkSoft
    JourneyEventType.CAFE -> MvColors.Gold
    JourneyEventType.REST -> MvColors.Sea
    JourneyEventType.MEETING -> MvColors.Sage
    JourneyEventType.WEATHER -> MvColors.SeaDeep
    JourneyEventType.BORDER -> MvColors.TerracottaDark
    JourneyEventType.DELAY -> MvColors.Gold
    JourneyEventType.APPROACH -> MvColors.Terracotta
    JourneyEventType.ARRIVAL -> MvColors.Sage
}

fun journeyEventLabel(type: JourneyEventType): String = when (type) {
    JourneyEventType.DEPARTURE -> "Departure"
    JourneyEventType.CITY_STOP -> "Stop"
    JourneyEventType.CAFE -> "Coffee"
    JourneyEventType.REST -> "Rest break"
    JourneyEventType.MEETING -> "Meeting"
    JourneyEventType.WEATHER -> "Weather"
    JourneyEventType.BORDER -> "Border"
    JourneyEventType.DELAY -> "Delay"
    JourneyEventType.APPROACH -> "Approach"
    JourneyEventType.ARRIVAL -> "Arrival"
}

fun journeyEventIcon(type: JourneyEventType): MvIconKind = when (type) {
    JourneyEventType.DEPARTURE -> MvIconKind.SEND
    JourneyEventType.CITY_STOP -> MvIconKind.PIN
    JourneyEventType.CAFE -> MvIconKind.SPARKLE
    JourneyEventType.REST -> MvIconKind.COMPASS
    JourneyEventType.MEETING -> MvIconKind.PERSON
    JourneyEventType.WEATHER -> MvIconKind.GLOBE
    JourneyEventType.BORDER -> MvIconKind.MAP
    JourneyEventType.DELAY -> MvIconKind.CLOCK
    JourneyEventType.APPROACH -> MvIconKind.COMPASS
    JourneyEventType.ARRIVAL -> MvIconKind.CHECK
}
