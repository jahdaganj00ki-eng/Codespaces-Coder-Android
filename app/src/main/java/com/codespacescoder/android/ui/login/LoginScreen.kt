package com.codespacescoder.android.ui.login

import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.codespacescoder.android.ui.components.ErrorStateView
import com.codespacescoder.android.ui.components.LoadingView

@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit = {},
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                LoginEvent.LoggedIn -> onLoggedIn()
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = "Codespaces Coder", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Melde dich mit deinem GitHub-Konto an.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp),
        )

        when {
            state.error != null -> ErrorStateView(
                message = state.error!!.message,
                onRetry = { viewModel.reset(); viewModel.startLogin() },
            )

            state.deviceCode == null -> Button(
                onClick = { viewModel.startLogin() },
                enabled = !state.loading,
                modifier = Modifier.padding(top = 24.dp),
            ) {
                Text(text = "Mit GitHub anmelden")
            }

            else -> {
                val code = state.deviceCode!!
                Text(
                    text = "Gerätecode: ${code.userCode}",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 24.dp),
                )
                Text(
                    text = code.verificationUriComplete ?: code.verificationUri,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Button(
                    onClick = {
                        val url = code.verificationUriComplete ?: code.verificationUri
                        try {
                            CustomTabsIntent.Builder().build()
                                .launchUrl(context, Uri.parse(url))
                        } catch (e: Exception) {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                context.startActivity(intent)
                            } catch (e2: Exception) {
                                android.widget.Toast.makeText(
                                    context,
                                    "Kein Browser verfügbar: $url",
                                    android.widget.Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    },
                    modifier = Modifier.padding(top = 16.dp),
                ) {
                    Text(text = "Im Browser öffnen")
                }
                if (state.slowDown) {
                    Text(
                        text = "Anfrage läuft – bitte warten …",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                if (state.loading) {
                    LoadingView(modifier = Modifier.padding(top = 16.dp))
                }
                OutlinedButton(
                    onClick = { viewModel.reset() },
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Text(text = "Abbrechen")
                }
            }
        }
    }
}