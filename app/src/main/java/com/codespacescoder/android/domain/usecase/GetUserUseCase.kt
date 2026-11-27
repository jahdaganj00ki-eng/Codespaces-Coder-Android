package com.codespacescoder.android.domain.usecase

import com.codespacescoder.android.domain.model.User
import com.codespacescoder.android.domain.repository.UserRepository
import javax.inject.Inject

class GetUserUseCase @Inject constructor(
    private val repository: UserRepository,
) {
    suspend operator fun invoke(): Result<User> = repository.me()
}