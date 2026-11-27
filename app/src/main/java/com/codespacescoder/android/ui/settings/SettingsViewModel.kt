package com.codespacescoder.android.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.codespacescoder.android.core.error.toAppError
import com.codespacescoder.android.core.theme.ThemeMode
import com.codespacescoder.android.data.settings.SettingsRepository
import com.codespacescoder.android.data.token.TokenStore
import com.codespacescoder.android.domain.usecase.GetUserUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SettingsEvent {
    data object LoggedOut : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val getUser: GetUserUseCase,
    private val settingsRepository: SettingsRepository,
    private val tokenStore: TokenStore,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<SettingsEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<SettingsEvent> = _events.asSharedFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            val theme = settingsRepository.themeMode.first()
            _state.update { it.copy(themeMode = theme, loading = true, error = null) }
            getUser().fold(
                onSuccess = { user ->
                    _state.update { it.copy(loading = false, user = user) }
                },
                onFailure = { error ->
                    _state.update { it.copy(loading = false, error = error.toAppError()) }
                },
            )
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
            _state.update { it.copy(themeMode = mode) }
        }
    }

    fun logout() {
        viewModelScope.launch {
            tokenStore.clear()
            _events.emit(SettingsEvent.LoggedOut)
        }
    }
}