package com.codespacescoder.android.core.error

import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import java.io.IOException

class ErrorMapperTest {

    @Test
    fun ioExceptionMapsToNetwork() {
        assertEquals(AppError.Network, IOException("boom").toAppError())
    }

    @Test
    fun unauthorizedMapsToUnauthorized() {
        assertEquals(AppError.Unauthorized, httpException(401).toAppError())
    }

    @Test
    fun forbiddenMapsToApi() {
        assertEquals(AppError.Api("Zugriff verweigert"), httpException(403).toAppError())
    }

    @Test
    fun notFoundMapsToApi() {
        assertEquals(AppError.Api("Nicht gefunden"), httpException(404).toAppError())
    }

    @Test
    fun conflictMapsToCodespaceNotReady() {
        assertEquals(AppError.CodespaceNotReady, httpException(409).toAppError())
    }

    @Test
    fun serverErrorMapsToApi() {
        assertEquals(AppError.Api("GitHub-API-Fehler"), httpException(500).toAppError())
    }

    @Test
    fun appErrorIsPreserved() {
        val error = AppError.MissingScope()
        assertEquals(error, error.toAppError())
    }

    @Test
    fun resultFailureIsMapped() {
        val result: Result<Int> = Result.failure(IOException("x"))
        val mapped = result.mapAppError()
        assertEquals(AppError.Network, mapped.exceptionOrNull())
    }

    private fun httpException(code: Int): HttpException {
        val response = retrofit2.Response.error<Any>(
            code,
            okhttp3.ResponseBody.create(null, ""),
        )
        return HttpException(response)
    }
}