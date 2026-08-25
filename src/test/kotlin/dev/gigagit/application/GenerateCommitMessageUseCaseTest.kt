package dev.gigagit.application

import dev.gigagit.domain.model.CliProfile
import dev.gigagit.domain.model.CommitContext
import dev.gigagit.domain.model.CommitMessageDetailLevel
import dev.gigagit.domain.model.CommitMessageMood
import dev.gigagit.domain.model.ResponseFormat
import dev.gigagit.domain.port.AiCliClient
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.nio.file.Path
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

@DisplayName("Форма заголовка в запросе генерации commit message")
class GenerateCommitMessageUseCaseTest {
    @Test
    @DisplayName("передаёт требование инфинитивного заголовка в структурированный контракт")
    fun addsInfinitiveInstructionToStructuredContract() {
        val client = RecordingAiCliClient()

        generate(client, CommitMessageMood.INFINITIVE)

        assertThat(client.prompt)
            .contains("глаголом в неопределённой форме")
            .contains("«Добавить», «Исправить» или «Настроить»")
            .contains("без имени ветки, номера задачи, префикса")
    }

    @Test
    @DisplayName("передаёт требование изъявительного заголовка в структурированный контракт")
    fun addsIndicativeInstructionToStructuredContract() {
        val client = RecordingAiCliClient()

        generate(client, CommitMessageMood.INDICATIVE)

        assertThat(client.prompt)
            .contains("глаголом в изъявительном наклонении")
            .contains("«Добавляет», «Исправляет» или «Настраивает»")
    }

    @Test
    @DisplayName("передаёт требование описывать уже выполненный результат")
    fun addsCompletedResultInstructionToStructuredContract() {
        val client = RecordingAiCliClient()

        generate(client, CommitMessageMood.COMPLETED_RESULT)

        assertThat(client.prompt)
            .contains("как уже выполненный результат")
            .contains("краткие страдательные причастия прошедшего времени")
            .contains("«Добавлено», «Изменено», «Исправлено», «Удалено», «Обновлено», «Реализовано»")
            .contains("Не используй инфинитивы: «Добавить», «Изменить», «Исправить»")
    }

    @Test
    @DisplayName("передаёт требование краткого описания изменений")
    fun addsConciseDetailInstructionToStructuredContract() {
        val client = RecordingAiCliClient()

        generate(client, detailLevel = CommitMessageDetailLevel.CONCISE)

        assertThat(client.prompt)
            .contains("одним коротким предложением до 160 символов")
            .contains("Укажи только главное изменение")
    }

    @Test
    @DisplayName("передаёт требование подробного описания без выдуманных изменений")
    fun addsDetailedInstructionToStructuredContract() {
        val client = RecordingAiCliClient()

        generate(client, detailLevel = CommitMessageDetailLevel.DETAILED)

        assertThat(client.prompt)
            .contains("тремя-шестью содержательными предложениями до 1200 символов")
            .contains("не раздувай описание и не придумывай отсутствующие изменения")
    }

    private fun generate(
        client: RecordingAiCliClient,
        messageMood: CommitMessageMood = CommitMessageMood.DEFAULT,
        detailLevel: CommitMessageDetailLevel = CommitMessageDetailLevel.DEFAULT,
    ): String = runSuspend {
        GenerateCommitMessageUseCase(client).generate(
            GenerateCommitMessageUseCase.Request(
                profile = CliProfile(responseFormat = ResponseFormat.STRUCTURED_JSON),
                context = context(),
                workingDirectory = Path.of("/workspace/gigagit"),
                promptTemplate = "{outputContract}\n\n{diff}",
                messageTemplate = "{branch}: {subject}{br}{br}{body}",
                language = "Русский",
                messageMood = messageMood,
                detailLevel = detailLevel,
            ),
        )
    }

    private fun context() = CommitContext(
        branch = "feature/PROJ-123-ai-commit",
        branches = "gigagit: feature/PROJ-123-ai-commit",
        repository = "gigagit",
        repositoryRoot = "/workspace/gigagit",
        files = "src/CommitService.kt",
        fileCount = 1,
        diff = "+ generate commit message",
        currentMessage = "",
        ticket = "PROJ-123",
    )

    private class RecordingAiCliClient : AiCliClient {
        var prompt: String = ""
            private set

        override suspend fun execute(
            profile: CliProfile,
            prompt: String,
            workingDirectory: Path,
            placeholders: Map<String, String>,
        ): String {
            this.prompt = prompt
            return """{"subject":"Добавить настройку","body":"Добавлена настройка формы заголовка."}"""
        }
    }

    private fun <T> runSuspend(block: suspend () -> T): T {
        var outcome: Result<T>? = null
        block.startCoroutine(object : Continuation<T> {
            override val context = EmptyCoroutineContext

            override fun resumeWith(result: Result<T>) {
                outcome = result
            }
        })
        return outcome?.getOrThrow() ?: error("Тестовый suspend-сценарий не завершился синхронно")
    }
}
