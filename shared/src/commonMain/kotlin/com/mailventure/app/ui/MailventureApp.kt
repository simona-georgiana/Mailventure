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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mailventure.app.data.LetterRepository
import com.mailventure.app.design.EmptyState
import com.mailventure.app.design.MvColors
import com.mailventure.app.design.MvIcon
import com.mailventure.app.design.MvIconKind
import com.mailventure.app.design.PaperBackground
import com.mailventure.app.design.ScreenHeader
import com.mailventure.app.ui.compose.ComposeLetterScreen
import com.mailventure.app.ui.home.HomeScreen
import com.mailventure.app.ui.letters.MyLettersScreen
import com.mailventure.app.ui.map.JourneyScreen
import com.mailventure.app.ui.profile.ProfileScreen
import com.mailventure.app.util.PlatformBackHandler
import com.mailventure.app.util.rememberNow

sealed interface Screen {
    data object Home : Screen
    data object Letters : Screen
    data object Profile : Screen
    data object Compose : Screen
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
) {
    val letters by repository.letters.collectAsState()
    val nowEpochMillis = rememberNow(intervalMillis = 10_000L)
    val current = navigator.current
    val currentTab = navigator.currentTab()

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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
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
                            onCompose = { navigator.open(Screen.Compose) },
                            onOpenLetter = { navigator.open(Screen.Journey(it)) },
                            onSeeAllLetters = { navigator.switchTab(MainTab.LETTERS) },
                        )

                        Screen.Letters -> MyLettersScreen(
                            letters = letters,
                            nowEpochMillis = nowEpochMillis,
                            onCompose = { navigator.open(Screen.Compose) },
                            onOpenLetter = { navigator.open(Screen.Journey(it)) },
                        )

                        Screen.Profile -> ProfileScreen(letters = letters)

                        Screen.Compose -> ComposeLetterScreen(
                            onBack = { navigator.back() },
                            onSend = { letter ->
                                repository.add(letter)
                                navigator.replace(Screen.Journey(letter.id))
                            },
                        )

                        is Screen.Journey -> {
                            val letter = letters.firstOrNull { it.id == screen.letterId }
                            if (letter != null) {
                                JourneyScreen(
                                    letter = letter,
                                    nowEpochMillis = nowEpochMillis,
                                    onBack = { navigator.back() },
                                )
                            } else {
                                MissingLetter(onBack = { navigator.back() })
                            }
                        }
                    }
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
