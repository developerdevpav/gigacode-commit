package dev.gigagit.ui.action

import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.Document
import com.intellij.openapi.project.Project
import com.intellij.openapi.vcs.CommitMessageI
import com.intellij.vcs.commit.CommitMessageUi

/** Изолирует чтение и запись активного редактора сообщения commit. */
internal object CommitPanelGateway {
    data class Target(
        val messageUi: CommitMessageUi?,
        val document: Document?,
        val control: CommitMessageI?,
    )

    fun read(target: Target): String {
        target.messageUi?.let { return it.text.trim() }
        target.document?.let { return it.text.trim() }
        val control = target.control ?: return ""
        for (methodName in listOf("getComment", "getCommitMessage", "getText")) {
            val value = runCatching {
                control.javaClass.methods
                    .firstOrNull { it.name == methodName && it.parameterCount == 0 }
                    ?.invoke(control)
            }.getOrNull()
            if (value is String) return value.trim()
        }
        return ""
    }

    /** Записывает сообщение в активный редактор штатным API и проверяет результат. */
    fun write(project: Project, target: Target, message: String) {
        when {
            target.messageUi != null -> {
                target.messageUi.text = message
                target.messageUi.focus()
            }
            target.document != null -> {
                val document = target.document
                WriteCommandAction.runWriteCommandAction(
                    project,
                    "Вставить сообщение commit, сформированное AI",
                    null,
                    Runnable { document.setText(message) },
                )
            }
            target.control != null -> target.control.setCommitMessage(message)
            else -> error("Активное поле сообщения commit недоступно")
        }
        check(read(target) == message.trim()) {
            "IDE не подтвердила вставку сформированного сообщения в поле commit"
        }
    }
}
