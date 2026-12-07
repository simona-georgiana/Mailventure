package com.mailventure.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mailventure.app.data.LetterRepository
import com.mailventure.app.data.NotificationStore
import com.mailventure.app.design.EmptyState
import com.mailventure.app.design.MvColors
import com.mailventure.app.design.MvIcon
import com.mailventure.app.design.MvIconKind
import com.mailventure.app.design.PaperBackground
import com.mailventure.app.design.ScreenHeader
import com.mailventure.app.domain.countUnreadUpdates
import com.mailventure.app.domain.journeyUpdates
import com.mailventure.app.model.Profile
import com.mailventure.app.ui.compose.ComposeLetterScreen
import com.mailventure.app.ui.home.HomeScreen
import com.mailventure.app.ui.letters.MyLettersScreen
import com.mailventure.app.ui.map.JourneyScreen
import com.mailventure.app.ui.notifications.NotificationsScreen
import com.mailventure.app.ui.profile.ProfileScreen
import com.mailventure.app.util.PlatformBackHandler
import com.mailventure.app.util.rememberNow
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Home : Screen
    data object Letters : Screen
    data object Profile : Screen
    data object Compose : Screen
    data object Notifications : Screen
    data class Journey(val letterId: String) : Screen
}

enum class MainTab(
    val label: String,
    val icon: MvIconKind,
) {
    HOME("Home", MvIconKind.HOME),
    LETTERS("Letters", MvIconKind.MAIL),
    PROFILE("Profile", MvIconKind.PERSON),
}

class AppNavigator {
    var current by mutableStateOf<Screen>(Screen.Home)
        private set

    private val backStack = mutableStateListOf<Screen>()

    fun open(screen: Screen) {
        backStack.add(current)
        current = screen
    }

    fun replace(screen: Screen) {
        current = screen
    }

    fun back(): Boolean {
        if (backStack.isEmpty()) return false
        current = backStack.removeAt(backStack.lastIndex)
        return true
    }

    fun switchTab(tab: MainTab) {
        backStack.clear()
        current = when (tab) {
            MainTab.HOME -> Screen.Home
            MainTab.LETTERS -> Screen.Letters
            MainTab.PROFILE -> Screen.Profile
        }
    }

    fun currentTab(): MainTab? = when (current) {
        Screen.Home -> MainTab.HOME
        Screen.Letters -> MainTab.LETTERS
        Screen.Profile -> MainTab.PROFILE
        else -> null
    }
}

