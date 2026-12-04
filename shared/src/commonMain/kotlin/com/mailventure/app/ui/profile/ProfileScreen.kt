package com.mailventure.app.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mailventure.app.design.MvColors
import com.mailventure.app.design.MvIcon
import com.mailventure.app.design.MvIconKind
import com.mailventure.app.design.Postcard
import com.mailventure.app.design.ScreenHeader
import com.mailventure.app.design.SectionLabel
import com.mailventure.app.domain.JourneyMath
import com.mailventure.app.model.Letter
import com.mailventure.app.model.Profile
import com.mailventure.app.util.formatDistance

@Composable
fun ProfileScreen(
    letters: List<Letter>,
    profile: Profile?,
    onSignOut: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var notificationsEnabled by remember { mutableStateOf(true) }
    var soundsEnabled by remember { mutableStateOf(true) }
    var dialog by remember { mutableStateOf<InfoDialog?>(null) }

    val totalDistance = letters.sumOf {
        JourneyMath.distanceKm(it.origin, it.destination)
    }
    val countries = letters.map { it.destination.country }.distinct().size
    val displayName = profile?.displayName ?: "Traveler"
    val handle = profile?.handle

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        ScreenHeader(
            title = "Profile",
            subtitle = "Your travelling identity.",
        )

        Postcard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MvColors.Terracotta,
                    modifier = Modifier.size(64.dp),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = profile?.initials ?: "MV",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MvColors.Cream,
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MvColors.Ink,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (handle != null) "@$handle" else "Collector of slow letters",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MvColors.InkSoft,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProfileStat(
                    value = letters.size.toString(),
                    label = "Letters",
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier
                        .width(1.dp)
                        .height(34.dp)
                        .background(MvColors.Sand),
                )
                ProfileStat(
                    value = formatDistance(totalDistance),
                    label = "Travelled",
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier
                        .width(1.dp)
                        .height(34.dp)
                        .background(MvColors.Sand),
                )
                ProfileStat(
                    value = countries.toString(),
                    label = "Countries",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        SectionLabel("Preferences")
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsToggleRow(
                icon = MvIconKind.BELL,
                title = "Journey notifications",
                subtitle = "Milestones, events and arrivals.",
                checked = notificationsEnabled,
                onCheckedChange = { notificationsEnabled = it },
            )
            SettingsToggleRow(
                icon = MvIconKind.SPARKLE,
                title = "Journey sounds",
                subtitle = "A soft chime when something happens.",
                checked = soundsEnabled,
                onCheckedChange = { soundsEnabled = it },
            )
        }

        SectionLabel("About")
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsLinkRow(
                icon = MvIconKind.MAP,
                title = "About Mailventure",
                subtitle = "Version 1.0.0",
                onClick = {
                    dialog = InfoDialog(
                        title = "About Mailventure",
                        body = "Mailventure turns a letter into a journey. " +
                            "Choose a route and a messenger, then follow the story " +
                            "as it unfolds across the map.",
                    )
                },
            )
            SettingsLinkRow(
                icon = MvIconKind.SETTINGS,
                title = "Privacy",
                subtitle = "How your letters are stored.",
                onClick = {
                    dialog = InfoDialog(
                        title = "Privacy",
                        body = "Your letters are stored on a private Mailventure backend. " +
                            "Only you and the recipient can read them, and the recipient " +
                            "cannot read a letter until its journey ends. Your email is " +
                            "never shown to other travellers.",
                    )
                },
            )
            if (onSignOut != null) {
                SettingsLinkRow(
                    icon = MvIconKind.PERSON,
                    title = "Sign out",
                    subtitle = "Leave this device signed in as someone else.",
                    onClick = onSignOut,
                )
            }
        }

        Text(
            text = "Made for the long way round.",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            color = MvColors.InkSoft,
            textAlign = TextAlign.Center,
        )
    }

    val currentDialog = dialog
    if (currentDialog != null) {
        AlertDialog(
            onDismissRequest = { dialog = null },
            title = {
                Text(
                    text = currentDialog.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MvColors.Ink,
                )
            },
            text = {
                Text(
                    text = currentDialog.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MvColors.InkSoft,
                )
            },
            confirmButton = {
                TextButton(onClick = { dialog = null }) {
                    Text("Close", color = MvColors.Terracotta)
                }
            },
            containerColor = MvColors.Paper,
        )
    }
}

@Composable
private fun ProfileStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = MvColors.Ink,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MvColors.InkSoft,
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: MvIconKind,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MvColors.Paper,
        border = BorderStroke(1.dp, MvColors.Sand),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsIcon(icon)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MvColors.Ink,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MvColors.InkSoft,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MvColors.Cream,
                    checkedTrackColor = MvColors.Terracotta,
                    uncheckedThumbColor = MvColors.Paper,
                    uncheckedTrackColor = MvColors.SandDeep,
                ),
            )
        }
    }
}

@Composable
private fun SettingsLinkRow(
    icon: MvIconKind,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MvColors.Paper,
        border = BorderStroke(1.dp, MvColors.Sand),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsIcon(icon)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MvColors.Ink,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MvColors.InkSoft,
                )
            }
            MvIcon(
                kind = MvIconKind.CHEVRON_RIGHT,
                size = 16.dp,
                tint = MvColors.InkSoft,
            )
        }
    }
}

@Composable
private fun SettingsIcon(icon: MvIconKind) {
    Surface(
        shape = CircleShape,
        color = MvColors.PaperDeep,
        modifier = Modifier.size(36.dp),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            MvIcon(icon, size = 17.dp, tint = MvColors.Terracotta)
        }
    }
}

private data class InfoDialog(
    val title: String,
    val body: String,
)
