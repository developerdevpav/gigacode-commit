package dev.gigagit.domain.model

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Стандартная форма сообщения commit")
class CommitMessageMoodTest {
    @Test
    @DisplayName("по умолчанию описывает уже выполненный результат")
    fun usesCompletedResultByDefault() {
        assertThat(CommitMessageMood.DEFAULT).isEqualTo(CommitMessageMood.COMPLETED_RESULT)
    }
}
