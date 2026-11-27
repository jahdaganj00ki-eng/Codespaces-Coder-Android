package com.codespacescoder.android.ui.editor

import androidx.lifecycle.SavedStateHandle
import com.codespacescoder.android.core.error.AppError
import com.codespacescoder.android.domain.model.ContentFile
import com.codespacescoder.android.domain.usecase.GetFileUseCase
import com.codespacescoder.android.domain.usecase.SaveFileUseCase
import com.codespacescoder.android.FakeContentsRepository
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
class EditorViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private fun viewModel(
        contents: FakeContentsRepository,
    ): EditorViewModel {
        val state = SavedStateHandle(mapOf("owner" to "o", "repo" to "r"))
        return EditorViewModel(state, GetFileUseCase(contents), SaveFileUseCase(contents))
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun loadsFileOnInit() = runTest(dispatcher) {
        val contents = FakeContentsRepository(
            getResult = Result.success(ContentFile("README.md", "hello", "sha1")),
        )
        val vm = viewModel(contents)

        advanceUntilIdle()

        assertEquals("hello", vm.state.value.file?.content)
        assertEquals("sha1", vm.state.value.file?.sha)
    }

    @Test
    fun saveWritesContentAndSha() = runTest(dispatcher) {
        val contents = FakeContentsRepository(
            getResult = Result.success(ContentFile("README.md", "hello", "sha1")),
        )
        val vm = viewModel(contents)
        advanceUntilIdle()

        vm.save("neu")
        advanceUntilIdle()

        assertEquals("neu", contents.putContent)
        assertEquals("sha1", contents.putSha)
        assertEquals("Gespeichert", vm.state.value.message)
    }

    @Test
    fun largeFileShowsError() = runTest(dispatcher) {
        val contents = FakeContentsRepository(
            getResult = Result.failure(AppError.Api("Datei zu groß für MVP-Editor")),
        )
        val vm = viewModel(contents)

        advanceUntilIdle()

        val error = vm.state.value.error
        assertTrue(error is AppError.Api)
        assertEquals("Datei zu groß für MVP-Editor", (error as AppError.Api).message)
    }
}