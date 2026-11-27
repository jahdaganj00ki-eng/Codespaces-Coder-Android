package com.codespacescoder.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.codespacescoder.android.core.theme.CodespacesCoderTheme
import com.codespacescoder.android.core.theme.ThemeMode
import com.codespacescoder.android.data.settings.SettingsRepository
import com.codespacescoder.android.data.token.TokenStore
import com.codespacescoder.android.ui.navigation.CodespacesNavHost
import com.codespacescoder.android.ui.navigation.Destinations
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var tokenStore: TokenStore

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val startDestination = if (runBlocking { tokenStore.get() } != null) {
            Destinations.REPOS
        } else {
            Destinations.LOGIN
        }
        setContent {
            val themeMode by settingsRepository.themeMode
                .collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            CodespacesCoderTheme(themeMode = themeMode) {
                CodespacesNavHost(startDestination = startDestination)
            }
        }
    }
}