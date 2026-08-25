package dev.gigagit.application

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Разбор структурированного ответа AI CLI")
class AgentResponseParserTest {
    private val parser = AgentResponseParser()

    @Test
    @DisplayName("извлекает commit из Markdown JSON fence")
    fun parsesFencedJson() {
        val result = parser.parse(
            """
                ```json
                {"subject":"add profiles","body":"details"}
                ```
            """.trimIndent(),
        )

        assertThat(result.subject).isEqualTo("add profiles")
        assertThat(result.body).isEqualTo("details")
    }

    @Test
    @DisplayName("принимает объект внутри поля commit")
    fun parsesNestedCommit() {
        val result = parser.parse("""{"commit":{"subject":"nested","body":"description"}}""")

        assertThat(result.subject).isEqualTo("nested")
    }

    @Test
    @DisplayName("отклоняет ответ без subject")
    fun rejectsMissingSubject() {
        assertThatThrownBy { parser.parse("""{"body":"description"}""") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("subject")
    }
}
