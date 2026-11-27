package com.codespacescoder.android

import com.codespacescoder.android.core.error.AppError
import com.codespacescoder.android.core.theme.ThemeMode
import com.codespacescoder.android.data.settings.SettingsRepository
import com.codespacescoder.android.data.token.TokenStore
import com.codespacescoder.android.domain.model.CodeSpace
import com.codespacescoder.android.domain.model.CodeSpaceState
import com.codespacescoder.android.domain.model.ContentFile
import com.codespacescoder.android.domain.model.DeviceCode
import com.codespacescoder.android.domain.model.OAuthToken
import com.codespacescoder.android.domain.model.User
import com.codespacescoder.android.domain.repository.CodespacesRepository
import com.codespacescoder.android.domain.repository.ContentsRepository
import com.codespacescoder.android.domain.repository.DeviceFlowRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakeTokenStore : TokenStore {
    var saved: String? = null
        private set

    override suspend fun save(token: String) {
        saved = token
    }

    override suspend fun get(): String? = saved

    override suspend fun clear() {
        saved = null
    }
}

class FakeDeviceFlowRepository(
    private val code: DeviceCode = DeviceCode("dc", "uc", "https://github.com/login/device", null, 60, 1),
    private val token: OAuthToken = OAuthToken("tok", "codespace repo"),
    private val error: AppError? = null,
) : DeviceFlowRepository {

    override suspend fun requestDeviceCode(scope: String): Result<DeviceCode> = Result.success(code)

    override suspend fun awaitToken(
        deviceCode: DeviceCode,
        onSlowDown: () -> Unit,
    ): Result<OAuthToken> = if (error != null) Result.failure(error) else Result.success(token)
}

class FakeContentsRepository(
    private val getResult: Result<ContentFile> =
        Result.success(ContentFile("README.md", "hello", "sha1")),
    private val putResult: Result<ContentFile> =
        Result.success(ContentFile("README.md", "hello", "sha2")),
) : ContentsRepository {

    var putContent: String? = null
        private set
    var putSha: String? = null
        private set

    override suspend fun get(
        owner: String,
        repo: String,
        path: String,
        ref: String?,
    ): Result<ContentFile> = getResult

    override suspend fun put(
        owner: String,
        repo: String,
        path: String,
        content: String,
        sha: String?,
        message: String,
    ): Result<ContentFile> {
        putContent = content
        putSha = sha
        return putResult
    }
}

class FakeCodespacesRepository(
    private val listResult: Result<List<CodeSpace>> = Result.success(
        listOf(CodeSpace("cs1", CodeSpaceState.RUNNING, "o/r", null, null)),
    ),
) : CodespacesRepository {

    override suspend fun list(): Result<List<CodeSpace>> = listResult

    override suspend fun create(owner: String, repo: String, ref: String?): Result<CodeSpace> =
        Result.success(CodeSpace("new", CodeSpaceState.STARTING, "$owner/$repo", null, null))

    override suspend fun start(name: String): Result<CodeSpace> =
        Result.success(CodeSpace(name, CodeSpaceState.RUNNING, null, null, null))

    override suspend fun stop(name: String): Result<CodeSpace> =
        Result.success(CodeSpace(name, CodeSpaceState.STOPPED, null, null, null))

    override suspend fun delete(name: String): Result<Unit> = Result.success(Unit)
}

class FakeUserRepository(
    private val result: Result<User> = Result.success(User("octocat", "Octo Cat", null)),
) : com.codespacescoder.android.domain.repository.UserRepository {
    override suspend fun me(): Result<User> = result
}

class FakeSettingsRepository(
    private val theme: ThemeMode = ThemeMode.SYSTEM,
) : SettingsRepository {
    override val themeMode: Flow<ThemeMode> = flowOf(theme)
    override suspend fun setThemeMode(mode: ThemeMode) = Unit
}