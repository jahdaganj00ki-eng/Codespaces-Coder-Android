package com.codespacescoder.android.core.error

import retrofit2.HttpException
import java.io.IOException

fun Throwable.toAppError(): AppError = when (this) {
    is AppError -> this
    is HttpException -> mapHttpError(code())
    is IOException -> AppError.Network
    else -> AppError.Unknown
}

private fun mapHttpError(code: Int): AppError = when (code) {
    401 -> AppError.Unauthorized
    403 -> AppError.Api("Zugriff verweigert")
    404 -> AppError.Api("Nicht gefunden")
    409 -> AppError.CodespaceNotReady
    in 500..599 -> AppError.Api("GitHub-API-Fehler")
    else -> AppError.Api("GitHub-API-Fehler")
}

fun <T> Result<T>.mapAppError(): Result<T> =
    if (isSuccess) this else Result.failure(exceptionOrNull()!!.toAppError())