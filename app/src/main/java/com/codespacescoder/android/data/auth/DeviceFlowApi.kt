package com.codespacescoder.android.data.auth

import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

interface DeviceFlowApi {

    @FormUrlEncoded
    @POST("login/device/code")
    suspend fun requestCode(
        @Field("client_id") clientId: String,
        @Field("scope") scope: String,
    ): DeviceCodeResponse

    @FormUrlEncoded
    @POST("login/oauth/access_token")
    suspend fun pollToken(
        @Field("client_id") clientId: String,
        @Field("device_code") deviceCode: String,
        @Field("grant_type") grantType: String,
    ): TokenResponse
}