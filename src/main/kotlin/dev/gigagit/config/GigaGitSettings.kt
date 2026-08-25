package dev.gigagit.config

import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import com.intellij.openapi.components.SerializablePersistentStateComponent
import dev.gigagit.domain.model.AgentType
import dev.gigagit.domain.model.CliProfile
import dev.gigagit.domain.model.CommitMessageDetailLevel
import dev.gigagit.domain.model.CommitMessageLanguage
import dev.gigagit.domain.model.CommitMessageMood

/**
 * Глобальные настройки GigaGit. Состояние обновляется атомарно через copy-on-write.
 *
 * @author Sorface Developer
 */
@Service(Service.Level.APP)
@State(name = "GigaGitSettings", storages = [Storage("GigaGit.xml")])
class GigaGitSettings : SerializablePersistentStateComponent<GigaGitSettings.State>(State()) {
    var value: State
        get() = state.let { current ->
            current
                .migrateGigacodeProfile()
                .migrateLanguage()
                .migratePromptTemplate()
                .migrateMessageTemplate()
        }
        set(value) {
            updateState { value }
        }

    data class State(
        @JvmField val selectedAgent: AgentType = AgentType.CODEX,
        @JvmField val codexProfile: CliProfile = CliProfileDefaults.codex(),
        @JvmField val gigacodeProfile: CliProfile = CliProfileDefaults.gigacode(),
        @JvmField val language: String = CommitMessageLanguage.DEFAULT.displayName,
        @JvmField val messageMood: CommitMessageMood = CommitMessageMood.DEFAULT,
        @JvmField val detailLevel: CommitMessageDetailLevel = CommitMessageDetailLevel.DEFAULT,
        @JvmField val promptTemplate: String = DEFAULT_PROMPT_TEMPLATE,
        @JvmField val messageTemplate: String = DEFAULT_MESSAGE_TEMPLATE,
        @JvmField val maxDiffCharacters: Int = 30_000,
        @JvmField val ticketPattern: String = "[A-Z][A-Z0-9]+-\\d+",
    ) {
        fun activeProfile(): CliProfile = when (selectedAgent) {
            AgentType.CODEX -> codexProfile
            AgentType.GIGACODE -> gigacodeProfile
        }

    }

    companion object {
        fun getInstance(): GigaGitSettings = service()

        val DEFAULT_PROMPT_TEMPLATE = """
            Сформируй точное и информативное Git commit message по выбранным изменениям.
            Язык сообщения: {language}.

            Репозиторий: {repository}
            Ветка: {branch}
            {?ticket}Задача: {ticket}{/?ticket}
            Файлов: {fileCount}
            Список файлов:
            {files}

            Diff выбранных изменений:
            {diff}

            Требуемый формат итогового сообщения:
            {messageFormat}

            {outputContract}
        """.trimIndent()

        const val DEFAULT_MESSAGE_TEMPLATE = "{branch}: {subject}{br}{br}{body}"

        private val LEGACY_PROMPT_TEMPLATE = """
            Сформируй точное и информативное Git commit message по выбранным изменениям.
            Язык сообщения: {language}.

            Репозиторий: {repository}
            Ветка: {branch}
            {?ticket}Задача: {ticket}{/?ticket}
            Файлов: {fileCount}
            Список файлов:
            {files}

            Последние сообщения commit для понимания стиля:
            {recentCommits}

            Diff выбранных изменений:
            {diff}

            Требуемый формат итогового сообщения:
            {messageFormat}

            {outputContract}
        """.trimIndent()

        private const val LEGACY_MESSAGE_TEMPLATE =
            "{type}{?scope}({scope}){/?scope}: {subject}{?body}\n\n{body}{/?body}{?breakingChange}\n\nBREAKING CHANGE: {breakingChange}{/?breakingChange}{?footer}\n\n{footer}{/?footer}"

        private fun State.migratePromptTemplate(): State =
            if (promptTemplate == LEGACY_PROMPT_TEMPLATE) copy(promptTemplate = DEFAULT_PROMPT_TEMPLATE) else this

        private fun State.migrateMessageTemplate(): State =
            if (messageTemplate == LEGACY_MESSAGE_TEMPLATE) copy(messageTemplate = DEFAULT_MESSAGE_TEMPLATE) else this

        private fun State.migrateLanguage(): State {
            val normalizedLanguage = CommitMessageLanguage.fromStored(language).displayName
            return if (normalizedLanguage == language) this else copy(language = normalizedLanguage)
        }

        private fun State.migrateGigacodeProfile(): State {
            val migratedProfile = CliProfileDefaults.migrateLegacyGigacode(gigacodeProfile)
            return if (migratedProfile == gigacodeProfile) this else copy(gigacodeProfile = migratedProfile)
        }
    }
}
