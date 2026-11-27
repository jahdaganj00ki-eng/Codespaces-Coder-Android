package com.codespacescoder.android.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.codespacescoder.android.core.error.AppError
import com.codespacescoder.android.data.token.TokenStore
import com.codespacescoder.android.domain.model.DeviceCode
import com.codespacescoder.android.domain.model.OAuthToken
import com.codespacescoder.android.domain.repository.DeviceFlowRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface LoginEvent {
    data object LoggedIn : LoginEvent
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val deviceFlowRepository: DeviceFlowRepository,
    private val tokenStore: TokenStore,
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<LoginEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<LoginEvent> = _events.asSharedFlow()

    fun startLogin() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, slowDown = false) }
            deviceFlowRepository.requestDeviceCode(SCOPE).fold(
                onSuccess = { code ->
                    _state.update { it.copy(loading = false, deviceCode = code) }
                    poll(code)
                },
                onFailure = { error -> _state.update { it.copy(loading = false, error = error.toAppError()) } },
            )
        }
    }

    fun reset() {
        _state.update { LoginUiState() }
    }

    private fun poll(code: DeviceCode) {
        viewModelScope.launch {
            val result = deviceFlowRepository.awaitToken(code) {
                _state.update { it.copy(slowDown = true) }
            }
            result.fold(
                onSuccess = { token -> handleToken(token) },
                onFailure = { error -> _state.update { it.copy(error = error.toAppError()) } },
            )
        }
    }

    private suspend fun handleToken(token: OAuthToken) {
        val scopes = token.scope.orEmpty().split(' ').filter { it.isNotBlank() }
        if (!scopes.contains(SCOPE_CODESPACE) || !scopes.contains(SCOPE_REPO)) {
            val granted = token.scope?.ifBlank { "keine" } ?: "keine"
            _state.update {
                it.copy(
                    error = AppError.MissingScope(
                        "Fehlende Berechtigung: erhaltene Scopes „$granted“, " +
                            "benötigt werden codespace und repo.",
                    ),
                )
            }
            return
        }
        runCatching { tokenStore.save(token.accessToken) }.fold(
            onSuccess = { _events.emit(LoginEvent.LoggedIn) },
            onFailure = {
                _state.update {
                    it.copy(error = AppError.Auth("Token konnte nicht gespeichert werden"))
                }
            },
        )
    }

    private fun Throwable.toAppError(): AppError = this as? AppError ?: AppError.Unknown

    private companion object {
        const val SCOPE = "codespace repo"
        const val SCOPE_CODESPACE = "codespace"
        const val SCOPE_REPO = "repo"
    }
}