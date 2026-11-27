package com.codespacescoder.android.data.github

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ContentDto(
    val type: String? = null,
    val encoding: String? = null,
    val size: Int? = null,
    val name: String? = null,
    val path: String? = null,
    val content: String? = null,
    val sha: String? = null,
)

@Serializable
data class UpdateFileRequest(
    val message: String,
    val content: String,
    val sha: String? = null,
    val branch: String? = null,
)