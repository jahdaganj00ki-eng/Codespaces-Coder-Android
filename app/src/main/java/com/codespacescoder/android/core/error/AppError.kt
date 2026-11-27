package com.codespacescoder.android.core.error

sealed class AppError(override val message: String) : Exception(message) {
    data object Network : AppError("Kein Netzwerk")
    data object Unauthorized : AppError("Anmeldung abgelaufen – bitte erneut anmelden")
    data class MissingScope(
        override val message: String = "Fehlende Berechtigung (codespace/repo)",
    ) : AppError(message)
    data class Auth(override val message: String) : AppError(message)
    data class Api(override val message: String = "GitHub-API-Fehler") : AppError(message)
    data object CodespaceNotReady : AppError("Codespace noch nicht bereit")
    data object Unknown : AppError("Unbekannter Fehler")
}