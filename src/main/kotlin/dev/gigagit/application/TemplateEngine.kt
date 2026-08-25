package dev.gigagit.application

/**
 * Безопасный минимальный шаблонизатор для пользовательских prompt и commit-шаблонов.
 * Поддерживает переменные `{name}`, условные блоки `{?name}...{/?name}` и
 * экранирование фигурных скобок через `{{` и `}}`.
 *
 * @author Sorface Developer
 */
class TemplateEngine {
    private val variablePattern = Regex("\\{([A-Za-z][A-Za-z0-9_]*)}")
    private val conditionalPattern = Regex(
        "\\{\\?([A-Za-z][A-Za-z0-9_]*)}([\\s\\S]*?)\\{/\\?\\1}",
    )

    /** Формирует текст и оставляет неизвестные переменные как ошибку конфигурации. */
    fun render(template: String, variables: Map<String, String>): String {
        val escapedOpen = "\u0000GIGAGIT_OPEN\u0000"
        val escapedClose = "\u0000GIGAGIT_CLOSE\u0000"
        var result = template
            .replace("{{", escapedOpen)
            .replace("}}", escapedClose)

        while (true) {
            val updated = conditionalPattern.replace(result) { match ->
                val name = match.groupValues[1]
                if (variables[name].orEmpty().isNotBlank()) match.groupValues[2] else ""
            }
            if (updated == result) break
            result = updated
        }

        val unknown = variablePattern.findAll(result)
            .map { it.groupValues[1] }
            .filterNot(variables::containsKey)
            .distinct()
            .toList()
        require(unknown.isEmpty()) {
            "Неизвестные переменные шаблона: ${unknown.joinToString()}"
        }

        return variablePattern.replace(result) { variables[it.groupValues[1]].orEmpty() }
            .replace(escapedOpen, "{")
            .replace(escapedClose, "}")
    }

    /** Возвращает имена всех переменных, включая условия. */
    fun variables(template: String): Set<String> = buildSet {
        variablePattern.findAll(template).forEach { add(it.groupValues[1]) }
        conditionalPattern.findAll(template).forEach { add(it.groupValues[1]) }
    }
}
