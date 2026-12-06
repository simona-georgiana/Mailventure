package com.mailventure.app.ui.notifications

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mailventure.app.design.EmptyState
import com.mailventure.app.design.MvColors
import com.mailventure.app.design.MvIcon
import com.mailventure.app.design.MvIconKind
import com.mailventure.app.design.Postcard
import com.mailventure.app.design.ScreenHeader
import com.mailventure.app.design.SectionLabel
import com.mailventure.app.design.journeyEventColor
import com.mailventure.app.design.journeyEventLabel
import com.mailventure.app.model.JourneyUpdate
import com.mailventure.app.util.formatEventDate
import com.mailventure.app.util.formatEventTime

/**
 * The in-app notification feed: every stop, delay, approach and arrival from
 * both the letters someone sent and the letters they received.
 */
@Composable
fun NotificationsScreen(
    updates: List<JourneyUpdate>,
    onBack: () -> Unit,
    onOpenLetter: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            ScreenHeader(
                title = "Journey updates",
                subtitle = if (updates.isEmpty()) {
                    "The road is quiet for now."
                } else {
                    "Every stop, delay and arrival from your letters."
                },
                onBack = onBack,
            )
        }

        if (updates.isEmpty()) {
            item {
                EmptyState(
                    icon = MvIconKind.BELL,
                    title = "No updates yet",
                    body = "When a messenger stops, meets someone or arrives, " +
                        "the story appears here for both of you.",
                )
            }
        } else {
            items(updates, key = { "${it.letter.id}:${it.event.key}" }) { update ->
                UpdateCard(
                    update = update,
                    onClick = { onOpenLetter(update.letter.id) },
                )
            }
        }
    }
}

@Composable
private fun UpdateCard(
    update: JourneyUpdate,
    onClick: () -> Unit,
) {
    val event = update.event
    val accent = journeyEventColor(event.type)
    Postcard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(color = accent.copy(alpha = 0.18f), radius = size.minDimension / 2f)
                    drawCircle(color = accent, radius = size.minDimension / 4.2f)
                }
            }
            Spacer(Modifier.width(8.dp))
            SectionLabel(journeyEventLabel(event.type), color = accent)
            Spacer(Modifier.weight(1f))
            Text(
                text = "${formatEventDate(event.eventAtEpochMillis)} · " +
                    formatEventTime(event.eventAtEpochMillis),
                style = MaterialTheme.typography.labelSmall,
                color = MvColors.InkSoft,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = event.title,
            style = MaterialTheme.typography.titleMedium,
            color = MvColors.Ink,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = updateMeta(update),
            style = MaterialTheme.typography.labelSmall,
            color = MvColors.Terracotta,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = event.narrative,
            style = MaterialTheme.typography.bodyMedium,
            color = MvColors.InkSoft,
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Open journey",
                style = MaterialTheme.typography.labelLarge,
                color = MvColors.Terracotta,
            )
            Spacer(Modifier.weight(1f))
            MvIcon(
                kind = MvIconKind.CHEVRON_RIGHT,
                size = 14.dp,
                tint = MvColors.Terracotta,
            )
        }
    }
}

private fun updateMeta(update: JourneyUpdate): String {
    val place = update.event.placeName
    val origin = update.letter.origin.name
    val destination = update.letter.destination.name
    val route = "$origin → $destination"
    return if (place == origin || place == destination) route else "$place · $route"
}
