package com.mailventure.app.ui.home

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.mailventure.app.design.MvColors
import com.mailventure.app.design.MvIcon
import com.mailventure.app.design.MvIconKind
import com.mailventure.app.design.Postcard
import com.mailventure.app.design.PrimaryButton
import com.mailventure.app.design.RouteProgress
import com.mailventure.app.design.SectionLabel
import com.mailventure.app.design.TagChip
import com.mailventure.app.model.Letter
import com.mailventure.app.model.LetterBox
import com.mailventure.app.ui.components.LetterCard
import com.mailventure.app.ui.map.WorldMap
import com.mailventure.app.util.formatEta

@Composable
fun HomeScreen(
    letters: List<Letter>,
    nowEpochMillis: Long,
    onCompose: () -> Unit,
    onOpenLetter: (String) -> Unit,
    onSeeAllLetters: () -> Unit,
    unreadUpdates: Int = 0,
    onOpenNotifications: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val travelling = letters
        .filter { !it.isDeliveredAt(nowEpochMillis) }
        .sortedBy { it.journeyEndEpochMillis }
    val delivered = letters
        .filter { it.isDeliveredAt(nowEpochMillis) }
        .sortedByDescending { it.journeyEndEpochMillis }
    val featured = travelling.firstOrNull()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item { HomeHeader(unreadUpdates = unreadUpdates, onOpenNotifications = onOpenNotifications) }

        item {
            if (featured != null) {
                FeaturedJourneyCard(
                    letter = featured,
                    nowEpochMillis = nowEpochMillis,
                    onClick = { onOpenLetter(featured.id) },
                )
            } else {
                QuietHeroCard()
            }
        }

        item {
            PrimaryButton(
                label = "Write a letter",
                onClick = onCompose,
                icon = MvIconKind.SEND,
            )
        }

        if (travelling.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "On their way",
                    onSeeAll = onSeeAllLetters,
                )
            }
            items(travelling.take(2), key = { it.id }) { letter ->
                LetterCard(
                    letter = letter,
                    nowEpochMillis = nowEpochMillis,
                    onClick = { onOpenLetter(letter.id) },
                )
            }
        }

        if (delivered.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recently delivered",
                    onSeeAll = onSeeAllLetters,
                )
            }
            items(delivered.take(2), key = { it.id }) { letter ->
                LetterCard(
                    letter = letter,
                    nowEpochMillis = nowEpochMillis,
                    onClick = { onOpenLetter(letter.id) },
                )
            }
        }

        item { ClosingNote() }
    }
}

@Composable
private fun HomeHeader(
    unreadUpdates: Int,
    onOpenNotifications: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            SectionLabel("Mailventure")
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Letters that\ntravel the world",
                style = MaterialTheme.typography.displayMedium,
                color = MvColors.Ink,
            )
        }
        Spacer(Modifier.width(12.dp))
        if (onOpenNotifications != null) {
            Box {
                Surface(
                    onClick = onOpenNotifications,
                    shape = CircleShape,
                    color = MvColors.Paper,
                    shadowElevation = 2.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MvColors.Sand),
                ) {
                    Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                        MvIcon(
                            kind = MvIconKind.BELL,
                            size = 25.dp,
                            tint = MvColors.Terracotta,
                            strokeWidth = 1.5.dp,
                        )
                    }
                }
                if (unreadUpdates > 0) {
                    Surface(
                        shape = CircleShape,
                        color = MvColors.Terracotta,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(22.dp),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (unreadUpdates > 9) "9+" else "$unreadUpdates",
                                style = MaterialTheme.typography.labelSmall,
                                color = MvColors.Cream,
                            )
                        }
                    }
                }
            }
        } else {
            Surface(
                shape = CircleShape,
                color = MvColors.Paper,
                shadowElevation = 2.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, MvColors.Sand),
            ) {
                Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                    MvIcon(
                        kind = MvIconKind.COMPASS,
                        size = 27.dp,
                        tint = MvColors.Terracotta,
                        strokeWidth = 1.5.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedJourneyCard(
    letter: Letter,
    nowEpochMillis: Long,
    onClick: () -> Unit,
) {
    val progress = letter.progressAt(nowEpochMillis)
    val inbox = letter.box == LetterBox.INBOX
    val counterpart = if (inbox) letter.senderName else letter.recipientName
    Postcard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("In transit")
            Spacer(Modifier.weight(1f))
            Text(
                text = formatEta(letter.remainingMillisAt(nowEpochMillis)),
                style = MaterialTheme.typography.labelSmall,
                color = MvColors.Terracotta,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (inbox) "From $counterpart" else "To $counterpart",
            style = MaterialTheme.typography.headlineMedium,
            color = MvColors.Ink,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "${letter.origin.name} → ${letter.destination.name}",
            style = MaterialTheme.typography.bodyMedium,
            color = MvColors.InkSoft,
        )
        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(18.dp)),
        ) {
            WorldMap(
                letter = letter,
                nowEpochMillis = nowEpochMillis,
                interactive = false,
                showLabels = false,
                showCompass = false,
            )
        }
        Spacer(Modifier.height(14.dp))
        RouteProgress(progress = progress)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TagChip(letter.transport.displayName)
            Spacer(Modifier.width(8.dp))
            TagChip(letter.personality.displayName)
            Spacer(Modifier.weight(1f))
            Text(
                text = "Follow",
                style = MaterialTheme.typography.labelLarge,
                color = MvColors.Terracotta,
            )
            Spacer(Modifier.width(2.dp))
            MvIcon(
                kind = MvIconKind.CHEVRON_RIGHT,
                size = 14.dp,
                tint = MvColors.Terracotta,
            )
        }
    }
}

@Composable
private fun QuietHeroCard() {
    Postcard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("A blank page")
            Spacer(Modifier.weight(1f))
            MvIcon(MvIconKind.COMPASS, size = 20.dp, tint = MvColors.SandDeep)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Every letter begins with a journey.",
            style = MaterialTheme.typography.headlineSmall,
            color = MvColors.Ink,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Choose a recipient, a route and a messenger. Then let the story unfold.",
            style = MaterialTheme.typography.bodyMedium,
            color = MvColors.InkSoft,
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    onSeeAll: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MvColors.Ink,
        )
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier.clickable(onClick = onSeeAll),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "See all",
                style = MaterialTheme.typography.labelLarge,
                color = MvColors.Terracotta,
            )
            Spacer(Modifier.width(2.dp))
            MvIcon(MvIconKind.CHEVRON_RIGHT, size = 14.dp, tint = MvColors.Terracotta)
        }
    }
}

@Composable
private fun ClosingNote() {
    Postcard(color = MvColors.PaperDeep) {
        SectionLabel("A note from the road")
        Spacer(Modifier.height(8.dp))
        Text(
            text = "“The journey is the letter.”",
            style = MaterialTheme.typography.headlineSmall,
            color = MvColors.Ink,
            fontStyle = FontStyle.Italic,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Every route is a story waiting to be told.",
            style = MaterialTheme.typography.bodyMedium,
            color = MvColors.InkSoft,
        )
    }
}
