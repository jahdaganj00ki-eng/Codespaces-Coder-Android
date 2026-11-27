package com.codespacescoder.android.data.auth

import com.codespacescoder.android.BuildConfig
import com.codespacescoder.android.core.error.AppError
import com.codespacescoder.android.di.IoDispatcher
import com.codespacescoder.android.domain.model.DeviceCode
import com.codespacescoder.android.domain.model.OAuthToken
import com.codespacescoder.android.domain.repository.DeviceFlowRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceFlowRepositoryImpl @Inject constructor(
    private val api: DeviceFlowApi,
    @IoDispatcher private val io: CoroutineDispatcher,
) : DeviceFlowRepository {

    override suspend fun requestDeviceCode(scope: String): Result<DeviceCode> = withContext(io) {
        runCatching {
            val clientId = requireClientId()
            val response = api.requestCode(clientId, scope)
            DeviceCode(
                deviceCode = response.deviceCode,
                userCode = response.userCode,
                verificationUri = response.verificationUri,
                verificationUriComplete = response.verificationUriComplete,
                expiresIn = response.expiresIn,
                interval = response.interval,
            )
        }.mapFailure()
    }

    override suspend fun awaitToken(
        deviceCode: DeviceCode,
        onSlowDown: () -> Unit,
    ): Result<OAuthToken> = withContext(io) {
        try {
            Result.success(
                withTimeout(deviceCode.expiresIn.coerceAtLeast(1) * 1000L) {
                    poll(deviceCode, onSlowDown)
                },
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(AppError.Auth("Gerätecode-Zeit abgelaufen"))
        } catch (e: AppError) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e.mapFailure())
        }
    }

    private suspend fun poll(
        deviceCode: DeviceCode,
        onSlowDown: () -> Unit,
    ): OAuthToken {
        var interval = deviceCode.interval.coerceAtLeast(1)
        val clientId = requireClientId()
        while (true) {
            delay(interval * 1000L)
            val response = api.pollToken(clientId, deviceCode.deviceCode, GRANT_TYPE)
            when (response.error) {
                null -> {
                    val token = response.accessToken
                        ?: throw AppError.Auth("Kein Access-Token erhalten")
                    return OAuthToken(token, response.scope)
                }
                "authorization_pending" -> Unit
                "slow_down" -> {
                    interval += 5
                    onSlowDown()
                }
                "expired_token" -> throw AppError.Auth("Gerätecode abgelaufen")
                "access_denied" -> throw AppError.Auth("Anmeldung verweigert")
                else -> throw AppError.Auth(response.errorDescription ?: response.error)
            }
        }
    }

    private fun requireClientId(): String =
        BuildConfig.GITHUB_CLIENT_ID.ifBlank {
            throw AppError.Auth(
                "GITHUB_CLIENT_ID ist nicht konfiguriert. Bitte eine echte OAuth-App-Client-ID " +
                    "in local.properties (bzw. als CI-Secret) hinterlegen und die App neu bauen.",
            )
        }

    private companion object {
        const val GRANT_TYPE = "urn:ietf:params:oauth:grant-type:device_code"
    }
}

private val DEVICE_FLOW_JSON = Json { ignoreUnknownKeys = true }

private fun <T> Result<T>.mapFailure(): Result<T> = when (val e = exceptionOrNull()) {
    is AppError -> Result.failure(e)
    null -> this
    else -> Result.failure(e.mapFailure())
}

private fun Throwable.mapFailure(): AppError = when (this) {
    is AppError -> this
    is HttpException -> mapHttpError(this)
    is java.io.IOException -> AppError.Network
    else -> AppError.Unknown
}

private fun mapHttpError(error: HttpException): AppError {
    val body = runCatching { error.response()?.errorBody()?.string() }.getOrNull()
    val description = parseErrorDescription(body)
    return AppError.Auth(
        description ?: "GitHub-Autorisierung fehlgeschlagen (HTTP ${error.code()})",
    )
}

private fun parseErrorDescription(body: String?): String? {
    if (body.isNullOrBlank()) return null
    return runCatching {
        val element = DEVICE_FLOW_JSON.parseToJsonElement(body).jsonObject
        element["error_description"]?.jsonPrimitive?.contentOrNull
            ?: element["error"]?.jsonPrimitive?.contentOrNull
    }.getOrNull()
}