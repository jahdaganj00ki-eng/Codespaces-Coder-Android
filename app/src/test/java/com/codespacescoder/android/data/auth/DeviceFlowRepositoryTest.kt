package com.codespacescoder.android.data.auth

import com.codespacescoder.android.core.error.AppError
import com.codespacescoder.android.di.IoDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class DeviceFlowRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: DeviceFlowRepositoryImpl
    private lateinit var api: DeviceFlowApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val json = Json { ignoreUnknownKeys = true }
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        api = retrofit.create(DeviceFlowApi::class.java)
        repository = DeviceFlowRepositoryImpl(api, Dispatchers.IO)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun pendingThenToken() = runBlocking {
        enqueueDeviceCode()
        server.enqueue(json("""{"error":"authorization_pending"}"""))
        server.enqueue(json("""{"access_token":"tok","scope":"codespace repo"}"""))

        val code = repository.requestDeviceCode("codespace repo").getOrThrow()
        val token = repository.awaitToken(code) {}.getOrThrow()

        assertEquals("tok", token.accessToken)
        assertEquals("codespace repo", token.scope)
    }

    @Test
    fun slowDownIncreasesInterval() = runBlocking {
        enqueueDeviceCode()
        server.enqueue(json("""{"error":"slow_down"}"""))
        server.enqueue(json("""{"access_token":"tok2","scope":"codespace repo"}"""))

        var slowed = false
        val code = repository.requestDeviceCode("codespace repo").getOrThrow()
        val token = repository.awaitToken(code) { slowed = true }.getOrThrow()

        assertTrue(slowed)
        assertEquals("tok2", token.accessToken)
    }

    @Test
    fun expiredTokenFails() = runBlocking {
        enqueueDeviceCode()
        server.enqueue(json("""{"error":"expired_token"}"""))

        val code = repository.requestDeviceCode("codespace repo").getOrThrow()
        val result = repository.awaitToken(code) {}

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AppError.Auth)
    }

    @Test
    fun accessDeniedFails() = runBlocking {
        enqueueDeviceCode()
        server.enqueue(json("""{"error":"access_denied"}"""))

        val code = repository.requestDeviceCode("codespace repo").getOrThrow()
        val result = repository.awaitToken(code) {}

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AppError.Auth)
    }

    @Test
    fun incorrectClientIdSurfacesGitHubError() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(401).setBody(
                """{"error":"incorrect_client_credentials","error_description":"The client_id and/or client_secret passed are incorrect."}""",
            ),
        )

        val result = repository.requestDeviceCode("codespace repo")

        assertTrue(result.isFailure)
        val error = result.exceptionOrNull()
        assertTrue(error is AppError.Auth)
        val message = (error as AppError.Auth).message
        assertTrue(message, message.contains("incorrect"))
    }

    private fun enqueueDeviceCode() {
        server.enqueue(
            json(
                """{"device_code":"dc","user_code":"uc","verification_uri":"https://github.com/login/device","expires_in":60,"interval":1}""",
            ),
        )
    }

    private fun json(body: String): MockResponse =
        MockResponse().setResponseCode(200).setBody(body)
}