package dev.gigagit.domain.model

/**
 * Способ передачи запроса в CLI.
 *
 * @author Sorface Developer
 */
enum class PromptTransport {
    STDIN,
    ARGUMENT,
    TEMP_FILE,
}

/**
 * Источник итогового ответа агента.
 *
 * @author Sorface Developer
 */
enum class ResponseSource {
    STDOUT,
    RESPONSE_FILE,
}

/**
 * Формат ответа агента.
 *
 * @author Sorface Developer
 */
enum class ResponseFormat {
    STRUCTURED_JSON,
    PLAIN_TEXT,
}

/**
 * Явный аргумент командной строки. Пустой [key] означает позиционный аргумент.
 *
 * @property enabled добавлять ли аргумент при запуске;
 * @property key ключ CLI, например `--model`;
 * @property value значение или позиционный аргумент;
 * @author Sorface Developer
 */
data class CliArgument(
    @JvmField val enabled: Boolean = true,
    @JvmField val key: String = "",
    @JvmField val value: String = "",
)

/**
 * Полная конфигурация одного локального CLI-профиля.
 *
 * @author Sorface Developer
 */
data class CliProfile(
    @JvmField val executable: String = "",
    @JvmField val arguments: List<CliArgument> = emptyList(),
    @JvmField val promptTransport: PromptTransport = PromptTransport.STDIN,
    @JvmField val responseSource: ResponseSource = ResponseSource.STDOUT,
    @JvmField val responseFormat: ResponseFormat = ResponseFormat.STRUCTURED_JSON,
    @JvmField val timeoutSeconds: Int = 120,
)
