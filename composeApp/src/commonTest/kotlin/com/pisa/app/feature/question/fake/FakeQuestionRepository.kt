package com.pisa.app.feature.question.fake

import androidx.paging.PagingData
import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.domain.repository.QuestionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeQuestionRepository(
    initial: List<Question> = emptyList(),
    var syncResult: Result<Unit> = Result.success(Unit),
) : QuestionRepository {
    val questions = MutableStateFlow(initial)
    var syncCalls: Int = 0
        private set

    override fun observeQuestions(): Flow<List<Question>> = questions

    override fun observePagedQuestions(): Flow<PagingData<Question>> = questions.map { PagingData.from(it) }

    override suspend fun sync(): Result<Unit> {
        syncCalls++
        return syncResult
    }
}
