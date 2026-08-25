package dev.gigagit.ui.settings

import com.intellij.ui.JBColor
import com.intellij.ui.ContextHelpLabel
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTabbedPane
import com.intellij.ui.components.JBTextArea
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import dev.gigagit.application.CommitVariables
import dev.gigagit.application.TemplateEngine
import dev.gigagit.config.CliProfileDefaults
import dev.gigagit.config.GigaGitSettings
import dev.gigagit.domain.model.AgentType
import dev.gigagit.domain.model.CliProfile
import dev.gigagit.domain.model.CommitContext
import dev.gigagit.domain.model.CommitMessageDetailLevel
import dev.gigagit.domain.model.CommitMessageLanguage
import dev.gigagit.domain.model.CommitMessageMood
import dev.gigagit.domain.model.GeneratedCommit
import dev.gigagit.domain.model.PromptTransport
import dev.gigagit.domain.model.ResponseFormat
import dev.gigagit.domain.model.ResponseSource
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.Insets
import javax.swing.JButton
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JSpinner
import javax.swing.JTable
import javax.swing.ListSelectionModel
import javax.swing.SpinnerNumberModel

internal class GigaGitSettingsPanel {
    val component: JComponent

    private val templateEngine = TemplateEngine()
    private val agentCombo = JComboBox(AgentType.entries.toTypedArray())
    private val executableField = JBTextField()
    private val transportCombo = JComboBox(PromptTransport.entries.toTypedArray())
    private val responseSourceCombo = JComboBox(ResponseSource.entries.toTypedArray())
    private val responseFormatCombo = JComboBox(ResponseFormat.entries.toTypedArray())
    private val timeoutSpinner = JSpinner(SpinnerNumberModel(120, 1, 3_600, 5))
    private val argumentsModel = CliArgumentsTableModel()
    private val argumentsTable = JTable(argumentsModel)

    private val languageCombo = JComboBox(CommitMessageLanguage.entries.toTypedArray())
    private val messageMoodCombo = JComboBox(CommitMessageMood.entries.toTypedArray())
    private val detailLevelCombo = JComboBox(CommitMessageDetailLevel.entries.toTypedArray())
    private val maxDiffSpinner = JSpinner(SpinnerNumberModel(30_000, 1_000, 1_000_000, 1_000))
    private val ticketPatternField = JBTextField()
    private val promptArea = editorArea(18)
    private val messageTemplateArea = editorArea(8)
    private val previewArea = editorArea(9).apply {
        isEditable = false
        background = JBColor.PanelBackground
    }

    private var codexProfile = CliProfileDefaults.codex()
    private var gigacodeProfile = CliProfileDefaults.gigacode()
    private var loadedAgent = AgentType.CODEX
    private var loading = false

    init {
        argumentsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION)
        argumentsTable.fillsViewportHeight = true
        argumentsTable.rowHeight = JBUI.scale(24)
        argumentsTable.columnModel.getColumn(0).preferredWidth = JBUI.scale(70)
        argumentsTable.columnModel.getColumn(1).preferredWidth = JBUI.scale(190)
        argumentsTable.columnModel.getColumn(2).preferredWidth = JBUI.scale(430)

        agentCombo.renderer = object : javax.swing.DefaultListCellRenderer() {
            override fun getListCellRendererComponent(
                list: javax.swing.JList<*>?,
                value: Any?,
                index: Int,
                isSelected: Boolean,
                cellHasFocus: Boolean,
            ): java.awt.Component = super.getListCellRendererComponent(
                list,
                (value as? AgentType)?.displayName ?: value,
                index,
                isSelected,
                cellHasFocus,
            )
        }
        agentCombo.addActionListener {
            if (!loading) {
                storeProfile(loadedAgent)
                loadedAgent = selectedAgent()
                loadProfile(profile(loadedAgent))
            }
        }
        languageCombo.renderer = object : javax.swing.DefaultListCellRenderer() {
            override fun getListCellRendererComponent(
                list: javax.swing.JList<*>?,
                value: Any?,
                index: Int,
                isSelected: Boolean,
                cellHasFocus: Boolean,
            ): java.awt.Component = super.getListCellRendererComponent(
                list,
                (value as? CommitMessageLanguage)?.displayName ?: value,
                index,
                isSelected,
                cellHasFocus,
            )
        }
        messageMoodCombo.renderer = object : javax.swing.DefaultListCellRenderer() {
            override fun getListCellRendererComponent(
                list: javax.swing.JList<*>?,
                value: Any?,
                index: Int,
                isSelected: Boolean,
                cellHasFocus: Boolean,
            ): java.awt.Component = super.getListCellRendererComponent(
                list,
                (value as? CommitMessageMood)?.displayName ?: value,
                index,
                isSelected,
                cellHasFocus,
            )
        }
        messageMoodCombo.addActionListener {
            if (!loading) updatePreview()
        }
        detailLevelCombo.renderer = object : javax.swing.DefaultListCellRenderer() {
            override fun getListCellRendererComponent(
                list: javax.swing.JList<*>?,
                value: Any?,
                index: Int,
                isSelected: Boolean,
                cellHasFocus: Boolean,
            ): java.awt.Component = super.getListCellRendererComponent(
                list,
                (value as? CommitMessageDetailLevel)?.displayName ?: value,
                index,
                isSelected,
                cellHasFocus,
            )
        }
        detailLevelCombo.addActionListener {
            if (!loading) updatePreview()
        }

