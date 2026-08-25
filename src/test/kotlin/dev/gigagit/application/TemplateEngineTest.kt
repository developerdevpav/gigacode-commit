package dev.gigagit.application

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Шаблонизатор пользовательских сообщений")
class TemplateEngineTest {
    private val engine = TemplateEngine()

    @Test
    @DisplayName("подставляет переменные и оставляет заполненный условный блок")
    fun rendersVariablesAndPresentCondition() {
        val result = engine.render(
            "{type}{?scope}({scope}){/?scope}: {subject}",
            mapOf("type" to "feat", "scope" to "cli", "subject" to "добавить профиль"),
        )

        assertThat(result).isEqualTo("feat(cli): добавить профиль")
    }

    @Test
    @DisplayName("удаляет условный блок для пустой переменной")
    fun removesAbsentCondition() {
        val result = engine.render(
            "{type}{?scope}({scope}){/?scope}: {subject}",
            mapOf("type" to "fix", "scope" to "", "subject" to "исправить запуск"),
        )

        assertThat(result).isEqualTo("fix: исправить запуск")
    }

    @Test
    @DisplayName("поддерживает литеральные фигурные скобки")
    fun preservesEscapedBraces() {
        assertThat(engine.render("JSON: {{\"value\": \"{subject}\"}}", mapOf("subject" to "ok")))
            .isEqualTo("JSON: {\"value\": \"ok\"}")
    }

    @Test
    @DisplayName("сообщает обо всех неизвестных переменных")
    fun rejectsUnknownVariables() {
        assertThatThrownBy { engine.render("{known} {unknown}", mapOf("known" to "ok")) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("unknown")
    }
}
