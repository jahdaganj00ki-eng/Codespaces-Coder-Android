package com.codespacescoder.android.data.github

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserDto(
    val login: String,
    val name: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
)

@Serializable
data class RepoDto(
    val id: Long,
    val name: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("default_branch") val defaultBranch: String = "main",
    val private: Boolean = false,
)

@Serializable
data class RepoRefDto(
    @SerialName("full_name") val fullName: String? = null,
)

@Serializable
data class CodeSpaceDto(
    val name: String,
    val state: String,
    val repository: RepoRefDto? = null,
    @SerialName("web_url") val webUrl: String? = null,
    @SerialName("last_used") val lastUsed: String? = null,
)

@Serializable
data class CreateCodeSpaceRequest(
    val ref: String? = null,
    val geo: String? = null,
    val machine: String? = null,
)