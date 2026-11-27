package com.codespacescoder.android.data.repository

import com.codespacescoder.android.core.error.mapAppError
import com.codespacescoder.android.data.github.CreateCodeSpaceRequest
import com.codespacescoder.android.data.github.GitHubApi
import com.codespacescoder.android.data.github.toDomain
import com.codespacescoder.android.di.IoDispatcher
import com.codespacescoder.android.domain.model.CodeSpace
import com.codespacescoder.android.domain.repository.CodespacesRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CodespacesRepositoryImpl @Inject constructor(
    private val api: GitHubApi,
    @IoDispatcher private val io: CoroutineDispatcher,
) : CodespacesRepository {

    override suspend fun list(): Result<List<CodeSpace>> = withContext(io) {
        runCatching { api.listCodespaces().map { it.toDomain() } }.mapAppError()
    }

    override suspend fun create(owner: String, repo: String, ref: String?): Result<CodeSpace> =
        withContext(io) {
            runCatching {
                api.createCodespace(owner, repo, CreateCodeSpaceRequest(ref = ref)).toDomain()
            }.mapAppError()
        }

    override suspend fun start(name: String): Result<CodeSpace> = withContext(io) {
        runCatching { api.startCodespace(name).toDomain() }.mapAppError()
    }

    override suspend fun stop(name: String): Result<CodeSpace> = withContext(io) {
        runCatching { api.stopCodespace(name).toDomain() }.mapAppError()
    }

    override suspend fun delete(name: String): Result<Unit> = withContext(io) {
        runCatching { api.deleteCodespace(name) }.mapAppError()
    }
}