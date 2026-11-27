package com.codespacescoder.android.ui.editor

import com.codespacescoder.android.core.error.AppError
import com.codespacescoder.android.domain.model.ContentFile

data class EditorUiState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val path: String = "README.md",
    val file: ContentFile? = null,
    val error: AppError? = null,
    val message: String? = null,
)