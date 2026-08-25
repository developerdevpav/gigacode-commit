package dev.gigagit.domain.model

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Стандартная подробность сообщения commit")
class CommitMessageDetailLevelTest {
    @Test
    @DisplayName("по умолчанию использует сбалансированное описание")
    fun usesBalancedDetailByDefault() {
        assertThat(CommitMessageDetailLevel.DEFAULT).isEqualTo(CommitMessageDetailLevel.BALANCED)
    }
}
