package com.codespacescoder.android.data.token

interface TokenStore {
    suspend fun save(token: String)
    suspend fun get(): String?
    suspend fun clear()
}