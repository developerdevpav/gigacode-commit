package dev.gigagit.application

import dev.gigagit.domain.model.CommitContext
import dev.gigagit.domain.model.GeneratedCommit
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Переменные шаблона сообщения")
class CommitVariablesTest {
    private val templateEngine = TemplateEngine()

    @Test
    @DisplayName("формирует сообщение с номером задачи и переносами строк")
    fun rendersTicketAndLineBreaks() {
        val variables = CommitVariables.message(
            context(ticket = "PROJ-123"),
            GeneratedCommit(
                subject = "добавить генерацию сообщения",
                body = "Передавать выбранные изменения в AI CLI.",
            ),
        )

        val result = templateEngine.render("{branch}: {subject}{br}{br}{body}", variables)

        assertThat(result).isEqualTo(
            "PROJ-123: добавить генерацию сообщения\n\nПередавать выбранные изменения в AI CLI.",
        )
    }

    @Test
    @DisplayName("использует имя ветки, когда номер задачи не найден")
    fun fallsBackToBranchName() {
        val variables = CommitVariables.message(
            context(branch = "feature/ai-commit", ticket = ""),
            GeneratedCommit(subject = "добавить генерацию сообщения"),
        )

        assertThat(variables["branch"]).isEqualTo("feature/ai-commit")
        assertThat(variables.keys).containsExactlyInAnyOrder("branch", "subject", "body", "br")
    }

    private fun context(
        branch: String = "feature/PROJ-123-ai-commit",
        ticket: String,
    ) = CommitContext(
        branch = branch,
        branches = "gigagit: $branch",
        repository = "gigagit",
        repositoryRoot = "/workspace/gigagit",
        files = "src/CommitService.kt",
        fileCount = 1,
        diff = "+ generate commit message",
        currentMessage = "",
        ticket = ticket,
    )
}
