package com.codespacescoder.android.data.repository

import com.codespacescoder.android.core.error.mapAppError
import com.codespacescoder.android.data.github.GitHubApi
import com.codespacescoder.android.data.github.toDomain
import com.codespacescoder.android.di.IoDispatcher
import com.codespacescoder.android.domain.model.User
import com.codespacescoder.android.domain.repository.UserRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val api: GitHubApi,
    @IoDispatcher private val io: CoroutineDispatcher,
) : UserRepository {

    override suspend fun me(): Result<User> = withContext(io) {
        runCatching { api.me().toDomain() }.mapAppError()
    }
}