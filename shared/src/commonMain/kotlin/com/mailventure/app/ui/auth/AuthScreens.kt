package com.mailventure.app.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mailventure.app.data.auth.AuthRepository
import com.mailventure.app.data.profile.ProfileRepository
import com.mailventure.app.demo.DemoAccount
import com.mailventure.app.design.MvColors
import com.mailventure.app.design.MvTextField
import com.mailventure.app.design.PaperBackground
import com.mailventure.app.design.Postcard
import com.mailventure.app.design.PrimaryButton
import com.mailventure.app.design.SectionLabel
import kotlinx.coroutines.launch

private enum class AuthMode { SIGN_IN, SIGN_UP }

@Composable
fun AuthScreen(
    auth: AuthRepository,
    demoAccounts: List<DemoAccount> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val busy by auth.busy.collectAsState()
    val error by auth.error.collectAsState()
    val scope = rememberCoroutineScope()
    val isDemo = demoAccounts.isNotEmpty()

    var mode by remember { mutableStateOf(AuthMode.SIGN_IN) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val isSignIn = mode == AuthMode.SIGN_IN

    PaperBackground {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Mailventure")
                Text(
                    text = "Letters that travel the world",
                    style = MaterialTheme.typography.displayMedium,
                    color = MvColors.Ink,
                )
                Text(
                    text = if (isDemo) {
                        "This is the fast demo build. Journeys are shortened by a " +
                            "separate backend, so the sealed letter arrives in minutes."
                    } else {
                        "Sign in to send a letter to someone far away. " +
                            "Your words stay sealed until the journey ends."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MvColors.InkSoft,
                )
            }

            if (isDemo) {
                Postcard {
                    SectionLabel("Demo mode")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Two real travellers, one isolated backend",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MvColors.Ink,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Ada and Sam are real Supabase accounts in the demo " +
                            "project. Sign in as either side to show the sealed letter " +
                            "and the arrival unlock on one device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MvColors.InkSoft,
                    )
                    Spacer(Modifier.height(16.dp))
                    demoAccounts.forEachIndexed { index, account ->
                        PrimaryButton(
                            label = "Continue as ${account.displayName} · ${account.role}",
                            onClick = {
                                scope.launch {
                                    auth.signIn(account.email, account.password)
                                }
                            },
                            enabled = !busy,
                        )
                        if (index != demoAccounts.lastIndex) {
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                    if (error != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = error.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MvColors.Postmark,
                        )
                    }
                }
            }

            Postcard {
                SectionLabel(
                    when {
                        isDemo -> "Or sign in manually"
                        isSignIn -> "Welcome back"
                        else -> "A new traveller"
                    },
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when {
                        isDemo -> "Sign in with a demo account"
                        isSignIn -> "Sign in"
                        else -> "Create your account"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MvColors.Ink,
                )
                Spacer(Modifier.height(16.dp))

                MvTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        auth.clearError()
                    },
                    label = "Email",
                    placeholder = "you@example.com",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                )
                Spacer(Modifier.height(12.dp))
                MvTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        auth.clearError()
                    },
                    label = "Password",
                    placeholder = "At least 6 characters",
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                )

                if (error != null && !isDemo) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MvColors.Postmark,
                    )
                }

                Spacer(Modifier.height(18.dp))
                PrimaryButton(
                    label = when {
                        busy -> "Please wait..."
                        isSignIn -> "Sign in"
                        else -> "Create account"
                    },
                    onClick = {
                        scope.launch {
                            if (isSignIn) {
                                auth.signIn(email, password)
                            } else {
                                auth.signUp(email, password)
                            }
                        }
                    },
                    enabled = !busy && email.isNotBlank() && password.isNotBlank(),
                )
                if (!isDemo) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = {
                            mode = if (isSignIn) AuthMode.SIGN_UP else AuthMode.SIGN_IN
                            auth.clearError()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                    ) {
                        Text(
                            text = if (isSignIn) {
                                "New here? Create an account"
                            } else {
                                "Already have an account? Sign in"
                            },
                            color = MvColors.Terracotta,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            Text(
                text = if (isDemo) {
                    "Demo accounts use real Supabase authentication in a separate " +
                        "Free-plan project. Production users and letters are never touched."
                } else {
                    "No confirmation email is sent. Your password is handled by the " +
                        "backend and is never stored in the app."
                },
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                color = MvColors.InkSoft,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun HandleScreen(
    profiles: ProfileRepository,
    email: String,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val busy by profiles.busy.collectAsState()
    val error by profiles.error.collectAsState()
    val scope = rememberCoroutineScope()

    var handle by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }

    val normalizedHandle = handle.trim().lowercase()
    val handleError = ProfileRepository.validateHandle(normalizedHandle)
    val canContinue = handleError == null && displayName.isNotBlank() && !busy

    PaperBackground {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Almost there")
                Text(
                    text = "Choose your travelling name",
                    style = MaterialTheme.typography.displayMedium,
                    color = MvColors.Ink,
                )
                Text(
                    text = "Your handle is how other people find you. It is public. " +
                        "Your email stays private.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MvColors.InkSoft,
                )
            }

            Postcard {
                SectionLabel("Your identity")
                Spacer(Modifier.height(12.dp))
                MvTextField(
                    value = handle,
                    onValueChange = {
                        handle = it.filter { character ->
                            character.isLetterOrDigit() || character == '_'
                        }.take(20)
                        profiles.clearError()
                    },
                    label = "Handle",
                    placeholder = "e.g. amelia_writes",
                    singleLine = true,
                    supporting = {
                        Text(
                            text = when {
                                normalizedHandle.isEmpty() -> "3-20 lowercase letters, numbers or _"
                                handleError != null -> handleError.orEmpty()
                                else -> "mailventure.app/@$normalizedHandle"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (handleError != null) MvColors.Postmark else MvColors.InkSoft,
                        )
                    },
                )
                Spacer(Modifier.height(12.dp))
                MvTextField(
                    value = displayName,
                    onValueChange = {
                        displayName = it.take(40)
                        profiles.clearError()
                    },
                    label = "Display name",
                    placeholder = "e.g. Amelia March",
                    singleLine = true,
                    supporting = {
                        Text(
                            text = "${displayName.length} / 40",
                            style = MaterialTheme.typography.labelSmall,
                            color = MvColors.InkSoft,
                        )
                    },
                )

                if (error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MvColors.Postmark,
                    )
                }

                Spacer(Modifier.height(18.dp))
                PrimaryButton(
                    label = if (busy) "Preparing..." else "Start travelling",
                    onClick = {
                        scope.launch {
                            profiles.create(normalizedHandle, displayName)
                        }
                    },
                    enabled = canContinue,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = email,
                    style = MaterialTheme.typography.labelSmall,
                    color = MvColors.InkSoft,
                )
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = onSignOut) {
                    Text("Sign out", color = MvColors.Terracotta)
                }
            }
        }
    }
}

@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    PaperBackground {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Mailventure",
                    style = MaterialTheme.typography.displayMedium,
                    color = MvColors.Ink,
                )
                Spacer(Modifier.height(12.dp))
                CircularProgressIndicator(
                    color = MvColors.Terracotta,
                    strokeWidth = 2.dp,
                    modifier = Modifier.width(26.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Unfolding the map...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MvColors.InkSoft,
                )
            }
        }
    }
}

@Composable
fun ProfileLoadErrorScreen(
    message: String?,
    onRetry: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PaperBackground {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "The map did not load",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MvColors.Ink,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = message ?: "Check your connection and try again.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MvColors.InkSoft,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                PrimaryButton(label = "Try again", onClick = onRetry)
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onSignOut) {
                    Text("Sign out", color = MvColors.Terracotta)
                }
            }
        }
    }
}
