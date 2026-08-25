package dev.gigagit.config

import dev.gigagit.domain.model.CliArgument
import dev.gigagit.domain.model.CliProfile
import dev.gigagit.domain.model.PromptTransport
import dev.gigagit.domain.model.ResponseFormat
import dev.gigagit.domain.model.ResponseSource
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Стандартный профиль GigaCode CLI")
class CliProfileDefaultsTest {
    @Test
    @DisplayName("использует безопасный неинтерактивный запуск с текстовым выводом")
    fun createsSafeNonInteractiveProfile() {
        val profile = CliProfileDefaults.gigacode()

        assertThat(profile.arguments).containsExactly(
            CliArgument(key = "--sandbox"),
            CliArgument(key = "--approval-mode", value = "plan"),
            CliArgument(key = "--output-format", value = "text"),
        )
        assertThat(profile.promptTransport).isEqualTo(PromptTransport.STDIN)
        assertThat(profile.responseSource).isEqualTo(ResponseSource.STDOUT)
        assertThat(profile.responseFormat).isEqualTo(ResponseFormat.STRUCTURED_JSON)
    }

    @Test
    @DisplayName("обновляет старый пустой профиль")
    fun migratesLegacyEmptyProfile() {
        val legacyProfile = CliProfile(
            executable = "gigacode",
            promptTransport = PromptTransport.STDIN,
            responseSource = ResponseSource.STDOUT,
            responseFormat = ResponseFormat.STRUCTURED_JSON,
            timeoutSeconds = 120,
        )

        assertThat(CliProfileDefaults.migrateLegacyGigacode(legacyProfile))
            .isEqualTo(CliProfileDefaults.gigacode())
    }

    @Test
    @DisplayName("сохраняет пользовательский профиль без изменений")
    fun preservesCustomizedProfile() {
        val customizedProfile = CliProfileDefaults.gigacode().copy(
            arguments = listOf(CliArgument(key = "--model", value = "internal-model")),
        )

        assertThat(CliProfileDefaults.migrateLegacyGigacode(customizedProfile))
            .isSameAs(customizedProfile)
    }
}
