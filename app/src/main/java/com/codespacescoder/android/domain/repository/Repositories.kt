package com.codespacescoder.android.domain.repository

import com.codespacescoder.android.domain.model.CodeSpace
import com.codespacescoder.android.domain.model.Repository
import com.codespacescoder.android.domain.model.User

interface UserRepository {
    suspend fun me(): Result<User>
}

interface RepoRepository {
    suspend fun list(): Result<List<Repository>>
    suspend fun get(owner: String, name: String): Result<Repository>
}

interface CodespacesRepository {
    suspend fun list(): Result<List<CodeSpace>>
    suspend fun create(owner: String, repo: String, ref: String?): Result<CodeSpace>
    suspend fun start(name: String): Result<CodeSpace>
    suspend fun stop(name: String): Result<CodeSpace>
    suspend fun delete(name: String): Result<Unit>
}