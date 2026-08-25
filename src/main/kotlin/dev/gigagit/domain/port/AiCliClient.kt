package dev.gigagit.domain.port

import dev.gigagit.domain.model.CliProfile
import java.nio.file.Path

/**
 * Порт запуска локального AI CLI.
 *
 * @author Sorface Developer
 */
interface AiCliClient {
    /**
     * Выполняет CLI-профиль и возвращает необработанный итоговый ответ агента.
     *
     * @param profile конфигурация процесса;
     * @param prompt полностью сформированный запрос;
     * @param workingDirectory корень Git-репозитория;
     * @param placeholders дополнительные значения для аргументов CLI.
     */
    suspend fun execute(
        profile: CliProfile,
        prompt: String,
        workingDirectory: Path,
        placeholders: Map<String, String>,
    ): String
}
