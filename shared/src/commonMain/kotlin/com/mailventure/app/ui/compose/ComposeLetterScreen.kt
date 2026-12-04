package com.mailventure.app.ui.compose

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.mailventure.app.data.Cities
import com.mailventure.app.design.GhostButton
import com.mailventure.app.design.MvColors
import com.mailventure.app.design.MvIcon
import com.mailventure.app.design.MvIconButton
import com.mailventure.app.design.MvIconKind
import com.mailventure.app.design.PersonalityGlyph
import com.mailventure.app.design.Postcard
import com.mailventure.app.design.PrimaryButton
import com.mailventure.app.design.SectionLabel
import com.mailventure.app.design.TransportGlyph
import com.mailventure.app.domain.JourneyMath
import com.mailventure.app.model.AdventureLevel
import com.mailventure.app.model.City
import com.mailventure.app.model.Letter
import com.mailventure.app.model.Personality
import com.mailventure.app.model.Transport
import com.mailventure.app.util.currentTimeMillis
import com.mailventure.app.util.formatDuration
import kotlin.random.Random

private val StepTitles = listOf("The letter", "The route", "The messenger")

private enum class CityTarget { ORIGIN, DESTINATION }

@Composable
fun ComposeLetterScreen(
    onBack: () -> Unit,
    onSend: (Letter) -> Unit,
    modifier: Modifier = Modifier,
) {
    var step by remember { mutableStateOf(0) }
    var recipient by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var origin by remember { mutableStateOf(Cities.london) }
    var destination by remember { mutableStateOf<City?>(null) }
    var transport by remember { mutableStateOf<Transport?>(null) }
    var personality by remember { mutableStateOf<Personality?>(null) }
    var adventure by remember { mutableStateOf(AdventureLevel.CURIOUS) }
    var cityTarget by remember { mutableStateOf<CityTarget?>(null) }

    val canContinue = when (step) {
        0 -> recipient.isNotBlank() && message.isNotBlank() && message.length <= 300
        1 -> destination != null && destination != origin && transport != null
        else -> personality != null
    }

    fun sendLetter() {
        val destinationCity = destination ?: return
        val chosenTransport = transport ?: return
        val chosenPersonality = personality ?: return
        val now = currentTimeMillis()
        val duration = JourneyMath.estimatedDurationMillis(
            origin = origin,
            destination = destinationCity,
            transport = chosenTransport,
            personality = chosenPersonality,
            adventureLevel = adventure,
        )
        onSend(
            Letter(
                id = "letter-$now-${Random.nextInt(1000, 10000)}",
                recipientName = recipient.trim(),
                message = message.trim(),
                origin = origin,
                destination = destinationCity,
                transport = chosenTransport,
                personality = chosenPersonality,
                adventureLevel = adventure,
                createdAtEpochMillis = now,
                journeyStartEpochMillis = now,
                journeyEndEpochMillis = now + duration,
            ),
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MvIconButton(
                icon = MvIconKind.CLOSE,
                onClick = onBack,
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                SectionLabel("New letter")
                Spacer(Modifier.height(2.dp))
                Text(
                    text = StepTitles[step],
                    style = MaterialTheme.typography.titleLarge,
                    color = MvColors.Ink,
                )
            }
            Text(
                text = "Step ${step + 1} of 3",
                style = MaterialTheme.typography.labelSmall,
                color = MvColors.InkSoft,
            )
        }

        Spacer(Modifier.height(14.dp))
        StepIndicator(currentStep = step)
        Spacer(Modifier.height(16.dp))

        AnimatedContent(
            targetState = step,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                fadeIn(animationSpec = tween(200)) togetherWith
                    fadeOut(animationSpec = tween(120))
            },
            label = "compose-step",
        ) { currentStep ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (currentStep) {
                    0 -> StepLetter(
                        recipient = recipient,
                        onRecipientChange = { recipient = it },
                        message = message,
                        onMessageChange = { if (it.length <= 300) message = it },
                    )

                    1 -> StepRoute(
                        origin = origin,
                        destination = destination,
                        transport = transport,
                        personality = personality,
                        adventure = adventure,
                        onPickOrigin = { cityTarget = CityTarget.ORIGIN },
                        onPickDestination = { cityTarget = CityTarget.DESTINATION },
                        onTransportSelected = { transport = it },
                    )

                    else -> StepMessenger(
                        recipient = recipient,
                        origin = origin,
                        destination = destination,
                        transport = transport,
                        personality = personality,
                        adventure = adventure,
                        onPersonalitySelected = { personality = it },
                        onAdventureSelected = { adventure = it },
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (step > 0) {
                GhostButton(
                    label = "Back",
                    onClick = { step -= 1 },
                    modifier = Modifier.weight(1f),
                )
            }
            PrimaryButton(
                label = if (step == 2) "Send letter" else "Continue",
                onClick = {
                    if (step == 2) {
                        sendLetter()
                    } else {
                        step += 1
                    }
                },
                modifier = Modifier.weight(1.5f),
                enabled = canContinue,
                icon = if (step == 2) MvIconKind.SEND else null,
            )
        }
    }

    val target = cityTarget
    if (target != null) {
        CityPickerSheet(
            title = if (target == CityTarget.ORIGIN) "Origin" else "Destination",
            selected = if (target == CityTarget.ORIGIN) origin else destination,
            onSelect = { city ->
                if (target == CityTarget.ORIGIN) {
                    origin = city
                } else {
                    destination = city
                }
                cityTarget = null
            },
            onDismiss = { cityTarget = null },
        )
    }
}

@Composable
private fun StepIndicator(currentStep: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(3) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (index <= currentStep) MvColors.Terracotta else MvColors.Sand,
                    ),
            )
        }
    }
}

