package dev.gigagit.config

import dev.gigagit.domain.model.CliArgument
import dev.gigagit.domain.model.CliProfile
import dev.gigagit.domain.model.PromptTransport
import dev.gigagit.domain.model.ResponseFormat
import dev.gigagit.domain.model.ResponseSource

/** Стандартные редактируемые профили локальных CLI. */
object CliProfileDefaults {
    fun codex(): CliProfile = CliProfile(
        executable = "codex",
        arguments = listOf(
            CliArgument(key = "", value = "exec"),
            CliArgument(key = "--sandbox", value = "read-only"),
            CliArgument(key = "--ephemeral"),
            CliArgument(key = "--color", value = "never"),
            CliArgument(key = "--output-schema", value = "{schemaFile}"),
            CliArgument(key = "--output-last-message", value = "{responseFile}"),
            CliArgument(key = "", value = "-"),
        ),
        promptTransport = PromptTransport.STDIN,
        responseSource = ResponseSource.RESPONSE_FILE,
        responseFormat = ResponseFormat.STRUCTURED_JSON,
        timeoutSeconds = 120,
    )

    fun gigacode(): CliProfile = CliProfile(
        executable = "gigacode",
        arguments = listOf(
            CliArgument(key = "--sandbox"),
            CliArgument(key = "--approval-mode", value = "plan"),
            CliArgument(key = "--output-format", value = "text"),
        ),
        promptTransport = PromptTransport.STDIN,
        responseSource = ResponseSource.STDOUT,
        responseFormat = ResponseFormat.STRUCTURED_JSON,
        timeoutSeconds = 120,
    )

    /** Обновляет только неизменённый пустой preset ранних версий плагина. */
    fun migrateLegacyGigacode(profile: CliProfile): CliProfile =
        if (profile == LEGACY_GIGACODE_PROFILE) gigacode() else profile

    private val LEGACY_GIGACODE_PROFILE = CliProfile(
        executable = "gigacode",
        arguments = emptyList(),
        promptTransport = PromptTransport.STDIN,
        responseSource = ResponseSource.STDOUT,
        responseFormat = ResponseFormat.STRUCTURED_JSON,
        timeoutSeconds = 120,
    )
}
