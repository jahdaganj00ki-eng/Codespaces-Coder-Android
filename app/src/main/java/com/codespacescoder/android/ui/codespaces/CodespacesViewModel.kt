package com.codespacescoder.android.ui.codespaces

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.codespacescoder.android.core.error.toAppError
import com.codespacescoder.android.domain.model.CodeSpace
import com.codespacescoder.android.domain.usecase.CreateCodespaceUseCase
import com.codespacescoder.android.domain.usecase.DeleteCodespaceUseCase
import com.codespacescoder.android.domain.usecase.ListCodespacesUseCase
import com.codespacescoder.android.domain.usecase.StartCodespaceUseCase
import com.codespacescoder.android.domain.usecase.StopCodespaceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CodespacesViewModel @Inject constructor(
    private val listCodespaces: ListCodespacesUseCase,
    private val startCodespace: StartCodespaceUseCase,
    private val stopCodespace: StopCodespaceUseCase,
    private val deleteCodespace: DeleteCodespaceUseCase,
    private val createCodespace: CreateCodespaceUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(CodespacesUiState())
    val state: StateFlow<CodespacesUiState> = _state.asStateFlow()

    private var pollJob: Job? = null

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            listCodespaces().fold(
                onSuccess = { list ->
                    _state.update { it.copy(loading = false, codespaces = list) }
                    updatePolling(list)
                },
                onFailure = { error ->
                    _state.update { it.copy(loading = false, error = error.toAppError()) }
                },
            )
        }
    }

    fun start(name: String) = runAction { startCodespace(name) }

    fun stop(name: String) = runAction { stopCodespace(name) }

    fun delete(name: String) {
        viewModelScope.launch {
            _state.update { it.copy(actionInProgress = true, error = null) }
            deleteCodespace(name).fold(
                onSuccess = {
                    _state.update { state ->
                        state.copy(
                            actionInProgress = false,
                            codespaces = state.codespaces.filterNot { it.name == name },
                        )
                    }
                },
                onFailure = { error ->
                    _state.update { it.copy(actionInProgress = false, error = error.toAppError()) }
                },
            )
        }
    }

    fun create(owner: String, repo: String, ref: String?) {
        viewModelScope.launch {
            _state.update { it.copy(actionInProgress = true, error = null) }
            createCodespace(owner, repo, ref).fold(
                onSuccess = { space -> upsert(space) },
                onFailure = { error ->
                    _state.update { it.copy(actionInProgress = false, error = error.toAppError()) }
                },
            )
        }
    }

    private fun runAction(block: suspend () -> Result<CodeSpace>) {
        viewModelScope.launch {
            _state.update { it.copy(actionInProgress = true, error = null) }
            block().fold(
                onSuccess = { space -> upsert(space) },
                onFailure = { error ->
                    _state.update { it.copy(actionInProgress = false, error = error.toAppError()) }
                },
            )
        }
    }

    private fun upsert(space: CodeSpace) {
        _state.update { state ->
            val updated = state.codespaces.replace(space)
            state.copy(actionInProgress = false, codespaces = updated)
        }
        updatePolling(_state.value.codespaces)
    }

    private fun updatePolling(list: List<CodeSpace>) {
        if (list.any { it.state.transient }) {
            startPolling()
        } else {
            pollJob?.cancel()
            pollJob = null
        }
    }

    private fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            while (isActive) {
                delay(POLL_INTERVAL_MS)
                val result = listCodespaces()
                val list = result.getOrNull() ?: continue
                _state.update { it.copy(codespaces = list) }
                if (list.none { it.state.transient }) break
            }
        }
    }

    private fun List<CodeSpace>.replace(updated: CodeSpace): List<CodeSpace> =
        map { if (it.name == updated.name) updated else it }

    private companion object {
        const val POLL_INTERVAL_MS = 5_000L
    }
}