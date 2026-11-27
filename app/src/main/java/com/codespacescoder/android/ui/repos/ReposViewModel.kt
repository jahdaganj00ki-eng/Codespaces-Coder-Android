package com.codespacescoder.android.ui.repos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.codespacescoder.android.core.error.toAppError
import com.codespacescoder.android.domain.usecase.ListReposUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReposViewModel @Inject constructor(
    private val listRepos: ListReposUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ReposUiState())
    val state: StateFlow<ReposUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            listRepos().fold(
                onSuccess = { repos -> _state.update { it.copy(loading = false, repos = repos) } },
                onFailure = { error -> _state.update { it.copy(loading = false, error = error.toAppError()) } },
            )
        }
    }
}