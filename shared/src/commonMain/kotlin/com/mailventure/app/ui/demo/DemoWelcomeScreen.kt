package com.mailventure.app.ui.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mailventure.app.demo.DemoAccount
import com.mailventure.app.demo.DemoAccounts
import com.mailventure.app.design.MvColors
import com.mailventure.app.design.PaperBackground
import com.mailventure.app.design.Postcard
import com.mailventure.app.design.PrimaryButton
import com.mailventure.app.design.SectionLabel

/**
 * The first screen of the self-contained fast demo.
 *
 * It is deliberately not a sign-in form: there is no account, password or
 * backend here. The two buttons choose which side of the on-device letter
 * store the judge wants to see.
 */
@Composable
fun DemoWelcomeScreen(
    onContinue: (DemoAccount) -> Unit,
    onReset: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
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
                    text = "Fast demo",
                    style = MaterialTheme.typography.displayMedium,
                    color = MvColors.Ink,
                )
                Text(
                    text = "The complete Ada to Sam journey, on this device. " +
                        "No account, API key, backend or internet connection is needed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MvColors.InkSoft,
                )
            }

            Postcard {
                SectionLabel("Choose a traveller")
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "One letter, two sides",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MvColors.Ink,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Start as Ada, write to Sam, then switch to Sam to watch " +
                        "the letter travel, arrive and unseal. Letters arrive in about " +
                        "90-150 seconds.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MvColors.InkSoft,
                )
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    label = "Continue as Ada · sender",
                    onClick = { onContinue(DemoAccounts.sender) },
                )
                Spacer(Modifier.height(10.dp))
                PrimaryButton(
                    label = "Continue as Sam · recipient",
                    onClick = { onContinue(DemoAccounts.recipient) },
                )
            }

            Postcard(color = MvColors.PaperDeep) {
                SectionLabel("How the demo works")
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Ada and Sam share one local letter store on this device. " +
                        "The recipient can see the route, map and diary immediately, but " +
                        "the words stay sealed until the journey ends. Switch travellers " +
                        "at any time with the button in the banner or from Profile.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MvColors.InkSoft,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "This is a deliberate offline simulation for the contest. " +
                        "The normal Mailventure app still uses its live production backend.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MvColors.InkSoft,
                )
            }

            if (onReset != null) {
                TextButton(
                    onClick = onReset,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Reset demo letters",
                        color = MvColors.Terracotta,
                        style = MaterialTheme.typography.labelLarge,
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
    }
}
