package dev.gigagit.application

import com.google.gson.JsonParser
import dev.gigagit.domain.model.GeneratedCommit

/**
 * Преобразует структурированный JSON-ответ CLI в доменную модель.
 * Допускает Markdown fence и служебный текст до/после JSON.
 *
 * @author Sorface Developer
 */
class AgentResponseParser {
    fun parse(rawResponse: String): GeneratedCommit {
        val json = extractJson(rawResponse)
        val root = runCatching { JsonParser.parseString(json).asJsonObject }
            .getOrElse { throw IllegalArgumentException("AI CLI вернул некорректный JSON: ${it.message}", it) }
        val source = root.getAsJsonObject("commit") ?: root
        return GeneratedCommit(
            subject = source.string("subject"),
            body = source.string("body"),
        ).also {
            require(it.subject.isNotBlank()) { "В структурированном ответе AI отсутствует subject" }
        }
    }

    private fun extractJson(value: String): String {
        val trimmed = value.trim()
        val unfenced = trimmed
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = unfenced.indexOf('{')
        val end = unfenced.lastIndexOf('}')
        require(start >= 0 && end > start) { "AI CLI не вернул JSON-объект" }
        return unfenced.substring(start, end + 1)
    }

    private fun com.google.gson.JsonObject.string(name: String): String {
        val element = get(name) ?: return ""
        if (element.isJsonNull) return ""
        return element.asString
    }
}
