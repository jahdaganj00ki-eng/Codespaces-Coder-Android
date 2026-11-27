package com.codespacescoder.android.domain.model

data class User(
    val login: String,
    val name: String?,
    val avatarUrl: String?,
)

data class Repository(
    val id: Long,
    val name: String,
    val fullName: String,
    val defaultBranch: String,
    val private: Boolean,
) {
    val owner: String get() = fullName.substringBefore('/')
}

enum class CodeSpaceState {
    AVAILABLE,
    CREATED,
    STARTING,
    RUNNING,
    STOPPING,
    STOPPED,
    SHUTTING_DOWN,
    DELETING,
    DELETED,
    FAILED,
    UNKNOWN,
    ;

    val transient: Boolean
        get() = this == CREATED || this == STARTING || this == STOPPING ||
            this == SHUTTING_DOWN || this == DELETING

    companion object {
        fun from(raw: String?): CodeSpaceState =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNKNOWN
    }
}

data class CodeSpace(
    val name: String,
    val state: CodeSpaceState,
    val repoFullName: String?,
    val webUrl: String?,
    val lastUsed: String?,
)

data class ContentFile(
    val path: String,
    val content: String,
    val sha: String,
)