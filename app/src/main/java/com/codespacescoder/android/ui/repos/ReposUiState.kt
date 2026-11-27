package com.codespacescoder.android.ui.repos

import com.codespacescoder.android.core.error.AppError
import com.codespacescoder.android.domain.model.Repository

data class ReposUiState(
    val loading: Boolean = false,
    val repos: List<Repository> = emptyList(),
    val error: AppError? = null,
)