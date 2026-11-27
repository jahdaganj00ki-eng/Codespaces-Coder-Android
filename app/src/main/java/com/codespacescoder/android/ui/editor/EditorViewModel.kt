package com.codespacescoder.android.ui.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.codespacescoder.android.core.error.toAppError
import com.codespacescoder.android.domain.usecase.GetFileUseCase
import com.codespacescoder.android.domain.usecase.SaveFileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getFile: GetFileUseCase,
    private val saveFile: SaveFileUseCase,
) : ViewModel() {

    private val owner: String = savedStateHandle.get<String>("owner").orEmpty()
    private val repo: String = savedStateHandle.get<String>("repo").orEmpty()

    private val _state = MutableStateFlow(EditorUiState())
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    init {
        load(_state.value.path)
    }

    fun updatePath(path: String) {
        _state.update { it.copy(path = path) }
    }

    fun load() = load(_state.value.path.ifBlank { "README.md" })

    private fun load(path: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, message = null) }
            getFile(owner, repo, path, null).fold(
                onSuccess = { file ->
                    _state.update {
                        it.copy(loading = false, file = file, path = file.path.ifBlank { path })
                    }
                },
                onFailure = { error ->
                    _state.update { it.copy(loading = false, error = error.toAppError()) }
                },
            )
        }
    }

    fun save(content: String) {
        val path = _state.value.path.ifBlank { "README.md" }
        val sha = _state.value.file?.sha
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null, message = null) }
            saveFile(owner, repo, path, content, sha, "Update $path").fold(
                onSuccess = { file ->
                    _state.update { it.copy(saving = false, file = file, message = "Gespeichert") }
                },
                onFailure = { error ->
                    _state.update { it.copy(saving = false, error = error.toAppError()) }
                },
            )
        }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }
}