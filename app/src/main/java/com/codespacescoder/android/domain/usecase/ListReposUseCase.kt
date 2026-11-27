package com.codespacescoder.android.domain.usecase

import com.codespacescoder.android.domain.model.Repository
import com.codespacescoder.android.domain.repository.RepoRepository
import javax.inject.Inject

class ListReposUseCase @Inject constructor(
    private val repository: RepoRepository,
) {
    suspend operator fun invoke(): Result<List<Repository>> = repository.list()
}