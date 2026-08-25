package dev.gigagit.application

import com.intellij.notification.Notification
import com.intellij.notification.NotificationType
import com.intellij.notification.Notifications
import com.intellij.openapi.application.EDT
import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import com.intellij.openapi.vcs.changes.Change
import com.intellij.platform.ide.progress.withBackgroundProgress
import dev.gigagit.config.GigaGitSettings
import dev.gigagit.infrastructure.cli.ProcessAiCliClient
import dev.gigagit.infrastructure.git.IdeaCommitContextProvider
import dev.gigagit.ui.action.CommitPanelGateway
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Проектный координатор UI-сценария. Управляет конкурентным запуском, прогрессом и уведомлениями,
 * не смешивая эти обязанности с генерацией сообщения.
 *
 * @author Sorface Developer
 */
@Service(Service.Level.PROJECT)
class CommitGenerationService(
    private val project: Project,
    private val coroutineScope: CoroutineScope,
) {
    private val running = AtomicBoolean(false)
    private val contextProvider = IdeaCommitContextProvider()
    private val useCase = GenerateCommitMessageUseCase(ProcessAiCliClient())

    internal fun generate(selection: Selection, commitTarget: CommitPanelGateway.Target) {
        if (!running.compareAndSet(false, true)) {
            notify("Генерация сообщения commit уже выполняется.", NotificationType.WARNING)
            return
        }
        val settings = GigaGitSettings.getInstance().value
        val currentMessage = CommitPanelGateway.read(commitTarget)
        coroutineScope.launch {
            try {
                val message = withBackgroundProgress(
                    project,
                    "Генерация commit message через ${settings.selectedAgent.displayName}",
                    cancellable = true,
                ) {
                    val context = contextProvider.collect(
                        project = project,
                        changes = selection.changes,
                        selectedFiles = selection.files,
                        currentMessage = currentMessage,
                        maxDiffCharacters = settings.maxDiffCharacters,
                        ticketPattern = settings.ticketPattern,
                    )
                    useCase.generate(
                        GenerateCommitMessageUseCase.Request(
                            profile = settings.activeProfile(),
                            context = context,
                            workingDirectory = Path.of(context.repositoryRoot),
                            promptTemplate = settings.promptTemplate,
                            messageTemplate = settings.messageTemplate,
                            language = settings.language,
                            messageMood = settings.messageMood,
                            detailLevel = settings.detailLevel,
                        ),
                    )
                }
                withContext(Dispatchers.EDT) {
                    CommitPanelGateway.write(project, commitTarget, message)
                }
                notify("Сообщение commit сформировано через ${settings.selectedAgent.displayName}.")
            } catch (error: Throwable) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                notify(error.message ?: "Не удалось сформировать сообщение commit", NotificationType.ERROR)
            } finally {
                running.set(false)
            }
        }
    }

    private fun notify(message: String, type: NotificationType = NotificationType.INFORMATION) {
        Notifications.Bus.notify(
            Notification("GigaCode Commit Notifications", "GigaCode Commit", message, type),
            project,
        )
    }

    data class Selection(
        val changes: Collection<Change>,
        val files: Collection<File>,
    )
}
