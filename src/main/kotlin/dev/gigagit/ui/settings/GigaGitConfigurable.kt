package dev.gigagit.ui.settings

import com.intellij.openapi.options.Configurable
import com.intellij.openapi.options.ConfigurationException
import dev.gigagit.config.GigaGitSettings
import javax.swing.JComponent

/** Страница настроек CLI-профилей и шаблонов генерации. */
class GigaGitConfigurable : Configurable {
    private var panel: GigaGitSettingsPanel? = null

    override fun getDisplayName(): String = "GigaCode Commit"

    override fun createComponent(): JComponent = GigaGitSettingsPanel().also {
        panel = it
        it.reset(GigaGitSettings.getInstance().value)
    }.component

    override fun isModified(): Boolean = panel?.snapshot() != GigaGitSettings.getInstance().value

    override fun apply() {
        val value = panel?.snapshot() ?: return
        try {
            panel?.validate(value)
        } catch (error: IllegalArgumentException) {
            throw ConfigurationException(error.message ?: "Некорректные настройки GigaCode Commit")
        }
        GigaGitSettings.getInstance().value = value
    }

    override fun reset() {
        panel?.reset(GigaGitSettings.getInstance().value)
    }

    override fun disposeUIResources() {
        panel = null
    }
}
