package com.pisa.app.feature.question.presentation

/**
 * Immutable UI state exposed by [QuestionDetailViewModel].
 *
 * The answer being typed lives in the editor; [answer] is the last saved version (Markdown), so the
 * screen can tell whether there are unsaved changes. [isAnswerSynced] is false while the saved answer
 * has not reached the backend yet. [closeScreen] asks the screen to navigate up (after save-and-leave).
 */
data class QuestionDetailUiState(
    val questionNumber: Int,
    val isLoading: Boolean = true,
    val question: QuestionUiModel? = null,
    val answer: String = "",
    val isAnswerSynced: Boolean = true,
    val isSaving: Boolean = false,
    val saveError: String? = null,
    val closeScreen: Boolean = false,
) {
    /** Loaded, but there is no question with [questionNumber]. */
    val isNotFound: Boolean get() = !isLoading && question == null
}
