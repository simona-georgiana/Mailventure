package com.mailventure.app.ui.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.mailventure.app.design.MvColors
import com.mailventure.app.design.MvIcon
import com.mailventure.app.design.MvIconKind
import com.mailventure.app.design.PersonalityGlyph
import com.mailventure.app.design.Postcard
import com.mailventure.app.design.PrimaryButton
import com.mailventure.app.design.RouteProgress
import com.mailventure.app.design.ScreenHeader
import com.mailventure.app.design.SectionLabel
import com.mailventure.app.design.TagChip
import com.mailventure.app.design.TransportGlyph
import com.mailventure.app.design.journeyEventColor
import com.mailventure.app.design.journeyEventIcon
import com.mailventure.app.design.journeyEventLabel
import com.mailventure.app.domain.JourneyMath
import com.mailventure.app.domain.sortedDiaryEvents
import com.mailventure.app.model.JourneyEvent
import com.mailventure.app.model.Letter
import com.mailventure.app.model.LetterBox
import com.mailventure.app.ui.components.StatusChip
import com.mailventure.app.util.formatDayGroupLabel
import com.mailventure.app.util.formatDistance
import com.mailventure.app.util.formatEta
import com.mailventure.app.util.formatEventDate
import com.mailventure.app.util.formatEventTime
import com.mailventure.app.util.formatProgress

@Composable
fun JourneyScreen(
    letter: Letter,
    nowEpochMillis: Long,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val delivered = letter.isDeliveredAt(nowEpochMillis)
    val progress = letter.progressAt(nowEpochMillis)
    val inbox = letter.box == LetterBox.INBOX
    val counterpart = if (inbox) letter.senderName else letter.recipientName

    // Automatically request unsealing once the journey crosses its arrival time
    // while the recipient has this screen open.
    var autoUnsealRequested by remember(letter.id) { mutableStateOf(false) }
    LaunchedEffect(letter.id, delivered, letter.message) {
        if (delivered && letter.message == null && !autoUnsealRequested) {
            autoUnsealRequested = true
            onRefresh()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenHeader(
            title = if (inbox) "From $counterpart" else "To $counterpart",
            subtitle = "${letter.origin.name} → ${letter.destination.name}",
            onBack = onBack,
        )

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MvColors.SeaDeep,
            border = BorderStroke(1.dp, MvColors.Sand),
            shadowElevation = 2.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(370.dp),
            ) {
                WorldMap(
                    letter = letter,
                    nowEpochMillis = nowEpochMillis,
                    interactive = true,
                )
                StatusChip(
                    text = if (delivered) "Delivered" else "Travelling",
                    color = if (delivered) MvColors.Sage else MvColors.Terracotta,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp),
                )
            }
        }

        Postcard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(if (delivered) "Journey complete" else "Journey in progress")
                Spacer(Modifier.weight(1f))
                Text(
                    text = formatProgress(progress),
                    style = MaterialTheme.typography.labelSmall,
                    color = MvColors.Terracotta,
                )
            }
            Spacer(Modifier.height(10.dp))
            RouteProgress(progress = progress)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${letter.origin.name} → ${letter.destination.name}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MvColors.Ink,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (delivered) {
                        "Arrived"
                    } else {
                        formatEta(letter.remainingMillisAt(nowEpochMillis))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (delivered) MvColors.Sage else MvColors.Terracotta,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TagChip(letter.transport.displayName)
                TagChip(letter.personality.displayName)
                TagChip(letter.adventureLevel.displayName)
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MvIcon(MvIconKind.GLOBE, size = 15.dp, tint = MvColors.InkSoft)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Distance",
                    style = MaterialTheme.typography.bodySmall,
                    color = MvColors.InkSoft,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = formatDistance(
                        JourneyMath.distanceKm(letter.origin, letter.destination),
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = MvColors.Ink,
                )
            }
        }

        Postcard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MvColors.PaperDeep,
                    modifier = Modifier.size(50.dp),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        PersonalityGlyph(
                            personality = letter.personality,
                            size = 26.dp,
                            tint = MvColors.Terracotta,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    SectionLabel("Your messenger")
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = letter.personality.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MvColors.Ink,
                    )
                    Text(
                        text = letter.personality.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MvColors.InkSoft,
                    )
                }
                TransportGlyph(
                    transport = letter.transport,
                    size = 30.dp,
                    tint = MvColors.Ink,
                )
            }
        }

        JourneyDiary(letter = letter, nowEpochMillis = nowEpochMillis)

        if (delivered) {
            val body = letter.message
            if (body != null) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MvColors.PaperDeep,
                    border = BorderStroke(1.4.dp, MvColors.Gold.copy(alpha = 0.65f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MvColors.Sage.copy(alpha = 0.16f),
                                modifier = Modifier.size(30.dp),
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    MvIcon(
                                        kind = MvIconKind.SPARKLE,
                                        size = 16.dp,
                                        tint = MvColors.Sage,
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                SectionLabel(
                                    text = "Arrived · Seal broken",
                                    color = MvColors.Sage,
                                )
                                Text(
                                    text = "Delivered in ${letter.destination.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MvColors.InkSoft,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = MvColors.Sand)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (inbox) "From $counterpart," else "Dear $counterpart,",
                            style = MaterialTheme.typography.titleLarge,
                            color = MvColors.Ink,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MvColors.Ink,
                            fontStyle = FontStyle.Italic,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "— sent from ${letter.origin.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MvColors.InkSoft,
                        )
                    }
                }
            } else {
                SealedLetterCard(
                    title = "The letter has arrived!",
                    body = "Unsealing your words from the server. Tap below if it hasn't opened yet.",
                    actionLabel = "Unseal letter",
                    onAction = onRefresh,
                )
            }
        } else {
            SealedLetterCard(
                title = "The messenger is on the way.",
                body = "The journey continues in real time. The words stay sealed until arrival.",
                actionLabel = "Refresh journey",
                onAction = onRefresh,
            )
        }
    }
}

