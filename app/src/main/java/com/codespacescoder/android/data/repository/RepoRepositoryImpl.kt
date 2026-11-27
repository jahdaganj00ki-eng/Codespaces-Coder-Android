package com.codespacescoder.android.data.repository

import com.codespacescoder.android.core.error.mapAppError
import com.codespacescoder.android.data.github.GitHubApi
import com.codespacescoder.android.data.github.toDomain
import com.codespacescoder.android.di.IoDispatcher
import com.codespacescoder.android.domain.model.Repository
import com.codespacescoder.android.domain.repository.RepoRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RepoRepositoryImpl @Inject constructor(
    private val api: GitHubApi,
    @IoDispatcher private val io: CoroutineDispatcher,
) : RepoRepository {

    override suspend fun list(): Result<List<Repository>> = withContext(io) {
        runCatching { api.listRepos().map { it.toDomain() } }.mapAppError()
    }

    override suspend fun get(owner: String, name: String): Result<Repository> = withContext(io) {
        runCatching { api.getRepo(owner, name).toDomain() }.mapAppError()
    }
}