package dev.gigagit.infrastructure.cli

import dev.gigagit.domain.model.CliArgument
import dev.gigagit.domain.model.CliProfile

/**
 * Детерминированно преобразует явные пары ключ/значение в список аргументов процесса.
 * Пустой ключ означает позиционный аргумент, пустое значение — флаг без значения.
 *
 * @author Sorface Developer
 */
class CliCommandBuilder {
    fun build(profile: CliProfile, variables: Map<String, String>): List<String> = buildList {
        add(profile.executable)
        profile.arguments.filter(CliArgument::enabled).forEach { argument ->
            if (argument.key.isNotBlank()) add(expand(argument.key, variables))
            if (argument.value.isNotBlank()) add(expand(argument.value, variables))
        }
    }

    fun uses(profile: CliProfile, variable: String): Boolean = profile.arguments.any {
        it.enabled && (it.key.contains("{$variable}") || it.value.contains("{$variable}"))
    }

    private fun expand(value: String, variables: Map<String, String>): String {
        var result = value
        variables.forEach { (key, replacement) -> result = result.replace("{$key}", replacement) }
        val unresolved = PLACEHOLDER.findAll(result).map { it.groupValues[1] }.distinct().toList()
        require(unresolved.isEmpty()) { "Неизвестные переменные аргумента CLI: ${unresolved.joinToString()}" }
        return result
    }

    private companion object {
        val PLACEHOLDER = Regex("\\{([A-Za-z][A-Za-z0-9_]*)}")
    }
}
