package com.codespacescoder.android.domain.model

data class DeviceCode(
    val deviceCode: String,
    val userCode: String,
    val verificationUri: String,
    val verificationUriComplete: String?,
    val expiresIn: Int,
    val interval: Int,
)

data class OAuthToken(
    val accessToken: String,
    val scope: String?,
)