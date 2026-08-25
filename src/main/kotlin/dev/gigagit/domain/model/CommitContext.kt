package dev.gigagit.domain.model

/**
 * Снимок выбранных для commit изменений, передаваемый в шаблон запроса.
 *
 * @author Sorface Developer
 */
data class CommitContext(
    val branch: String,
    val branches: String,
    val repository: String,
    val repositoryRoot: String,
    val files: String,
    val fileCount: Int,
    val diff: String,
    val currentMessage: String,
    val ticket: String,
)