@Composable
private fun SealedLetterCard(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Postcard(color = MvColors.PaperDeep) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MvIcon(
                kind = MvIconKind.CLOCK,
                size = 20.dp,
                tint = MvColors.Terracotta,
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MvColors.Ink,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MvColors.InkSoft,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        PrimaryButton(label = actionLabel, onClick = onAction)
    }
}

@Composable
private fun JourneyDiary(
    letter: Letter,
    nowEpochMillis: Long,
) {
    val happened = remember(letter.events, nowEpochMillis) {
        sortedDiaryEvents(letter.events, nowEpochMillis)
    }
    val grouped = remember(happened, nowEpochMillis) {
        happened.groupBy { formatDayGroupLabel(it.eventAtEpochMillis, nowEpochMillis) }
            .entries
            .toList()
    }
    val next = remember(letter.events, nowEpochMillis) {
        letter.events
            .filter { it.eventAtEpochMillis > nowEpochMillis }
            .minByOrNull { it.eventAtEpochMillis }
    }

    Postcard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Journey diary")
            Spacer(Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(50),
                color = MvColors.PaperDeep,
                border = BorderStroke(1.dp, MvColors.Sand),
            ) {
                Text(
                    text = if (letter.events.isEmpty()) {
                        "Being written"
                    } else {
                        "${happened.size} of ${letter.events.size} entries"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MvColors.InkSoft,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        if (happened.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MvColors.PaperDeep,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "The first page is still blank.",
                        style = MaterialTheme.typography.titleSmall,
                        color = MvColors.Ink,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "The messenger has just set off and will write here as the journey unfolds.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MvColors.InkSoft,
                        fontStyle = FontStyle.Italic,
                    )
                }
            }
        } else {
            grouped.forEachIndexed { groupIndex, (dayLabel, dayEvents) ->
                if (groupIndex > 0) {
                    Spacer(Modifier.height(14.dp))
                }
                DiaryDayHeader(label = dayLabel, dayNumber = groupIndex + 1)
                Spacer(Modifier.height(10.dp))
                dayEvents.forEachIndexed { index, event ->
                    DiaryEntry(
                        event = event,
                        showConnectorBelow = index < dayEvents.lastIndex,
                    )
                }
            }
        }

        if (next != null) {
            Spacer(Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MvColors.PaperDeep,
                border = BorderStroke(1.dp, MvColors.Sand),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MvColors.Terracotta.copy(alpha = 0.14f),
                        modifier = Modifier.size(28.dp),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            MvIcon(
                                kind = MvIconKind.CLOCK,
                                size = 14.dp,
                                tint = MvColors.Terracotta,
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        SectionLabel("Up next", color = MvColors.Terracotta)
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = "${next.title} · ${formatEventDate(next.eventAtEpochMillis)} " +
                                "at ${formatEventTime(next.eventAtEpochMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MvColors.InkSoft,
                        )
                    }
                }
            }
        } else if (happened.isNotEmpty() && letter.isDeliveredAt(nowEpochMillis)) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MvIcon(kind = MvIconKind.CHECK, size = 14.dp, tint = MvColors.Sage)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Final page of this journey.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MvColors.Sage,
                    fontStyle = FontStyle.Italic,
                )
            }
        }
    }
}

@Composable
private fun DiaryDayHeader(
    label: String,
    dayNumber: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MvColors.PaperDeep,
            border = BorderStroke(1.dp, MvColors.Sand),
        ) {
            Text(
                text = "Day $dayNumber · $label",
                style = MaterialTheme.typography.labelSmall,
                color = MvColors.Ink,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MvColors.Sand.copy(alpha = 0.8f),
        )
    }
}

@Composable
private fun DiaryEntry(
    event: JourneyEvent,
    showConnectorBelow: Boolean,
) {
    val accent = journeyEventColor(event.type)
    Row(Modifier.fillMaxWidth()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(28.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
                modifier = Modifier.size(28.dp),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    MvIcon(
                        kind = journeyEventIcon(event.type),
                        size = 14.dp,
                        tint = accent,
                        strokeWidth = 1.6.dp,
                    )
                }
            }
            if (showConnectorBelow) {
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .height(34.dp),
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawLine(
                            color = MvColors.Sand,
                            start = androidx.compose.ui.geometry.Offset(size.width / 2f, 0f),
                            end = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height),
                            strokeWidth = size.width,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (showConnectorBelow) 12.dp else 2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(journeyEventLabel(event.type), color = accent)
                Spacer(Modifier.weight(1f))
                Text(
                    text = formatEventTime(event.eventAtEpochMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MvColors.InkSoft,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleSmall,
                color = MvColors.Ink,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = eventPlaceMeta(event),
                style = MaterialTheme.typography.labelSmall,
                color = MvColors.Terracotta,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = event.narrative,
                style = MaterialTheme.typography.bodyMedium,
                color = MvColors.InkSoft,
            )
        }
    }
}

private fun eventPlaceMeta(event: JourneyEvent): String {
    val parts = buildList {
        add(event.placeName)
        if (event.country.isNotBlank() && event.country != event.placeName) {
            add(event.country)
        }
    }
    return parts.distinct().joinToString(", ")
}
