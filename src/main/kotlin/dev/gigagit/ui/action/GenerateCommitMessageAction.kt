package dev.gigagit.ui.action

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.components.service
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.vcs.CheckinProjectPanel
import com.intellij.openapi.vcs.CommitMessageI
import com.intellij.openapi.vcs.VcsDataKeys
import com.intellij.openapi.vcs.ui.Refreshable
import dev.gigagit.application.CommitGenerationService

/** AI-иконка генерации сообщения в штатной панели Commit. */
class GenerateCommitMessageAction : DumbAwareAction() {
    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.EDT

    override fun update(event: AnActionEvent) {
        val context = resolveContext(event)
        event.presentation.isEnabledAndVisible = event.project != null && context.commitTarget != null
    }

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return
        val context = resolveContext(event)
        val commitTarget = context.commitTarget ?: return
        val changes = context.panel?.selectedChanges.orEmpty()
        val files = context.panel?.files.orEmpty()
        if (changes.isEmpty() && files.isEmpty()) {
            com.intellij.openapi.ui.Messages.showWarningDialog(
                project,
                "Выберите хотя бы одно изменение в панели Commit.",
                "GigaCode Commit",
            )
            return
        }
        project.service<CommitGenerationService>().generate(
            CommitGenerationService.Selection(changes, files),
            commitTarget,
        )
    }

    private fun resolveContext(event: AnActionEvent): ActionContext {
        val refreshable = Refreshable.PANEL_KEY.getData(event.dataContext)
        val panel = refreshable as? CheckinProjectPanel
        val commitControl = VcsDataKeys.COMMIT_MESSAGE_CONTROL.getData(event.dataContext)
            ?: (refreshable as? CommitMessageI)
        val messageUi = VcsDataKeys.COMMIT_WORKFLOW_UI.getData(event.dataContext)?.commitMessageUi
        val document = VcsDataKeys.COMMIT_MESSAGE_DOCUMENT.getData(event.dataContext)
        val commitTarget = if (messageUi != null || document != null || commitControl != null) {
            CommitPanelGateway.Target(
                messageUi = messageUi,
                document = document,
                control = commitControl,
            )
        } else null
        return ActionContext(panel, commitTarget)
    }

    private data class ActionContext(
        val panel: CheckinProjectPanel?,
        val commitTarget: CommitPanelGateway.Target?,
    )
}
