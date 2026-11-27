package com.codespacescoder.android.ui.codespaces

import com.codespacescoder.android.core.error.AppError
import com.codespacescoder.android.domain.model.CodeSpace

data class CodespacesUiState(
    val loading: Boolean = false,
    val codespaces: List<CodeSpace> = emptyList(),
    val error: AppError? = null,
    val actionInProgress: Boolean = false,
)