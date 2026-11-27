package com.codespacescoder.android.domain.usecase

import com.codespacescoder.android.domain.model.ContentFile
import com.codespacescoder.android.domain.repository.ContentsRepository
import javax.inject.Inject

class GetFileUseCase @Inject constructor(
    private val repository: ContentsRepository,
) {
    suspend operator fun invoke(
        owner: String,
        repo: String,
        path: String,
        ref: String?,
    ): Result<ContentFile> = repository.get(owner, repo, path, ref)
}

class SaveFileUseCase @Inject constructor(
    private val repository: ContentsRepository,
) {
    suspend operator fun invoke(
        owner: String,
        repo: String,
        path: String,
        content: String,
        sha: String?,
        message: String,
    ): Result<ContentFile> = repository.put(owner, repo, path, content, sha, message)
}