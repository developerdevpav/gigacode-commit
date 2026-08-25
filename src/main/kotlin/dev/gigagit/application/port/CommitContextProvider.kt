package dev.gigagit.application.port

import com.intellij.openapi.project.Project
import com.intellij.openapi.vcs.changes.Change
import dev.gigagit.domain.model.CommitContext
import java.io.File

/**
 * Порт получения Git-контекста выбранных в Commit panel изменений.
 *
 * @author Sorface Developer
 */
interface CommitContextProvider {
    /** Собирает неизменяемый контекст для одного запуска генерации. */
    suspend fun collect(
        project: Project,
        changes: Collection<Change>,
        selectedFiles: Collection<File>,
        currentMessage: String,
        maxDiffCharacters: Int,
        ticketPattern: String,
    ): CommitContext
}
