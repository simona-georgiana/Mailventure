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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.mailventure.app.domain.JourneyMath
import com.mailventure.app.model.JourneyEvent
import com.mailventure.app.model.Letter
import com.mailventure.app.model.LetterBox
import com.mailventure.app.ui.components.StatusChip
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
                Postcard(color = MvColors.PaperDeep) {
                    SectionLabel("The letter")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (inbox) "From $counterpart," else "Dear $counterpart,",
                        style = MaterialTheme.typography.titleLarge,
                        color = MvColors.Ink,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MvColors.Ink,
                        fontStyle = FontStyle.Italic,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "— sent from ${letter.origin.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MvColors.InkSoft,
                    )
                }
            } else {
                SealedLetterCard(
                    title = "The letter has arrived",
                    body = "Your words are safe on the server. Refresh to unseal them.",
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
    val happened = letter.events
        .filter { it.eventAtEpochMillis <= nowEpochMillis }
        .sortedBy { it.sequence }
    val next = letter.events
        .filter { it.eventAtEpochMillis > nowEpochMillis }
        .minByOrNull { it.eventAtEpochMillis }

    Postcard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Journey diary")
            Spacer(Modifier.weight(1f))
            Text(
                text = if (letter.events.isEmpty()) {
                    "Being written"
                } else {
                    "${happened.size} of ${letter.events.size} entries"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MvColors.InkSoft,
            )
        }
        Spacer(Modifier.height(12.dp))

        if (happened.isEmpty()) {
            Text(
                text = "The first page is still blank. The messenger has just set off " +
                    "and will write here as the journey unfolds.",
                style = MaterialTheme.typography.bodyMedium,
                color = MvColors.InkSoft,
                fontStyle = FontStyle.Italic,
            )
        } else {
            happened.forEachIndexed { index, event ->
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .width(1.dp)
                            .height(10.dp),
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawLine(
                                color = MvColors.Sand,
                                start = androidx.compose.ui.geometry.Offset(size.width / 2f, 0f),
                                end = androidx.compose.ui.geometry.Offset(
                                    size.width / 2f,
                                    size.height,
                                ),
                                strokeWidth = size.width,
                            )
                        }
                    }
                }
                DiaryEntry(event = event)
            }
        }

        if (next != null) {
            Spacer(Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MvColors.PaperDeep,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MvIcon(
                        kind = MvIconKind.CLOCK,
                        size = 15.dp,
                        tint = MvColors.Terracotta,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Next: ${next.title} · ${formatEventDate(next.eventAtEpochMillis)} " +
                            "at ${formatEventTime(next.eventAtEpochMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MvColors.InkSoft,
                    )
                }
            }
        }
    }
}

@Composable
private fun DiaryEntry(event: JourneyEvent) {
    val accent = journeyEventColor(event.type)
    Row(Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .padding(top = 3.dp)
                .size(13.dp),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(color = accent.copy(alpha = 0.18f), radius = size.minDimension / 2f)
                drawCircle(color = accent, radius = size.minDimension / 4.2f)
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleSmall,
                color = MvColors.Ink,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = eventMeta(event),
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

private fun eventMeta(event: JourneyEvent): String {
    val parts = buildList {
        add(event.placeName)
        if (event.country.isNotBlank() && event.country != event.placeName) {
            add(event.country)
        }
        add(formatEventDate(event.eventAtEpochMillis))
        add(formatEventTime(event.eventAtEpochMillis))
    }
    return parts.distinct().joinToString(" · ")
}
