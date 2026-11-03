package com.pisa.app.feature.question.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.pisa.app.feature.question.domain.usecase.ObserveAnswerUseCase
import com.pisa.app.feature.question.domain.usecase.ObserveQuestionUseCase
import com.pisa.app.feature.question.domain.usecase.SaveAnswerUseCase
import com.pisa.app.feature.question.presentation.navigation.QuestionDetailRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/** Shows the question from the [QuestionDetailRoute] and lets the user note an answer to it. */
@KoinViewModel
class QuestionDetailViewModel(
    savedStateHandle: SavedStateHandle,
    observeQuestion: ObserveQuestionUseCase,
    observeAnswer: ObserveAnswerUseCase,
    private val saveAnswer: SaveAnswerUseCase,
) : ViewModel() {

    private val questionNumber: Int = savedStateHandle.toRoute<QuestionDetailRoute>().number

    private val _uiState = MutableStateFlow(QuestionDetailUiState(questionNumber = questionNumber))
    val uiState: StateFlow<QuestionDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(observeQuestion(questionNumber), observeAnswer(questionNumber)) { question, answer ->
                question to answer
            }.collect { (question, answer) ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        question = question?.toUiModel(),
                        answer = answer?.text.orEmpty(),
                        isAnswerSynced = answer?.isSynced ?: true,
                    )
                }
            }
        }
    }

    fun onAction(action: QuestionDetailAction) {
        when (action) {
            is QuestionDetailAction.SaveAnswer -> save(action.text, action.leaveAfterwards)
        }
    }

    /**
     * Saves in [viewModelScope]. The screen must not navigate away before the save finished (that would
     * cancel it), so leaving afterwards is signalled through [QuestionDetailUiState.closeScreen].
     */
    private fun save(text: String, leaveAfterwards: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, saveError = null) }
            val error = saveAnswer(questionNumber, text).exceptionOrNull()
            _uiState.update {
                it.copy(
                    isSaving = false,
                    saveError = error?.let { e -> e.message ?: "Unknown error" },
                    closeScreen = leaveAfterwards && error == null,
                )
            }
        }
    }
}
