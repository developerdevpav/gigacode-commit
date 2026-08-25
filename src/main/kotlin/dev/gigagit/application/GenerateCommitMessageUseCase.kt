package dev.gigagit.application

import dev.gigagit.domain.model.CliProfile
import dev.gigagit.domain.model.CommitContext
import dev.gigagit.domain.model.CommitMessageDetailLevel
import dev.gigagit.domain.model.CommitMessageMood
import dev.gigagit.domain.model.ResponseFormat
import dev.gigagit.domain.port.AiCliClient
import java.nio.file.Path

/**
 * Единственный прикладной сценарий генерации commit message.
 *
 * @author Sorface Developer
 */
class GenerateCommitMessageUseCase(
    private val cliClient: AiCliClient,
    private val templateEngine: TemplateEngine = TemplateEngine(),
    private val responseParser: AgentResponseParser = AgentResponseParser(),
) {
    suspend fun generate(request: Request): String {
        validateTemplate(request.promptTemplate, CommitVariables.contextNames)
        validateTemplate(request.messageTemplate, CommitVariables.messageNames)

        val outputContract = when (request.profile.responseFormat) {
            ResponseFormat.STRUCTURED_JSON -> structuredOutputContract(request.messageMood, request.detailLevel)
            ResponseFormat.PLAIN_TEXT -> plainOutputContract(request.messageMood, request.detailLevel)
        }
        val contextVariables = CommitVariables.context(
            value = request.context,
            language = request.language,
            messageFormat = request.messageTemplate,
            outputContract = outputContract,
        )
        val prompt = templateEngine.render(request.promptTemplate, contextVariables)
        val rawResponse = cliClient.execute(
            profile = request.profile,
            prompt = prompt,
            workingDirectory = request.workingDirectory,
            placeholders = contextVariables,
        )

        val result = when (request.profile.responseFormat) {
            ResponseFormat.PLAIN_TEXT -> rawResponse
            ResponseFormat.STRUCTURED_JSON -> templateEngine.render(
                request.messageTemplate,
                CommitVariables.message(request.context, responseParser.parse(rawResponse)),
            )
        }
        return normalizeMessage(result)
    }

    private fun validateTemplate(template: String, allowed: Set<String>) {
        val unknown = templateEngine.variables(template) - allowed
        require(unknown.isEmpty()) { "Неизвестные переменные шаблона: ${unknown.joinToString()}" }
    }

    private fun normalizeMessage(value: String): String = value
        .lineSequence()
        .map(String::trimEnd)
        .joinToString("\n")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
        .also { require(it.isNotBlank()) { "AI CLI вернул пустое сообщение" } }

    data class Request(
        val profile: CliProfile,
        val context: CommitContext,
        val workingDirectory: Path,
        val promptTemplate: String,
        val messageTemplate: String,
        val language: String,
        val messageMood: CommitMessageMood,
        val detailLevel: CommitMessageDetailLevel,
    )

    private companion object {
        fun structuredOutputContract(
            messageMood: CommitMessageMood,
            detailLevel: CommitMessageDetailLevel,
        ): String = """
            Верни только JSON без Markdown со строковыми полями subject и body.
            subject обязателен и должен содержать только заголовок без имени ветки, номера задачи, префикса и Markdown.
            ${messageMood.subjectInstruction}
            body должен содержать отдельное описание без повторения subject и без Markdown.
            ${detailLevel.bodyInstruction}
            Соразмеряй body с фактическим объёмом diff: не раздувай описание и не придумывай отсутствующие изменения.
            Не добавляй поля и пояснения вне JSON.
        """.trimIndent()

        fun plainOutputContract(
            messageMood: CommitMessageMood,
            detailLevel: CommitMessageDetailLevel,
        ): String = """
            Верни только готовое сообщение commit без Markdown и дополнительных пояснений.
            ${messageMood.subjectInstruction}
            ${detailLevel.bodyInstruction}
            Соразмеряй описание с фактическим объёмом diff и не придумывай отсутствующие изменения.
        """.trimIndent()
    }
}
