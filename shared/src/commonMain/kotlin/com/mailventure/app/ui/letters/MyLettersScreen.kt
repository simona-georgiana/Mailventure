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

    val travelling = letters
        .filter { !it.isDeliveredAt(nowEpochMillis) }
        .sortedBy { it.journeyEndEpochMillis }
    val delivered = letters
        .filter { it.isDeliveredAt(nowEpochMillis) }
        .sortedByDescending { it.journeyEndEpochMillis }
    val shown = if (selectedTab == 0) travelling else delivered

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
                title = "My Letters",
                subtitle = "Every journey you have sent.",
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
                options = listOf("Travelling", "Delivered"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
            )
            Spacer(Modifier.height(6.dp))
        }

        if (shown.isEmpty()) {
            EmptyState(
                icon = MvIconKind.MAIL,
                title = if (selectedTab == 0) "No letters on the road" else "No delivered letters yet",
                body = if (selectedTab == 0) {
                    "Write your first letter and follow its journey across the map."
                } else {
                    "Delivered letters and their complete stories will appear here."
                },
                action = if (selectedTab == 0) {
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
                    Text(
                        text = if (selectedTab == 0) {
                            "${travelling.size} on the way"
                        } else {
                            "${delivered.size} safely delivered"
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
