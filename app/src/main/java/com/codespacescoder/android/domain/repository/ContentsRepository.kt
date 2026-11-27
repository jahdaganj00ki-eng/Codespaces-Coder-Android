package com.codespacescoder.android.domain.repository

import com.codespacescoder.android.domain.model.ContentFile

interface ContentsRepository {
    suspend fun get(
        owner: String,
        repo: String,
        path: String,
        ref: String?,
    ): Result<ContentFile>

    suspend fun put(
        owner: String,
        repo: String,
        path: String,
        content: String,
        sha: String?,
        message: String,
    ): Result<ContentFile>
}