@Composable
private fun StepLetter(
    recipient: String,
    onRecipientChange: (String) -> Unit,
    message: String,
    onMessageChange: (String) -> Unit,
) {
    SectionLabel("The letter")
    Text(
        text = "Who is this letter for?",
        style = MaterialTheme.typography.headlineMedium,
        color = MvColors.Ink,
    )
    Text(
        text = "Write something worth the wait.",
        style = MaterialTheme.typography.bodyMedium,
        color = MvColors.InkSoft,
    )

    MvTextField(
        value = recipient,
        onValueChange = onRecipientChange,
        label = "Recipient's name",
        placeholder = "e.g. Amelia",
        singleLine = true,
    )

    MvTextField(
        value = message,
        onValueChange = onMessageChange,
        label = "Your message",
        placeholder = "Dear ...",
        minLines = 6,
        maxLines = 9,
        supporting = {
            Text(
                text = "${message.length} / 300",
                style = MaterialTheme.typography.labelSmall,
                color = if (message.length >= 280) MvColors.Terracotta else MvColors.InkSoft,
            )
        },
    )

    if (recipient.isNotBlank() || message.isNotBlank()) {
        Postcard(color = MvColors.PaperDeep) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Preview")
                Spacer(Modifier.weight(1f))
                Text(
                    text = "A letter",
                    style = MaterialTheme.typography.labelSmall,
                    color = MvColors.InkSoft,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "To ${recipient.ifBlank { "..." }}",
                style = MaterialTheme.typography.titleLarge,
                color = MvColors.Ink,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message.ifBlank { "Your words will appear here." },
                style = MaterialTheme.typography.bodyLarge,
                color = MvColors.Ink,
                fontStyle = FontStyle.Italic,
            )
        }
    }
}

@Composable
private fun StepRoute(
    origin: City,
    destination: City?,
    transport: Transport?,
    personality: Personality?,
    adventure: AdventureLevel,
    onPickOrigin: () -> Unit,
    onPickDestination: () -> Unit,
    onTransportSelected: (Transport) -> Unit,
) {
    SectionLabel("The route")
    Text(
        text = "Where does it travel?",
        style = MaterialTheme.typography.headlineMedium,
        color = MvColors.Ink,
    )

    CitySelectorCard(
        label = "From",
        city = origin,
        placeholder = "Choose an origin",
        onClick = onPickOrigin,
    )
    CitySelectorCard(
        label = "To",
        city = destination,
        placeholder = "Choose a destination",
        onClick = onPickDestination,
    )

    if (destination != null && destination == origin) {
        Text(
            text = "Origin and destination must be different.",
            style = MaterialTheme.typography.bodySmall,
            color = MvColors.Postmark,
        )
    }

    Spacer(Modifier.height(2.dp))
    SectionLabel("Transport")
    Text(
        text = "How should it travel?",
        style = MaterialTheme.typography.headlineSmall,
        color = MvColors.Ink,
    )

    val destinationCity = destination
    Transport.entries.chunked(2).forEach { row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            row.forEach { option ->
                TransportOption(
                    transport = option,
                    selected = transport == option,
                    durationLabel = if (destinationCity != null && destinationCity != origin) {
                        formatDuration(
                            JourneyMath.estimatedDurationMillis(
                                origin = origin,
                                destination = destinationCity,
                                transport = option,
                                personality = personality ?: Personality.REGULAR,
                                adventureLevel = adventure,
                            ),
                        )
                    } else {
                        null
                    },
                    onClick = { onTransportSelected(option) },
                    modifier = Modifier.weight(1f),
                )
            }
            if (row.size == 1) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StepMessenger(
    recipient: String,
    origin: City,
    destination: City?,
    transport: Transport?,
    personality: Personality?,
    adventure: AdventureLevel,
    onPersonalitySelected: (Personality) -> Unit,
    onAdventureSelected: (AdventureLevel) -> Unit,
) {
    SectionLabel("The messenger")
    Text(
        text = "Who carries your letter?",
        style = MaterialTheme.typography.headlineMedium,
        color = MvColors.Ink,
    )

    Personality.entries.forEach { option ->
        PersonalityOption(
            personality = option,
            selected = personality == option,
            onClick = { onPersonalitySelected(option) },
        )
    }

    Spacer(Modifier.height(2.dp))
    SectionLabel("Adventure level")
    Text(
        text = "How eventful should the journey be?",
        style = MaterialTheme.typography.headlineSmall,
        color = MvColors.Ink,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AdventureLevel.entries.forEachIndexed { index, level ->
            AdventureOption(
                level = level,
                sparkles = index + 1,
                selected = adventure == level,
                onClick = { onAdventureSelected(level) },
                modifier = Modifier.weight(1f),
            )
        }
    }
    Text(
        text = adventure.description,
        style = MaterialTheme.typography.bodySmall,
        color = MvColors.InkSoft,
    )

    Spacer(Modifier.height(2.dp))
    SectionLabel("Review")
    Postcard(color = MvColors.PaperDeep) {
        ReviewRow("To", recipient.ifBlank { "—" })
        ReviewRow(
            "Route",
            if (destination != null) {
                "${origin.name} → ${destination.name}"
            } else {
                "—"
            },
        )
        ReviewRow("Transport", transport?.displayName ?: "—")
        ReviewRow("Messenger", personality?.displayName ?: "—")
        ReviewRow("Adventure", adventure.displayName)
        val estimated = if (destination != null && transport != null && personality != null) {
            formatDuration(
                JourneyMath.estimatedDurationMillis(
                    origin = origin,
                    destination = destination,
                    transport = transport,
                    personality = personality,
                    adventureLevel = adventure,
                ),
            )
        } else {
            "—"
        }
        ReviewRow("Estimated journey", estimated)
    }
}

@Composable
private fun MvTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = 1,
    supporting: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = if (placeholder != null) {
            { Text(placeholder, color = MvColors.InkSoft) }
        } else {
            null
        },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        shape = RoundedCornerShape(16.dp),
        supportingText = supporting,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MvColors.Terracotta,
            unfocusedBorderColor = MvColors.SandDeep,
            focusedLabelColor = MvColors.Terracotta,
            unfocusedLabelColor = MvColors.InkSoft,
            cursorColor = MvColors.Terracotta,
            focusedContainerColor = MvColors.Paper,
            unfocusedContainerColor = MvColors.Paper,
        ),
    )
}