@Composable
fun MailventureApp(
    repository: LetterRepository,
    navigator: AppNavigator,
    profile: Profile?,
    bannerText: String?,
    bannerActionLabel: String? = null,
    onBannerAction: (() -> Unit)? = null,
    onSignOut: (() -> Unit)?,
    profileSearch: (suspend (String) -> List<Profile>)?,
    notificationStore: NotificationStore,
    nowIntervalMillis: Long = 10_000L,
) {
    val letters by repository.letters.collectAsState()
    val refreshing by repository.isRefreshing.collectAsState()
    val nowEpochMillis = rememberNow(intervalMillis = nowIntervalMillis)
    val current = navigator.current
    val currentTab = navigator.currentTab()
    val scope = rememberCoroutineScope()

    val updates = remember(letters, nowEpochMillis) {
        journeyUpdates(letters, nowEpochMillis)
    }
    var lastSeenUpdate by remember { mutableStateOf(notificationStore.lastSeenEpochMillis()) }
    val unreadUpdates = remember(updates, lastSeenUpdate, nowEpochMillis) {
        countUnreadUpdates(updates, lastSeenUpdate, nowEpochMillis)
    }

    LaunchedEffect(current, nowEpochMillis, updates.size) {
        if (current == Screen.Notifications) {
            lastSeenUpdate = nowEpochMillis
            notificationStore.markSeen(nowEpochMillis)
        }
    }

    var sending by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf<String?>(null) }

    PlatformBackHandler(enabled = current != Screen.Home) {
        navigator.back()
    }

    PaperBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                currentTab?.let { tab ->
                    MvBottomBar(
                        selected = tab,
                        onSelect = navigator::switchTab,
                    )
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (bannerText != null) {
                    DemoBanner(
                        text = bannerText,
                        actionLabel = bannerActionLabel,
                        onAction = onBannerAction,
                    )
                }
                Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                    AnimatedContent(
                        targetState = current,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220)) togetherWith
                                fadeOut(animationSpec = tween(140))
                        },
                        label = "screen",
                    ) { screen ->
                        when (screen) {
                            Screen.Home -> HomeScreen(
                                letters = letters,
                                nowEpochMillis = nowEpochMillis,
                                onCompose = {
                                    sendError = null
                                    navigator.open(Screen.Compose)
                                },
                                onOpenLetter = { navigator.open(Screen.Journey(it)) },
                                onSeeAllLetters = { navigator.switchTab(MainTab.LETTERS) },
                                unreadUpdates = unreadUpdates,
                                onOpenNotifications = {
                                    lastSeenUpdate = nowEpochMillis
                                    notificationStore.markSeen(nowEpochMillis)
                                    navigator.open(Screen.Notifications)
                                },
                            )

                            Screen.Letters -> MyLettersScreen(
                                letters = letters,
                                nowEpochMillis = nowEpochMillis,
                                onCompose = {
                                    sendError = null
                                    navigator.open(Screen.Compose)
                                },
                                onOpenLetter = { navigator.open(Screen.Journey(it)) },
                            )

                            Screen.Profile -> ProfileScreen(
                                letters = letters,
                                profile = profile,
                                onSignOut = onSignOut,
                            )

                            Screen.Notifications -> NotificationsScreen(
                                updates = updates,
                                nowEpochMillis = nowEpochMillis,
                                onBack = { navigator.back() },
                                onOpenLetter = { navigator.open(Screen.Journey(it)) },
                            )

                            Screen.Compose -> ComposeLetterScreen(
                                onBack = { navigator.back() },
                                onSend = { draft ->
                                    scope.launch {
                                        sending = true
                                        sendError = null
                                        val result = repository.send(draft)
                                        sending = false
                                        result
                                            .onSuccess { letter ->
                                                navigator.replace(Screen.Journey(letter.id))
                                            }
                                            .onFailure { error ->
                                                sendError = error.message
                                                    ?: "Could not send the letter."
                                            }
                                    }
                                },
                                profileSearch = profileSearch,
                                isSending = sending,
                                sendError = sendError,
                            )

                            is Screen.Journey -> {
                                val letter = letters.firstOrNull { it.id == screen.letterId }
                                if (letter != null) {
                                    JourneyScreen(
                                        letter = letter,
                                        nowEpochMillis = nowEpochMillis,
                                        onBack = { navigator.back() },
                                        onRefresh = {
                                            scope.launch { repository.refresh() }
                                        },
                                    )
                                } else {
                                    MissingLetter(onBack = { navigator.back() })
                                }
                            }
                        }
                    }
                }
                if (refreshing && letters.isNotEmpty()) {
                    // The periodic refresh is intentionally quiet; no blocking spinner.
                }
            }
        }
    }
}

@Composable
private fun DemoBanner(
    text: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        color = MvColors.Gold.copy(alpha = 0.18f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MvIcon(
                kind = MvIconKind.SPARKLE,
                size = 14.dp,
                tint = MvColors.TerracottaDark,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = MvColors.TerracottaDark,
            )
            if (actionLabel != null && onAction != null) {
                TextButton(onClick = onAction) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MvColors.TerracottaDark,
                    )
                }
            }
        }
    }
}

@Composable
private fun MvBottomBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
) {
    Surface(
        color = MvColors.Paper,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, MvColors.Sand),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MainTab.entries.forEach { tab ->
                val isSelected = tab == selected
                Surface(
                    onClick = { onSelect(tab) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) MvColors.PaperDeep else Color.Transparent,
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MvIcon(
                            kind = tab.icon,
                            size = 21.dp,
                            tint = if (isSelected) MvColors.Terracotta else MvColors.InkSoft,
                            strokeWidth = if (isSelected) 1.9.dp else 1.6.dp,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) MvColors.Terracotta else MvColors.InkSoft,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MissingLetter(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(14.dp))
        ScreenHeader(
            title = "Letter",
            onBack = onBack,
        )
        EmptyState(
            icon = MvIconKind.MAIL,
            title = "Letter not found",
            body = "This journey is no longer available on this device.",
        )
    }
}
