package dev.gigagit.domain.model

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Поддерживаемые языки сообщения commit")
class CommitMessageLanguageTest {
    @Test
    @DisplayName("разрешает только русский и английский")
    fun containsOnlyRussianAndEnglish() {
        assertThat(CommitMessageLanguage.entries)
            .containsExactly(CommitMessageLanguage.RUSSIAN, CommitMessageLanguage.ENGLISH)
    }

    @Test
    @DisplayName("преобразует старое английское название")
    fun migratesLegacyEnglishName() {
        assertThat(CommitMessageLanguage.fromStored("English"))
            .isEqualTo(CommitMessageLanguage.ENGLISH)
    }

    @Test
    @DisplayName("заменяет неподдерживаемый язык русским")
    fun fallsBackToRussianForUnsupportedLanguage() {
        assertThat(CommitMessageLanguage.fromStored("Deutsch"))
            .isEqualTo(CommitMessageLanguage.RUSSIAN)
    }
}
