package com.codespacescoder.android.ui.settings

import com.codespacescoder.android.core.error.AppError
import com.codespacescoder.android.core.theme.ThemeMode
import com.codespacescoder.android.domain.model.User

data class SettingsUiState(
    val loading: Boolean = false,
    val user: User? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val error: AppError? = null,
)