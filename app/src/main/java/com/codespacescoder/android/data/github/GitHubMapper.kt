package com.codespacescoder.android.data.github

import com.codespacescoder.android.domain.model.CodeSpace
import com.codespacescoder.android.domain.model.CodeSpaceState
import com.codespacescoder.android.domain.model.Repository
import com.codespacescoder.android.domain.model.User

fun UserDto.toDomain(): User = User(
    login = login,
    name = name,
    avatarUrl = avatarUrl,
)

fun RepoDto.toDomain(): Repository = Repository(
    id = id,
    name = name,
    fullName = fullName,
    defaultBranch = defaultBranch,
    private = private,
)

fun CodeSpaceDto.toDomain(): CodeSpace = CodeSpace(
    name = name,
    state = CodeSpaceState.from(state),
    repoFullName = repository?.fullName,
    webUrl = webUrl,
    lastUsed = lastUsed,
)