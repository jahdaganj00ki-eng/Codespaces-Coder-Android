package com.codespacescoder.android.data.repository

import com.codespacescoder.android.core.error.mapAppError
import com.codespacescoder.android.data.github.ContentDto
import com.codespacescoder.android.data.github.GitHubApi
import com.codespacescoder.android.data.github.UpdateFileRequest
import com.codespacescoder.android.data.github.toContentFile
import com.codespacescoder.android.di.IoDispatcher
import com.codespacescoder.android.domain.model.ContentFile
import com.codespacescoder.android.domain.repository.ContentsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContentsRepositoryImpl @Inject constructor(
    private val api: GitHubApi,
    @IoDispatcher private val io: CoroutineDispatcher,
) : ContentsRepository {

    override suspend fun get(
        owner: String,
        repo: String,
        path: String,
        ref: String?,
    ): Result<ContentFile> = withContext(io) {
        runCatching { api.getFile(owner, repo, path, ref).toContentFile() }.mapAppError()
    }

    override suspend fun put(
        owner: String,
        repo: String,
        path: String,
        content: String,
        sha: String?,
        message: String,
    ): Result<ContentFile> = withContext(io) {
        runCatching {
            val encoded = Base64.getEncoder().encodeToString(content.toByteArray(Charsets.UTF_8))
            val body = UpdateFileRequest(message = message, content = encoded, sha = sha)
            api.putFile(owner, repo, path, body).toContentFile()
        }.mapAppError()
    }
}