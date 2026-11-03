package com.pisa.app.feature.question.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.domain.usecase.ObserveAnswerUseCase
import com.pisa.app.feature.question.domain.usecase.ObserveQuestionUseCase
import com.pisa.app.feature.question.domain.usecase.SaveAnswerUseCase
import com.pisa.app.feature.question.fake.FakeAnswerRepository
import com.pisa.app.feature.question.fake.FakeQuestionRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class QuestionDetailViewModelTest {

    // Shared with runTest(...) so viewModelScope (Dispatchers.Main) and the test body use one scheduler.
    private val testDispatcher = StandardTestDispatcher()

    private val question = Question(number = 1, text = "Erste Frage", points = 3)
    private val questions = FakeQuestionRepository(initial = listOf(question))
    private val answers = FakeAnswerRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Navigation puts the route's arguments into the SavedStateHandle under their property names. */
    private fun viewModel(number: Int = 1) = QuestionDetailViewModel(
        savedStateHandle = SavedStateHandle(mapOf("number" to number)),
        observeQuestion = ObserveQuestionUseCase(questions),
        observeAnswer = ObserveAnswerUseCase(answers),
        saveAnswer = SaveAnswerUseCase(answers),
    )

    @Test
    fun `starts loading the question from the route`() {
        // When
        val viewModel = viewModel(number = 1)

        // Then
        assertEquals(QuestionDetailUiState(questionNumber = 1), viewModel.uiState.value)
    }

    @Test
    fun `shows the question without an answer`() = runTest(testDispatcher) {
        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        assertEquals(
            QuestionDetailUiState(questionNumber = 1, isLoading = false, question = question.toUiModel()),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `shows the stored answer and whether it is synced`() = runTest(testDispatcher) {
        // Given
        answers.answers.value = mapOf(
            1 to Answer(questionNumber = 1, text = "Notiz", updatedAt = Instant.fromEpochMilliseconds(0), isSynced = false),
        )

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals("Notiz", state.answer)
        assertEquals(false, state.isAnswerSynced)
    }

    @Test
    fun `reports an unknown question as not found`() = runTest(testDispatcher) {
        // When
        val viewModel = viewModel(number = 99)
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.uiState.value.isNotFound)
    }

    @Test
    fun `saving stores the answer and shows it as saved but not synced`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        answers.saveGate = gate

        viewModel.uiState.test {
            assertEquals(false, awaitItem().isSaving)

            // When
            viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz"))

            // Then
            assertEquals(true, awaitItem().isSaving)
            gate.complete(Unit)
            advanceUntilIdle()
            val saved = expectMostRecentItem()
            assertEquals(false, saved.isSaving)
            assertEquals("Fliegenpilz", saved.answer)
            assertEquals(false, saved.isAnswerSynced)
            assertEquals(null, saved.saveError)
        }
        assertEquals(listOf(1 to "Fliegenpilz"), answers.saved)
    }

    @Test
    fun `save and leave closes the screen once the answer is saved`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz", leaveAfterwards = true))
        advanceUntilIdle()

        // Then
        assertEquals(listOf(1 to "Fliegenpilz"), answers.saved)
        assertEquals(true, viewModel.uiState.value.closeScreen)
    }

    @Test
    fun `save and leave keeps the screen open when saving fails`() = runTest(testDispatcher) {
        // Given
        answers.saveResult = Result.failure(IllegalStateException("disk full"))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz", leaveAfterwards = true))
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(false, state.closeScreen)
        assertEquals("disk full", state.saveError)
    }

    @Test
    fun `shows the error when saving fails`() = runTest(testDispatcher) {
        // Given
        answers.saveResult = Result.failure(IllegalStateException("disk full"))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz"))
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals("disk full", state.saveError)
        assertEquals(false, state.isSaving)
        assertEquals("", state.answer)
    }
}
