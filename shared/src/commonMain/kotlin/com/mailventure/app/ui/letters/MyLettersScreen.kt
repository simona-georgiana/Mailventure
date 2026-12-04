package com.mailventure.app.ui.letters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mailventure.app.design.EmptyState
import com.mailventure.app.design.MvColors
import com.mailventure.app.design.MvIconButton
import com.mailventure.app.design.MvIconKind
import com.mailventure.app.design.PrimaryButton
import com.mailventure.app.design.ScreenHeader
import com.mailventure.app.design.SegmentedTabs
import com.mailventure.app.model.Letter
import com.mailventure.app.model.LetterBox
import com.mailventure.app.ui.components.LetterCard

@Composable
fun MyLettersScreen(
    letters: List<Letter>,
    nowEpochMillis: Long,
    onCompose: () -> Unit,
    onOpenLetter: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(0) }

    val inbox = letters
        .filter { it.box == LetterBox.INBOX }
        .sortedByDescending { it.createdAtEpochMillis }
    val outbox = letters
        .filter { it.box == LetterBox.OUTBOX }
        .sortedByDescending { it.createdAtEpochMillis }
    val shown = if (selectedTab == 0) inbox else outbox

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(
                start = 20.dp,
                end = 20.dp,
                top = 14.dp,
                bottom = 0.dp,
            ),
        ) {
            ScreenHeader(
                title = "Letters",
                subtitle = "Letters you receive and letters you send.",
                trailing = {
                    MvIconButton(
                        icon = MvIconKind.PLUS,
                        onClick = onCompose,
                        contentColor = MvColors.Terracotta,
                    )
                },
            )
            Spacer(Modifier.height(18.dp))
            SegmentedTabs(
                options = listOf("Inbox", "Outbox"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
            )
            Spacer(Modifier.height(6.dp))
        }

        if (shown.isEmpty()) {
            EmptyState(
                icon = MvIconKind.MAIL,
                title = if (selectedTab == 0) "Your inbox is quiet" else "No letters sent yet",
                body = if (selectedTab == 0) {
                    "When someone sends you a letter, it will travel here and arrive sealed."
                } else {
                    "Write your first letter and follow its journey across the map."
                },
                action = if (selectedTab == 1) {
                    {
                        PrimaryButton(
                            label = "Write a letter",
                            onClick = onCompose,
                            icon = MvIconKind.SEND,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    null
                },
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    val travellingCount = shown.count { !it.isDeliveredAt(nowEpochMillis) }
                    Text(
                        text = if (selectedTab == 0) {
                            "${shown.size} in your inbox · $travellingCount still travelling"
                        } else {
                            "${shown.size} sent · $travellingCount on the way"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MvColors.InkSoft,
                    )
                }
                items(shown, key = { it.id }) { letter ->
                    LetterCard(
                        letter = letter,
                        nowEpochMillis = nowEpochMillis,
                        onClick = { onOpenLetter(letter.id) },
                    )
                }
            }
        }
    }
}
