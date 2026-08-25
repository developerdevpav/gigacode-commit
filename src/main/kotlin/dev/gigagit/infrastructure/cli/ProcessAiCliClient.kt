package dev.gigagit.infrastructure.cli

import com.intellij.execution.configurations.PathEnvironmentVariableUtil
import dev.gigagit.domain.model.CliProfile
import dev.gigagit.domain.model.PromptTransport
import dev.gigagit.domain.model.ResponseSource
import dev.gigagit.domain.port.AiCliClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.io.path.absolutePathString
import kotlin.io.path.exists
import kotlin.io.path.readText

/**
 * Процессный адаптер CLI. Команда запускается напрямую, без shell-интерпретации,
 * поэтому значения prompt и пользовательских ключей не могут превратиться в shell-команды.
 *
 * @author Sorface Developer
 */
class ProcessAiCliClient : AiCliClient {
    private val commandBuilder = CliCommandBuilder()

    override suspend fun execute(
        profile: CliProfile,
        prompt: String,
        workingDirectory: Path,
        placeholders: Map<String, String>,
    ): String = withContext(Dispatchers.IO) {
        require(profile.executable.isNotBlank()) { "Не задан путь к AI CLI" }
        require(profile.timeoutSeconds in 1..3_600) { "Таймаут CLI должен быть от 1 до 3600 секунд" }

        val tempDirectory = Files.createTempDirectory("gigagit-")
        try {
            val promptFile = tempDirectory.resolve("prompt.txt")
            val schemaFile = tempDirectory.resolve("commit-schema.json")
            val responseFile = tempDirectory.resolve("response.txt")
            val stdoutFile = tempDirectory.resolve("stdout.txt")
            val stderrFile = tempDirectory.resolve("stderr.txt")
            Files.writeString(schemaFile, COMMIT_SCHEMA, StandardCharsets.UTF_8)

            val systemVariables = placeholders + mapOf(
                "prompt" to prompt,
                "promptFile" to promptFile.absolutePathString(),
                "schemaFile" to schemaFile.absolutePathString(),
                "responseFile" to responseFile.absolutePathString(),
                "workingDir" to workingDirectory.absolutePathString(),
            )
            when (profile.promptTransport) {
                PromptTransport.STDIN -> Unit
                PromptTransport.ARGUMENT -> require(commandBuilder.uses(profile, "prompt")) {
                    "Для режима ARGUMENT один из аргументов должен содержать {prompt}"
                }
                PromptTransport.TEMP_FILE -> {
                    require(commandBuilder.uses(profile, "promptFile")) {
                        "Для режима TEMP_FILE один из аргументов должен содержать {promptFile}"
                    }
                    Files.writeString(promptFile, prompt, StandardCharsets.UTF_8)
                }
            }
            if (profile.responseSource == ResponseSource.RESPONSE_FILE) {
                require(commandBuilder.uses(profile, "responseFile")) {
                    "Для RESPONSE_FILE один из аргументов должен содержать {responseFile}"
                }
            }

            val command = commandBuilder.build(profile, systemVariables).toMutableList().apply {
                this[0] = resolveExecutable(first())
            }
            val process = ProcessBuilder(command)
                .directory(workingDirectory.toFile())
                .redirectOutput(stdoutFile.toFile())
                .redirectError(stderrFile.toFile())
                .start()

            try {
                process.outputStream.bufferedWriter(StandardCharsets.UTF_8).use { input ->
                    if (profile.promptTransport == PromptTransport.STDIN) input.write(prompt)
                }
                waitFor(process, profile.timeoutSeconds)
            } finally {
                if (process.isAlive) {
                    process.destroy()
                    if (!process.waitFor(500, TimeUnit.MILLISECONDS)) process.destroyForcibly()
                }
            }

            val stderr = stderrFile.readText().trim()
            require(process.exitValue() == 0) {
                "AI CLI завершился с кодом ${process.exitValue()}: ${stderr.take(MAX_ERROR_LENGTH)}"
            }
            val response = when (profile.responseSource) {
                ResponseSource.STDOUT -> stdoutFile.readText()
                ResponseSource.RESPONSE_FILE -> {
                    require(responseFile.exists()) { "AI CLI не создал файл ответа {responseFile}" }
                    responseFile.readText()
                }
            }
            require(response.isNotBlank()) {
                "AI CLI вернул пустой ответ${stderr.takeIf(String::isNotBlank)?.let { ": ${it.take(MAX_ERROR_LENGTH)}" }.orEmpty()}"
            }
            response
        } finally {
            tempDirectory.toFile().deleteRecursively()
        }
    }

    private suspend fun waitFor(process: Process, timeoutSeconds: Int) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(timeoutSeconds.toLong())
        while (!process.waitFor(POLL_INTERVAL_MILLIS, TimeUnit.MILLISECONDS)) {
            currentCoroutineContext().ensureActive()
            if (System.nanoTime() >= deadline) {
                throw IllegalStateException("Превышен таймаут AI CLI: $timeoutSeconds сек.")
            }
        }
    }

    private fun resolveExecutable(value: String): String {
        if (value.contains('/') || value.contains('\\')) return value
        return PathEnvironmentVariableUtil.findInPath(value)?.absolutePath ?: value
    }

    private companion object {
        const val POLL_INTERVAL_MILLIS = 100L
        const val MAX_ERROR_LENGTH = 4_000
        val COMMIT_SCHEMA = """
            {
              "type": "object",
              "additionalProperties": false,
              "properties": {
                "subject": { "type": "string" },
                "body": { "type": "string" }
              },
              "required": ["subject", "body"]
            }
        """.trimIndent()
    }
}