        val root = JPanel(BorderLayout(JBUI.scale(8), JBUI.scale(8))).apply {
            border = JBUI.Borders.empty(10)
            add(JPanel(FlowLayout(FlowLayout.LEFT, JBUI.scale(8), 0)).apply {
                add(JBLabel("AI CLI:"))
                add(ContextHelpLabel.create(AI_CLI_HELP))
                add(agentCombo)
            }, BorderLayout.NORTH)
            add(JBTabbedPane().apply {
                addTab("CLI-профиль", cliTab())
                addTab("Prompt", promptTab())
                addTab("Формат сообщения", messageTab())
            }, BorderLayout.CENTER)
        }
        component = root
    }

    fun reset(state: GigaGitSettings.State) {
        loading = true
        try {
            codexProfile = state.codexProfile
            gigacodeProfile = state.gigacodeProfile
            loadedAgent = state.selectedAgent
            agentCombo.selectedItem = state.selectedAgent
            loadProfile(profile(loadedAgent))
            languageCombo.selectedItem = CommitMessageLanguage.fromStored(state.language)
            messageMoodCombo.selectedItem = state.messageMood
            detailLevelCombo.selectedItem = state.detailLevel
            maxDiffSpinner.value = state.maxDiffCharacters
            ticketPatternField.text = state.ticketPattern
            promptArea.text = state.promptTemplate
            messageTemplateArea.text = state.messageTemplate
            updatePreview()
        } finally {
            loading = false
        }
    }

    fun snapshot(): GigaGitSettings.State {
        stopEditing()
        storeProfile(loadedAgent)
        return GigaGitSettings.State(
            selectedAgent = selectedAgent(),
            codexProfile = codexProfile,
            gigacodeProfile = gigacodeProfile,
            language = selectedLanguage().displayName,
            messageMood = selectedMessageMood(),
            detailLevel = selectedDetailLevel(),
            promptTemplate = promptArea.text,
            messageTemplate = messageTemplateArea.text,
            maxDiffCharacters = maxDiffSpinner.value as Int,
            ticketPattern = ticketPatternField.text.trim(),
        )
    }

    fun validate(state: GigaGitSettings.State) {
        require(CommitMessageLanguage.fromStoredOrNull(state.language) != null) {
            "Язык commit message должен быть русским или английским"
        }
        runCatching { Regex(state.ticketPattern) }
            .getOrElse { throw IllegalArgumentException("Некорректное регулярное выражение задачи: ${it.message}") }
        require("diff" in templateEngine.variables(state.promptTemplate)) {
            "Prompt должен содержать переменную {diff}"
        }
        require("outputContract" in templateEngine.variables(state.promptTemplate)) {
            "Prompt должен содержать переменную {outputContract}"
        }
        validateVariables(state.promptTemplate, CommitVariables.contextNames, "Prompt")
        validateVariables(state.messageTemplate, CommitVariables.messageNames, "Шаблон сообщения")
        require("subject" in templateEngine.variables(state.messageTemplate)) {
            "Шаблон сообщения должен содержать {subject}"
        }
        validateProfile("Codex", state.codexProfile)
        validateProfile("GigaCode", state.gigacodeProfile)
    }

    private fun validateProfile(name: String, profile: CliProfile) {
        require(profile.executable.isNotBlank()) { "$name: укажите исполняемый файл" }
        require(profile.timeoutSeconds in 1..3_600) { "$name: таймаут должен быть от 1 до 3600 секунд" }
        val argumentText = profile.arguments.filter { it.enabled }.flatMap { listOf(it.key, it.value) }
        if (profile.promptTransport == PromptTransport.ARGUMENT) {
            require(argumentText.any { "{prompt}" in it }) { "$name: добавьте {prompt} в аргументы" }
        }
        if (profile.promptTransport == PromptTransport.TEMP_FILE) {
            require(argumentText.any { "{promptFile}" in it }) { "$name: добавьте {promptFile} в аргументы" }
        }
        if (profile.responseSource == ResponseSource.RESPONSE_FILE) {
            require(argumentText.any { "{responseFile}" in it }) { "$name: добавьте {responseFile} в аргументы" }
        }
        val allowed = CommitVariables.contextNames + setOf(
            "prompt",
            "promptFile",
            "schemaFile",
            "responseFile",
            "workingDir",
        )
        profile.arguments.forEachIndexed { index, argument ->
            validateVariables(argument.key + argument.value, allowed, "$name, аргумент ${index + 1}")
        }
    }

    private fun validateVariables(template: String, allowed: Set<String>, source: String) {
        val unknown = templateEngine.variables(template) - allowed
        require(unknown.isEmpty()) { "$source: неизвестные переменные ${unknown.joinToString()}" }
    }

    private fun cliTab(): JComponent {
        val fields = JPanel(GridBagLayout())
        var row = 0
        addField(fields, row++, "Исполняемый файл:", executableField, EXECUTABLE_HELP)
        addField(fields, row++, "Передача prompt:", transportCombo, PROMPT_TRANSPORT_HELP)
        addField(fields, row++, "Источник ответа:", responseSourceCombo, RESPONSE_SOURCE_HELP)
        addField(fields, row++, "Формат ответа:", responseFormatCombo, RESPONSE_FORMAT_HELP)
        addField(fields, row, "Таймаут, сек.:", timeoutSpinner, TIMEOUT_HELP)

        val buttons = JPanel(FlowLayout(FlowLayout.LEFT, JBUI.scale(6), 0)).apply {
            add(JButton("Добавить").apply { addActionListener { argumentsModel.addRow(); selectRow(argumentsModel.rowCount - 1) } })
            add(JButton("Удалить").apply { addActionListener { argumentsModel.removeRow(argumentsTable.selectedRow) } })
            add(JButton("Вверх").apply { addActionListener { selectRow(argumentsModel.move(argumentsTable.selectedRow, -1)) } })
            add(JButton("Вниз").apply { addActionListener { selectRow(argumentsModel.move(argumentsTable.selectedRow, 1)) } })
            add(JButton("Восстановить профиль").apply {
                addActionListener {
                    val defaults = if (selectedAgent() == AgentType.CODEX) CliProfileDefaults.codex() else CliProfileDefaults.gigacode()
                    if (selectedAgent() == AgentType.CODEX) codexProfile = defaults else gigacodeProfile = defaults
                    loadProfile(defaults)
                }
            })
        }
        return JPanel(BorderLayout(0, JBUI.scale(8))).apply {
            add(fields, BorderLayout.NORTH)
            add(JPanel(BorderLayout()).apply {
                border = JBUI.Borders.customLine(JBColor.border(), 1)
                add(JPanel(FlowLayout(FlowLayout.LEFT, JBUI.scale(4), JBUI.scale(4))).apply {
                    add(JBLabel("Аргументы CLI"))
                    add(ContextHelpLabel.create(ARGUMENTS_HELP))
                }, BorderLayout.NORTH)
                add(JBScrollPane(argumentsTable), BorderLayout.CENTER)
            }, BorderLayout.CENTER)
            add(buttons, BorderLayout.SOUTH)
        }
    }

    private fun promptTab(): JComponent = JPanel(BorderLayout(0, JBUI.scale(8))).apply {
        add(JBLabel(
                "<html>Контекст: <code>{branch}</code>, <code>{branches}</code>, <code>{repository}</code>, " +
                "<code>{repositoryRoot}</code>, <code>{files}</code>, <code>{fileCount}</code>, " +
                "<code>{diff}</code>, <code>{currentMessage}</code>, <code>{ticket}</code>, " +
                "<code>{language}</code>, <code>{messageFormat}</code>, " +
                "<code>{outputContract}</code>. Условие: <code>{?ticket}...{/?ticket}</code>.</html>",
        ), BorderLayout.NORTH)
        add(JBScrollPane(promptArea), BorderLayout.CENTER)
    }

    private fun messageTab(): JComponent {
        val common = JPanel(GridBagLayout())
        addField(common, 0, "Язык:", languageCombo, LANGUAGE_HELP)
        addField(common, 1, "Форма сообщения:", messageMoodCombo, MESSAGE_MOOD_HELP)
        addField(common, 2, "Подробность описания:", detailLevelCombo, DETAIL_LEVEL_HELP)
        addField(common, 3, "Максимум символов diff:", maxDiffSpinner, MAX_DIFF_HELP)
        addField(common, 4, "Шаблон номера задачи в ветке:", ticketPatternField, TICKET_PATTERN_HELP)

        val center = JPanel(GridBagLayout())
        val constraints = GridBagConstraints().apply {
            gridx = 0
            weightx = 1.0
            fill = GridBagConstraints.BOTH
            insets = Insets(0, 0, JBUI.scale(6), 0)
        }
        constraints.gridy = 0
        constraints.weighty = 0.0
        center.add(JBLabel(
            "<html><code>{branch}</code> — номер задачи из текущей ветки; " +
                "<code>{subject}</code> — заголовок; <code>{body}</code> — описание; " +
                "<code>{br}</code> — перенос строки.</html>",
        ), constraints)
        constraints.gridy = 1
        constraints.weighty = 0.45
        center.add(JBScrollPane(messageTemplateArea), constraints)
        constraints.gridy = 2
        constraints.weighty = 0.0
        center.add(JButton("Обновить предварительный просмотр").apply { addActionListener { updatePreview() } }, constraints)
        constraints.gridy = 3
        constraints.weighty = 0.55
        constraints.insets = Insets(0, 0, 0, 0)
        center.add(JBScrollPane(previewArea), constraints)

        return JPanel(BorderLayout(0, JBUI.scale(8))).apply {
            add(common, BorderLayout.NORTH)
            add(center, BorderLayout.CENTER)
        }
    }

    private fun updatePreview() {
        val context = CommitContext(
            branch = "feature/PROJ-123-ai-commit",
            branches = "gigagit: feature/PROJ-123-ai-commit",
            repository = "gigagit",
            repositoryRoot = "/workspace/gigagit",
            files = "src/CommitService.kt\nsrc/CommitServiceTest.kt",
            fileCount = 2,
            diff = "+ generate commit message",
            currentMessage = "",
            ticket = "PROJ-123",
        )
        val variables = CommitVariables.message(
            context,
            GeneratedCommit(
                subject = when (selectedMessageMood()) {
                    CommitMessageMood.INFINITIVE -> "Добавить генерацию сообщения через AI CLI"
                    CommitMessageMood.INDICATIVE -> "Добавляет генерацию сообщения через AI CLI"
                    CommitMessageMood.COMPLETED_RESULT -> "Добавлена генерация сообщения через AI CLI"
                },
                body = when (selectedDetailLevel()) {
                    CommitMessageDetailLevel.CONCISE ->
                        "Добавлена настройка генерации через локальные AI CLI."
                    CommitMessageDetailLevel.BALANCED ->
                        "Добавлены профили Codex и GigaCode с настраиваемыми аргументами и единым контрактом ответа."
                    CommitMessageDetailLevel.DETAILED ->
                        "Добавлены отдельные профили Codex и GigaCode с настраиваемыми аргументами. " +
                            "Prompt можно передавать через stdin, аргумент или временный файл. " +
                            "Структурированный ответ преобразуется в итоговое сообщение по пользовательскому шаблону."
                },
            ),
        )
        previewArea.text = runCatching { templateEngine.render(messageTemplateArea.text, variables) }
            .getOrElse { "Ошибка шаблона: ${it.message}" }
    }

    private fun loadProfile(profile: CliProfile) {
        executableField.text = profile.executable
        argumentsModel.setRows(profile.arguments)
        transportCombo.selectedItem = profile.promptTransport
        responseSourceCombo.selectedItem = profile.responseSource
        responseFormatCombo.selectedItem = profile.responseFormat
        timeoutSpinner.value = profile.timeoutSeconds
    }

    private fun storeProfile(agent: AgentType) {
        stopEditing()
        val profile = CliProfile(
            executable = executableField.text.trim(),
            arguments = argumentsModel.rows(),
            promptTransport = transportCombo.selectedItem as PromptTransport,
            responseSource = responseSourceCombo.selectedItem as ResponseSource,
            responseFormat = responseFormatCombo.selectedItem as ResponseFormat,
            timeoutSeconds = timeoutSpinner.value as Int,
        )
        if (agent == AgentType.CODEX) codexProfile = profile else gigacodeProfile = profile
    }

    private fun profile(agent: AgentType): CliProfile = if (agent == AgentType.CODEX) codexProfile else gigacodeProfile

    private fun selectedAgent(): AgentType = agentCombo.selectedItem as AgentType

    private fun selectedLanguage(): CommitMessageLanguage = languageCombo.selectedItem as CommitMessageLanguage

    private fun selectedMessageMood(): CommitMessageMood = messageMoodCombo.selectedItem as CommitMessageMood

    private fun selectedDetailLevel(): CommitMessageDetailLevel =
        detailLevelCombo.selectedItem as CommitMessageDetailLevel

    private fun stopEditing() {
        if (argumentsTable.isEditing) argumentsTable.cellEditor.stopCellEditing()
    }

    private fun selectRow(index: Int) {
        if (index in 0 until argumentsModel.rowCount) argumentsTable.setRowSelectionInterval(index, index)
    }

    private fun addField(
        panel: JPanel,
        row: Int,
        label: String,
        field: JComponent,
        help: String,
    ) {
        panel.add(JPanel(FlowLayout(FlowLayout.LEFT, JBUI.scale(4), 0)).apply {
            isOpaque = false
            add(JLabel(label))
            add(ContextHelpLabel.create(help))
        }, GridBagConstraints().apply {
            gridx = 0
            gridy = row
            anchor = GridBagConstraints.WEST
            insets = Insets(0, 0, JBUI.scale(6), JBUI.scale(10))
        })
        panel.add(field, GridBagConstraints().apply {
            gridx = 1
            gridy = row
            weightx = 1.0
            fill = GridBagConstraints.HORIZONTAL
            insets = Insets(0, 0, JBUI.scale(6), 0)
        })
    }

    private companion object {
        const val AI_CLI_HELP =
            "Выберите локальный агент, профиль которого будет запущен: Codex или внутренний GigaCode. Настройки профилей сохраняются независимо."
        const val EXECUTABLE_HELP =
            "Укажите команду из PATH или абсолютный путь к исполняемому файлу. Примеры: /Users/user/.local/bin/codex или /usr/local/bin/gigacode. Проверить путь можно командой '<путь> --version' в терминале."
        const val PROMPT_TRANSPORT_HELP =
            "STDIN передаёт prompt во входной поток процесса. ARGUMENT требует {prompt} в одном из аргументов. TEMP_FILE записывает prompt во временный файл и требует {promptFile} в аргументах. Для Codex рекомендуется STDIN."
        const val RESPONSE_SOURCE_HELP =
            "STDOUT читает результат из стандартного вывода CLI. RESPONSE_FILE читает отдельный файл и требует {responseFile} в аргументах. Профиль Codex использует RESPONSE_FILE вместе с --output-last-message."
        const val RESPONSE_FORMAT_HELP =
            "STRUCTURED_JSON ожидает JSON с полями subject и body, после чего применяет шаблон сообщения. PLAIN_TEXT вставляет ответ CLI целиком и не применяет шаблон формата."
        const val TIMEOUT_HELP =
            "Максимальное время работы CLI в секундах. После превышения процесс будет принудительно остановлен. Для Codex обычно достаточно 120 секунд."
        const val ARGUMENTS_HELP =
            "Каждая включённая строка добавляется в команду в указанном порядке. Пустой ключ создаёт позиционный аргумент; пустое значение — флаг. В значениях можно использовать {prompt}, {promptFile}, {schemaFile}, {responseFile}, {workingDir}, {branch} и {repository}."
        const val LANGUAGE_HELP =
            "Язык, на котором AI должен сформировать subject и body. Поддерживаются только русский и английский."
        const val MESSAGE_MOOD_HELP =
            "Инфинитивное: «Добавить», «Исправить», «Настроить». Изъявительное: «Добавляет», «Исправляет», «Настраивает». Выполненный результат: краткие страдательные причастия «Добавлено», «Изменено», «Исправлено» без инфинитивов. Настройка применяется через обязательный контракт AI."
        const val DETAIL_LEVEL_HELP =
            "Кратко — одно предложение только о главном изменении. Сбалансированно — до трёх предложений о сути и влиянии. Подробно — до шести предложений о реализации, назначении и поведении. AI запрещено придумывать детали, отсутствующие в diff."
        const val MAX_DIFF_HELP =
            "Максимальное число символов выбранного diff, передаваемых AI. Это не ограничение длины сообщения commit. Больший diff будет безопасно сокращён."
        const val TICKET_PATTERN_HELP =
            "Регулярное выражение для поиска номера задачи в имени ветки. Значение по умолчанию извлекает PROJ-123 из feature/PROJ-123-description. Найденное значение подставляется в {branch}."

        fun editorArea(rows: Int): JBTextArea = JBTextArea(rows, 80).apply {
            lineWrap = false
            font = JBFont.create(java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.PLAIN, 12))
            minimumSize = Dimension(0, JBUI.scale(80))
        }
    }
}
