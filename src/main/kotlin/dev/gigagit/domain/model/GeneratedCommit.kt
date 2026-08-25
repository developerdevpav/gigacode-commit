package dev.gigagit.domain.model

/**
 * Структурированный результат генерации, не зависящий от конечного шаблона сообщения.
 *
 * @author Sorface Developer
 */
data class GeneratedCommit(
    val subject: String,
    val body: String = "",
)
