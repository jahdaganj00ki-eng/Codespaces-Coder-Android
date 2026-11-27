package com.codespacescoder.android.domain.repository

import com.codespacescoder.android.domain.model.DeviceCode
import com.codespacescoder.android.domain.model.OAuthToken

interface DeviceFlowRepository {
    suspend fun requestDeviceCode(scope: String): Result<DeviceCode>
    suspend fun awaitToken(deviceCode: DeviceCode, onSlowDown: () -> Unit): Result<OAuthToken>
}