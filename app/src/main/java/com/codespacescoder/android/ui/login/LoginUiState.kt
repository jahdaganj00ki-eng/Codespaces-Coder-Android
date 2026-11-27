package com.codespacescoder.android.ui.login

import com.codespacescoder.android.core.error.AppError
import com.codespacescoder.android.domain.model.DeviceCode

data class LoginUiState(
    val loading: Boolean = false,
    val deviceCode: DeviceCode? = null,
    val slowDown: Boolean = false,
    val error: AppError? = null,
)