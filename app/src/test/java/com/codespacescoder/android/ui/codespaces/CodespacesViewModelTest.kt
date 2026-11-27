package com.codespacescoder.android.ui.codespaces

import com.codespacescoder.android.FakeCodespacesRepository
import com.codespacescoder.android.domain.model.CodeSpace
import com.codespacescoder.android.domain.model.CodeSpaceState
import com.codespacescoder.android.domain.usecase.CreateCodespaceUseCase
import com.codespacescoder.android.domain.usecase.DeleteCodespaceUseCase
import com.codespacescoder.android.domain.usecase.ListCodespacesUseCase
import com.codespacescoder.android.domain.usecase.StartCodespaceUseCase
import com.codespacescoder.android.domain.usecase.StopCodespaceUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CodespacesViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private fun viewModel(repo: FakeCodespacesRepository): CodespacesViewModel {
        return CodespacesViewModel(
            listCodespaces = ListCodespacesUseCase(repo),
            startCodespace = StartCodespaceUseCase(repo),
            stopCodespace = StopCodespaceUseCase(repo),
            deleteCodespace = DeleteCodespaceUseCase(repo),
            createCodespace = CreateCodespaceUseCase(repo),
        )
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun loadsCodespaces() = runTest(dispatcher) {
        val repo = FakeCodespacesRepository()
        val vm = viewModel(repo)

        advanceUntilIdle()

        assertEquals(1, vm.state.value.codespaces.size)
        assertEquals(CodeSpaceState.RUNNING, vm.state.value.codespaces.first().state)
    }

    @Test
    fun startUpdatesState() = runTest(dispatcher) {
        val vm = viewModel(FakeCodespacesRepository())
        advanceUntilIdle()

        vm.start("cs1")
        advanceUntilIdle()

        assertEquals(1, vm.state.value.codespaces.size)
        assertTrue(vm.state.value.codespaces.all { it.state == CodeSpaceState.RUNNING })
    }

    @Test
    fun deleteRemovesCodespace() = runTest(dispatcher) {
        val vm = viewModel(FakeCodespacesRepository())
        advanceUntilIdle()

        vm.delete("cs1")
        advanceUntilIdle()

        assertTrue(vm.state.value.codespaces.isEmpty())
    }
}