@Composable
private fun CitySelectorCard(
    label: String,
    city: City?,
    placeholder: String,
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
            Surface(
                shape = CircleShape,
                color = MvColors.PaperDeep,
                modifier = Modifier.size(38.dp),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    MvIcon(MvIconKind.PIN, size = 18.dp, tint = MvColors.Terracotta)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                SectionLabel(label, color = MvColors.InkSoft)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = city?.label ?: placeholder,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (city != null) MvColors.Ink else MvColors.InkSoft,
                )
            }
            MvIcon(MvIconKind.CHEVRON_RIGHT, size = 16.dp, tint = MvColors.InkSoft)
        }
    }
}

@Composable
private fun TransportOption(
    transport: Transport,
    selected: Boolean,
    durationLabel: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 108.dp),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MvColors.PrimaryContainer else MvColors.Paper,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) MvColors.Terracotta else MvColors.Sand,
        ),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TransportGlyph(
                    transport = transport,
                    size = 27.dp,
                    tint = if (selected) MvColors.Terracotta else MvColors.Ink,
                )
                Spacer(Modifier.weight(1f))
                if (selected) {
                    MvIcon(MvIconKind.CHECK, size = 16.dp, tint = MvColors.Terracotta)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = transport.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = MvColors.Ink,
            )
            if (durationLabel != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "about $durationLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MvColors.InkSoft,
                )
            }
        }
    }
}

@Composable
private fun PersonalityOption(
    personality: Personality,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MvColors.PrimaryContainer else MvColors.Paper,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) MvColors.Terracotta else MvColors.Sand,
        ),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MvColors.PaperDeep,
                modifier = Modifier.size(44.dp),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    PersonalityGlyph(
                        personality = personality,
                        size = 23.dp,
                        tint = if (selected) MvColors.Terracotta else MvColors.Ink,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = personality.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MvColors.Ink,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = personality.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MvColors.InkSoft,
                )
            }
            if (selected) {
                MvIcon(MvIconKind.CHECK, size = 18.dp, tint = MvColors.Terracotta)
            }
        }
    }
}

@Composable
private fun AdventureOption(
    level: AdventureLevel,
    sparkles: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MvColors.PrimaryContainer else MvColors.Paper,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) MvColors.Terracotta else MvColors.Sand,
        ),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                repeat(sparkles) {
                    MvIcon(
                        kind = MvIconKind.SPARKLE,
                        size = 12.dp,
                        tint = if (selected) MvColors.Terracotta else MvColors.InkSoft,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = level.displayName,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MvColors.TerracottaDark else MvColors.Ink,
            )
        }
    }
}

@Composable
private fun ReviewRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MvColors.InkSoft,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MvColors.Ink,
        )
    }
}
