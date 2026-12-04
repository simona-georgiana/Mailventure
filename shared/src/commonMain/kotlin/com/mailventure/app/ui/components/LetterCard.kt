package com.mailventure.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mailventure.app.design.MvColors
import com.mailventure.app.design.Postcard
import com.mailventure.app.design.RouteProgress
import com.mailventure.app.design.SectionLabel
import com.mailventure.app.design.StampBadge
import com.mailventure.app.design.TagChip
import com.mailventure.app.model.Letter
import com.mailventure.app.model.LetterBox
import com.mailventure.app.util.formatEta
import com.mailventure.app.util.formatProgress

@Composable
fun StatusChip(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MvColors.Paper.copy(alpha = 0.94f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(6.dp)
                    .background(color, CircleShape),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MvColors.Ink,
            )
        }
    }
}

@Composable
fun LetterCard(
    letter: Letter,
    nowEpochMillis: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val delivered = letter.isDeliveredAt(nowEpochMillis)
    val progress = letter.progressAt(nowEpochMillis)
    val inbox = letter.box == LetterBox.INBOX
    val counterpart = if (inbox) letter.senderName else letter.recipientName

    Postcard(
        onClick = onClick,
        modifier = modifier,
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                SectionLabel(
                    text = when {
                        !delivered -> if (inbox) "Incoming" else "Travelling"
                        inbox && !letter.contentAvailable -> "Sealed"
                        else -> "Delivered"
                    },
                    color = if (delivered) MvColors.Sage else MvColors.Terracotta,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (inbox) "From $counterpart" else "To $counterpart",
                    style = MaterialTheme.typography.titleLarge,
                    color = MvColors.Ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${letter.origin.name} → ${letter.destination.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MvColors.InkSoft,
                )
            }
            StampBadge(letter.transport.displayName)
        }

        Spacer(Modifier.height(14.dp))
        RouteProgress(progress = progress)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            Text(
                text = if (delivered) "Arrived" else "${formatProgress(progress)} of the way",
                style = MaterialTheme.typography.bodySmall,
                color = MvColors.InkSoft,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (delivered) {
                    "Delivered"
                } else {
                    formatEta(letter.remainingMillisAt(nowEpochMillis))
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (delivered) MvColors.Sage else MvColors.Terracotta,
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TagChip(letter.personality.displayName)
            TagChip(letter.adventureLevel.displayName)
        }
    }
}
