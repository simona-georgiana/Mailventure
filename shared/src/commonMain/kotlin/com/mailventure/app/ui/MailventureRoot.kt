package com.mailventure.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.mailventure.app.AppContainer
import com.mailventure.app.demo.DemoAccounts
import com.mailventure.app.demo.DemoBackend
import com.mailventure.app.ui.auth.AuthScreen
import com.mailventure.app.ui.auth.HandleScreen
import com.mailventure.app.ui.auth.ProfileLoadErrorScreen
import com.mailventure.app.ui.auth.SplashScreen
import com.mailventure.app.ui.demo.DemoWelcomeScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The root gate: splash, sign in, handle onboarding, or the main app. It also
 * owns the periodic refresh that keeps two devices' journeys in sync.
 */
@Composable
fun MailventureRoot(container: AppContainer) {
    if (container.isLocalDemo) {
        LocalDemoRoot(container)
        return
    }

    val session by container.auth.session.collectAsState()
    val authReady by container.auth.isReady.collectAsState()
    val profile by container.profiles.profile.collectAsState()
    val profileLoaded by container.profiles.hasLoaded.collectAsState()
    val profileLoadError by container.profiles.loadError.collectAsState()

    val scope = rememberCoroutineScope()
    val navigator = remember { AppNavigator() }

    LaunchedEffect(Unit) {
        if (container.isConfigured) {
            container.auth.restore()
        }
    }

    LaunchedEffect(session?.userId, container.isConfigured) {
        if (!container.isConfigured) return@LaunchedEffect
        if (session == null) {
            container.profiles.clear()
            container.letters.clear()
        } else {
            container.profiles.load()
            container.letters.refresh()
        }
    }

    LaunchedEffect(session?.userId, container.isConfigured) {
        if (!container.isConfigured || session == null) return@LaunchedEffect
        while (true) {
            delay(if (container.isDemo) 5_000L else 20_000L)
            container.letters.refresh()
        }
    }

    // The demo accounts are real Supabase users. If the SQL seed was not run,
    // create their profiles on first sign-in so the one-tap flow still works.
    LaunchedEffect(session?.userId, profileLoaded, container.isDemo) {
        if (!container.isDemo || !profileLoaded) return@LaunchedEffect
        val account = DemoAccounts.byEmail(session?.email) ?: return@LaunchedEffect
        if (container.profiles.profile.value == null) {
            container.profiles.create(account.handle, account.displayName)
        }
    }

    when {
        !container.isConfigured -> MailventureApp(
            repository = container.letters,
            navigator = navigator,
            profile = null,
            bannerText = "Offline demo - connect a free backend to send real letters.",
            nowIntervalMillis = 10_000L,
            onSignOut = null,
            profileSearch = null,
            notificationStore = container.notifications,
        )

        !authReady -> SplashScreen()

        session == null -> AuthScreen(
            auth = container.auth,
            demoAccounts = if (container.isDemo && DemoBackend.isConfigured) {
                DemoAccounts.all
            } else {
                emptyList()
            },
        )

        !profileLoaded -> SplashScreen()

        profile == null && profileLoadError != null -> ProfileLoadErrorScreen(
            message = profileLoadError,
            onRetry = { scope.launch { container.profiles.load() } },
            onSignOut = { scope.launch { container.auth.signOut() } },
        )

        profile == null -> HandleScreen(
            profiles = container.profiles,
            email = session?.email.orEmpty(),
            onSignOut = { scope.launch { container.auth.signOut() } },
        )

        else -> MailventureApp(
            repository = container.letters,
            navigator = navigator,
            profile = profile,
            bannerText = if (container.isDemo) {
                "Fast demo - letters arrive in about two minutes."
            } else {
                null
            },
            nowIntervalMillis = if (container.isDemo) 1_000L else 10_000L,
            onSignOut = { scope.launch { container.auth.signOut() } },
            profileSearch = { query -> container.profiles.search(query) },
            notificationStore = container.notifications,
        )
    }
}

/**
 * The self-contained fast demo: no splash, no sign-in and no network. The
 * active traveller is just a role over one local letter store, so the judge can
 * switch sides with one tap while the journey clock keeps running.
 */
@Composable
private fun LocalDemoRoot(container: AppContainer) {
    val session = container.demoSession ?: return
    val repository = container.demoLetters ?: return
    val account by session.account.collectAsState()
    val current = account
    val navigator = remember(current?.id) { AppNavigator() }

    LaunchedEffect(current?.id) {
        if (current == null) {
            repository.clear()
            return@LaunchedEffect
        }
        repository.refresh()
        while (true) {
            delay(1_000L)
            repository.refresh()
        }
    }

    if (current == null) {
        DemoWelcomeScreen(
            onContinue = { session.signIn(it) },
            onReset = { repository.reset() },
        )
        return
    }

    val other = DemoAccounts.otherThan(current)
    key(current.id) {
        MailventureApp(
            repository = repository,
            navigator = navigator,
            profile = current.toProfile(),
            bannerText = "Fast demo · ${current.displayName} · arrivals take 90-150 s.",
            bannerActionLabel = "Switch to ${other.displayName}",
            onBannerAction = { session.signOut() },
            onSignOut = { session.signOut() },
            profileSearch = { query ->
                DemoAccounts.search(query, excludeId = current.id)
            },
            notificationStore = container.notifications,
            nowIntervalMillis = 1_000L,
        )
    }
}
