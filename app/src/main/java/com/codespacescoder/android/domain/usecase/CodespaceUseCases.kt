package com.codespacescoder.android.domain.usecase

import com.codespacescoder.android.domain.model.CodeSpace
import com.codespacescoder.android.domain.repository.CodespacesRepository
import javax.inject.Inject

class ListCodespacesUseCase @Inject constructor(
    private val repository: CodespacesRepository,
) {
    suspend operator fun invoke(): Result<List<CodeSpace>> = repository.list()
}

class CreateCodespaceUseCase @Inject constructor(
    private val repository: CodespacesRepository,
) {
    suspend operator fun invoke(owner: String, repo: String, ref: String?): Result<CodeSpace> =
        repository.create(owner, repo, ref)
}

class StartCodespaceUseCase @Inject constructor(
    private val repository: CodespacesRepository,
) {
    suspend operator fun invoke(name: String): Result<CodeSpace> = repository.start(name)
}

class StopCodespaceUseCase @Inject constructor(
    private val repository: CodespacesRepository,
) {
    suspend operator fun invoke(name: String): Result<CodeSpace> = repository.stop(name)
}

class DeleteCodespaceUseCase @Inject constructor(
    private val repository: CodespacesRepository,
) {
    suspend operator fun invoke(name: String): Result<Unit> = repository.delete(name)
}