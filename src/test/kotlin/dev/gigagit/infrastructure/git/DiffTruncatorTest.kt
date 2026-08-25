package dev.gigagit.infrastructure.git

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Ограничение Git diff для prompt")
class DiffTruncatorTest {
    @Test
    @DisplayName("не меняет diff в пределах лимита")
    fun keepsShortDiff() {
        assertThat(DiffTruncator.truncate("diff --git a/a b/a\n+line", 1_000))
            .isEqualTo("diff --git a/a b/a\n+line")
    }

    @Test
    @DisplayName("сохраняет заголовок и помечает пропущенные строки")
    fun truncatesLongDiff() {
        val diff = buildString {
            appendLine("diff --git a/file b/file")
            appendLine("--- a/file")
            appendLine("+++ b/file")
            appendLine("@@ -1,100 +1,100 @@")
            repeat(300) { appendLine("+changed line $it with additional text") }
        }

        val result = DiffTruncator.truncate(diff, 1_000)

        assertThat(result).startsWith("diff --git")
        assertThat(result).contains("пропущено строк diff")
        assertThat(result.length).isLessThanOrEqualTo(1_000)
    }
}
