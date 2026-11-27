package com.codespacescoder.android.data.github

import com.codespacescoder.android.core.error.AppError
import com.codespacescoder.android.data.repository.CodespacesRepositoryImpl
import com.codespacescoder.android.di.IoDispatcher
import com.codespacescoder.android.domain.model.CodeSpaceState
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

class CodespacesRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: CodespacesRepositoryImpl

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val json = Json { ignoreUnknownKeys = true }
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        repository = CodespacesRepositoryImpl(retrofit.create(GitHubApi::class.java), Dispatchers.IO)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun listMapsStates() = runBlocking {
        server.enqueue(
            json(
                """[
                    {"name":"a","state":"running","repository":{"full_name":"o/r"},"web_url":"https://x"},
                    {"name":"b","state":"weird","repository":{"full_name":"o/r2"}}
                ]""",
            ),
        )

        val list = repository.list().getOrThrow()

        assertEquals(2, list.size)
        assertEquals(CodeSpaceState.RUNNING, list[0].state)
        assertEquals("o/r", list[0].repoFullName)
        assertEquals(CodeSpaceState.UNKNOWN, list[1].state)
    }

    @Test
    fun unauthorizedMapsToUnauthorized() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401).setBody("{}"))
        val result = repository.list()
        assertTrue(result.exceptionOrNull() is AppError.Unauthorized)
    }

    @Test
    fun createSendsGeoAndRef() = runBlocking {
        server.enqueue(json("""{"name":"new","state":"created","repository":{"full_name":"o/r"}}"""))

        val result = repository.create("o", "r", "develop")

        assertTrue(result.isSuccess)
        val request = server.takeRequest()
        assertTrue(request.path!!.startsWith("/repos/o/r/codespaces"))
        val body = request.body!!.readUtf8()
        assertTrue(body.contains("develop"))
    }

    private fun json(body: String): MockResponse =
        MockResponse().setResponseCode(200).setBody(body)
}