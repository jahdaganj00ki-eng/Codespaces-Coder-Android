package com.codespacescoder.android.ui.login

import app.cash.turbine.test
import com.codespacescoder.android.core.error.AppError
import com.codespacescoder.android.domain.model.DeviceCode
import com.codespacescoder.android.domain.model.OAuthToken
import com.codespacescoder.android.FakeDeviceFlowRepository
import com.codespacescoder.android.FakeTokenStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun missingScopeDoesNotLogIn() = runTest(dispatcher) {
        val tokenStore = FakeTokenStore()
        val repo = FakeDeviceFlowRepository(
            token = OAuthToken("tok", "repo"),
        )
        val viewModel = LoginViewModel(repo, tokenStore)

        viewModel.startLogin()
        advanceUntilIdle()

        val error = viewModel.state.value.error
        assertTrue(error is AppError.MissingScope)
        assertTrue((error as AppError.MissingScope).message.contains("repo"))
        assertNull(tokenStore.saved)
    }

    @Test
    fun successSavesTokenAndEmitsEvent() = runTest(dispatcher) {
        val tokenStore = FakeTokenStore()
        val repo = FakeDeviceFlowRepository(
            token = OAuthToken("tok", "codespace repo"),
        )
        val viewModel = LoginViewModel(repo, tokenStore)

        viewModel.events.test {
            viewModel.startLogin()
            advanceUntilIdle()
            assertEquals(LoginEvent.LoggedIn, awaitItem())
        }
        assertEquals("tok", tokenStore.saved)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun requestErrorSurfaces() = runTest(dispatcher) {
        val tokenStore = FakeTokenStore()
        val repo = FakeDeviceFlowRepository(error = AppError.Auth("Gerätecode abgelaufen"))
        val viewModel = LoginViewModel(repo, tokenStore)

        viewModel.startLogin()
        advanceUntilIdle()

        assertEquals(AppError.Auth("Gerätecode abgelaufen"), viewModel.state.value.error)
    }
}