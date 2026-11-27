package com.codespacescoder.android.data.github

import com.codespacescoder.android.core.error.AppError
import com.codespacescoder.android.data.repository.ContentsRepositoryImpl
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
import java.util.Base64

class ContentsRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: ContentsRepositoryImpl

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val json = Json { ignoreUnknownKeys = true }
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        repository = ContentsRepositoryImpl(retrofit.create(GitHubApi::class.java), Dispatchers.IO)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun getDecodesBase64Content() = runBlocking {
        val encoded = Base64.getEncoder().encodeToString("hello".toByteArray())
        server.enqueue(json("""{"type":"file","encoding":"base64","size":5,"path":"README.md","content":"$encoded","sha":"s1"}"""))

        val file = repository.get("o", "r", "README.md", null).getOrThrow()

        assertEquals("hello", file.content)
        assertEquals("s1", file.sha)
        assertEquals("README.md", file.path)
    }

    @Test
    fun putSendsBase64AndMessage() = runBlocking {
        server.enqueue(json("""{"content":"","sha":"s2","path":"README.md"}"""))

        val result = repository.put("o", "r", "README.md", "neu", "s1", "Update README.md")

        assertTrue(result.isSuccess)
        val request = server.takeRequest()
        val body = request.body!!.readUtf8()
        val expected = Base64.getEncoder().encodeToString("neu".toByteArray())
        assertTrue(body.contains(expected))
        assertTrue(body.contains("Update README.md"))
        assertTrue(request.path!!.startsWith("/repos/o/r/contents/README.md"))
    }

    @Test
    fun largeFileFails() = runBlocking {
        server.enqueue(json("""{"encoding":"none","size":2000000,"path":"big.bin","content":"","sha":"s3"}"""))

        val result = repository.get("o", "r", "big.bin", null)

        assertTrue(result.isFailure)
        val error = result.exceptionOrNull()
        assertTrue(error is AppError.Api)
        assertEquals("Datei zu groß für MVP-Editor", (error as AppError.Api).message)
    }

    @Test
    fun unauthorizedMapsToUnauthorized() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401).setBody("{}"))
        val result = repository.get("o", "r", "README.md", null)
        assertTrue(result.exceptionOrNull() is AppError.Unauthorized)
    }

    @Test
    fun forbiddenMapsToApi() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(403).setBody("{}"))
        val result = repository.get("o", "r", "README.md", null)
        assertTrue(result.exceptionOrNull() is AppError.Api)
    }

    @Test
    fun notFoundMapsToApi() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(404).setBody("{}"))
        val result = repository.get("o", "r", "missing.md", null)
        assertTrue(result.exceptionOrNull() is AppError.Api)
    }

    private fun json(body: String): MockResponse =
        MockResponse().setResponseCode(200).setBody(body)
}