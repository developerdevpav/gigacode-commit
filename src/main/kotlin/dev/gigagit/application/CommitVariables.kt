package dev.gigagit.application

import dev.gigagit.domain.model.CommitContext
import dev.gigagit.domain.model.GeneratedCommit

/** Единый реестр поддерживаемых переменных пользовательских шаблонов. */
object CommitVariables {
    val contextNames: Set<String> = setOf(
        "branch",
        "branches",
        "repository",
        "repositoryRoot",
        "files",
        "fileCount",
        "diff",
        "currentMessage",
        "ticket",
        "language",
        "messageFormat",
        "outputContract",
    )

    val messageNames: Set<String> = setOf(
        "branch",
        "subject",
        "body",
        "br",
    )

    fun context(
        value: CommitContext,
        language: String,
        messageFormat: String,
        outputContract: String,
    ): Map<String, String> = mapOf(
        "branch" to value.branch,
        "branches" to value.branches,
        "repository" to value.repository,
        "repositoryRoot" to value.repositoryRoot,
        "files" to value.files,
        "fileCount" to value.fileCount.toString(),
        "diff" to value.diff,
        "currentMessage" to value.currentMessage,
        "ticket" to value.ticket,
        "language" to language,
        "messageFormat" to messageFormat,
        "outputContract" to outputContract,
    )

    /**
     * Формирует значения публичного шаблона сообщения.
     * В `{branch}` сначала подставляется номер задачи из ветки, затем полное имя ветки.
     */
    fun message(
        context: CommitContext,
        value: GeneratedCommit,
    ): Map<String, String> = mapOf(
        "branch" to context.ticket.ifBlank { context.branch },
        "subject" to value.subject,
        "body" to value.body,
        "br" to "\n",
    )
}
